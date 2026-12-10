package com.campus.lowcarbon.service;

import com.campus.lowcarbon.TestSupport;
import com.campus.lowcarbon.app.AppContext;
import com.campus.lowcarbon.exception.BusinessException;
import com.campus.lowcarbon.exception.ValidationException;
import com.campus.lowcarbon.model.entity.FlowRecord;
import com.campus.lowcarbon.model.entity.Item;
import com.campus.lowcarbon.model.entity.User;
import com.campus.lowcarbon.model.enums.FlowStatus;
import com.campus.lowcarbon.model.enums.ItemStatus;
import com.campus.lowcarbon.model.enums.TradeMode;
import com.campus.lowcarbon.model.enums.TradeType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FlowServiceTest {

    private AppContext context;
    private User seller;
    private User buyer;
    private User other;
    private long textbook;

    @BeforeEach
    void setUp() {
        context = TestSupport.reset();
        seller = TestSupport.register(context, "seller_flow");
        buyer = TestSupport.register(context, "buyer_flow");
        other = TestSupport.register(context, "other_flow");
        textbook = TestSupport.categoryId(context, "教材书籍");
    }

    @Test
    void initiateValidatesItemOwnershipAndDuplicates() {
        assertThrows(BusinessException.class,
                () -> context.getFlowService().initiate(9999, buyer.getId(), null));
        assertThrows(ValidationException.class,
                () -> context.getFlowService().initiate(9999, buyer.getId(), "留".repeat(301)));

        Item item = publish("可售教材", TradeMode.SELL);
        assertThrows(BusinessException.class,
                () -> context.getFlowService().initiate(item.getId(), seller.getId(), null));

        FlowRecord flow = context.getFlowService().initiate(item.getId(), buyer.getId(), " 想要 ");
        assertEquals(FlowStatus.PENDING, flow.getStatus());
        assertEquals(seller.getId(), flow.getSellerId());
        assertEquals(buyer.getId(), flow.getBuyerId());
        assertEquals("想要", flow.getMessage());
        assertThrows(BusinessException.class,
                () -> context.getFlowService().initiate(item.getId(), buyer.getId(), "再次"));

        context.getFlowService().reject(flow.getId(), seller.getId(), "已另作安排");
        FlowRecord again = context.getFlowService().initiate(item.getId(), buyer.getId(), null);
        assertEquals(FlowStatus.PENDING, again.getStatus());
    }

    @Test
    void initiateFailuresAreAudited() {
        Item item = publish("审计教材", TradeMode.SELL);
        long itemId = item.getId();
        assertThrows(BusinessException.class,
                () -> context.getFlowService().initiate(itemId, seller.getId(), null));
        assertThrows(ValidationException.class,
                () -> context.getFlowService().initiate(itemId, buyer.getId(), "留".repeat(301)));

        User admin = TestSupport.admin(context);
        assertTrue(context.getAdminService().searchLogs(
                        "FLOW_INITIATE", null, null, null, 100, admin.getId())
                .stream().anyMatch(log -> "FAIL".equals(log.getResult())
                        && "ITEM".equals(log.getTargetType())
                        && Long.valueOf(itemId).equals(log.getTargetId())));
    }

    @Test
    void acceptLocksItemAndCancelsOtherPendingFlows() {
        Item item = publish("锁定教材", TradeMode.SELL);
        FlowRecord first = context.getFlowService().initiate(item.getId(), buyer.getId(), "先来");
        FlowRecord second = context.getFlowService().initiate(item.getId(), other.getId(), "后来");
        assertThrows(BusinessException.class,
                () -> context.getFlowService().accept(9999, seller.getId()));
        assertThrows(BusinessException.class,
                () -> context.getFlowService().accept(first.getId(), buyer.getId()));

        context.getFlowService().accept(first.getId(), seller.getId());
        assertEquals(FlowStatus.NEGOTIATING, context.getFlowService().get(first.getId()).getStatus());
        assertEquals(ItemStatus.LOCKED, context.getItemService().get(item.getId()).getStatus());
        assertEquals(FlowStatus.CANCELLED, context.getFlowService().get(second.getId()).getStatus());
        assertThrows(BusinessException.class,
                () -> context.getFlowService().accept(first.getId(), seller.getId()));
        assertThrows(BusinessException.class,
                () -> context.getFlowService().initiate(item.getId(), other.getId(), "锁定后"));
    }

    @Test
    void rejectRequiresReasonAndPendingState() {
        Item item = publish("拒绝教材", TradeMode.SELL);
        FlowRecord flow = context.getFlowService().initiate(item.getId(), buyer.getId(), null);
        assertThrows(ValidationException.class,
                () -> context.getFlowService().reject(flow.getId(), seller.getId(), " "));
        assertThrows(ValidationException.class,
                () -> context.getFlowService().reject(flow.getId(), seller.getId(), "因".repeat(201)));
        assertThrows(BusinessException.class,
                () -> context.getFlowService().reject(9999, seller.getId(), "不存在"));
        assertThrows(BusinessException.class,
                () -> context.getFlowService().reject(flow.getId(), buyer.getId(), "越权"));

        context.getFlowService().reject(flow.getId(), seller.getId(), "不合适");
        FlowRecord rejected = context.getFlowService().get(flow.getId());
        assertEquals(FlowStatus.CANCELLED, rejected.getStatus());
        assertEquals("不合适", rejected.getCancelReason());
        assertEquals(ItemStatus.ON_SALE, context.getItemService().get(item.getId()).getStatus());
        assertThrows(BusinessException.class,
                () -> context.getFlowService().reject(flow.getId(), seller.getId(), "重复"));
    }

    @Test
    void completeChecksStateSellerAndTradeMode() {
        Item sellOnly = publish("只卖教材", TradeMode.SELL);
        FlowRecord pending = context.getFlowService().initiate(sellOnly.getId(), buyer.getId(), null);
        assertThrows(BusinessException.class,
                () -> context.getFlowService().complete(pending.getId(), seller.getId(), TradeType.SELL));
        context.getFlowService().accept(pending.getId(), seller.getId());
        assertThrows(BusinessException.class,
                () -> context.getFlowService().complete(pending.getId(), buyer.getId(), TradeType.SELL));
        assertThrows(BusinessException.class,
                () -> context.getFlowService().complete(pending.getId(), seller.getId(),
                        TradeType.EXCHANGE));

        context.getFlowService().complete(pending.getId(), seller.getId(), TradeType.SELL);
        FlowRecord completed = context.getFlowService().get(pending.getId());
        assertEquals(FlowStatus.COMPLETED, completed.getStatus());
        assertEquals(TradeType.SELL, completed.getTradeType());
        assertEquals(ItemStatus.COMPLETED, context.getItemService().get(sellOnly.getId()).getStatus());
        assertThrows(BusinessException.class,
                () -> context.getFlowService().complete(pending.getId(), seller.getId(), TradeType.SELL));

        Item both = publish("可换可卖", TradeMode.BOTH);
        FlowRecord bothFlow = context.getFlowService().initiate(both.getId(), buyer.getId(), null);
        context.getFlowService().accept(bothFlow.getId(), seller.getId());
        assertThrows(BusinessException.class,
                () -> context.getFlowService().complete(bothFlow.getId(), seller.getId(), null));
        context.getFlowService().complete(bothFlow.getId(), seller.getId(), TradeType.EXCHANGE);
        assertEquals(TradeType.EXCHANGE, context.getFlowService().get(bothFlow.getId()).getTradeType());

        Item exchangeOnly = publish("只换教材", TradeMode.EXCHANGE);
        FlowRecord exchangeFlow = context.getFlowService().initiate(
                exchangeOnly.getId(), buyer.getId(), null);
        context.getFlowService().accept(exchangeFlow.getId(), seller.getId());
        assertThrows(BusinessException.class,
                () -> context.getFlowService().complete(exchangeFlow.getId(), seller.getId(),
                        TradeType.SELL));
    }

    @Test
    void cancelRestoresItemOnlyWhenNegotiating() {
        Item item = publish("取消教材", TradeMode.SELL);
        FlowRecord flow = context.getFlowService().initiate(item.getId(), buyer.getId(), null);
        assertThrows(ValidationException.class,
                () -> context.getFlowService().cancel(flow.getId(), buyer.getId(), " "));
        assertThrows(BusinessException.class,
                () -> context.getFlowService().cancel(9999, buyer.getId(), "不存在"));
        assertThrows(BusinessException.class,
                () -> context.getFlowService().cancel(flow.getId(), other.getId(), "越权"));

        context.getFlowService().cancel(flow.getId(), buyer.getId(), "不想要了");
        assertEquals(FlowStatus.CANCELLED, context.getFlowService().get(flow.getId()).getStatus());
        assertEquals(ItemStatus.ON_SALE, context.getItemService().get(item.getId()).getStatus());
        assertThrows(BusinessException.class,
                () -> context.getFlowService().cancel(flow.getId(), buyer.getId(), "重复"));

        FlowRecord second = context.getFlowService().initiate(item.getId(), other.getId(), null);
        context.getFlowService().accept(second.getId(), seller.getId());
        assertEquals(ItemStatus.LOCKED, context.getItemService().get(item.getId()).getStatus());
        context.getFlowService().cancel(second.getId(), seller.getId(), "物品暂不出售");
        assertEquals(ItemStatus.ON_SALE, context.getItemService().get(item.getId()).getStatus());
    }

    @Test
    void listsAndMissingFlow() {
        Item item = publish("列表教材", TradeMode.SELL);
        FlowRecord flow = context.getFlowService().initiate(item.getId(), buyer.getId(), null);
        assertEquals(1, context.getFlowService().listInitiated(buyer.getId()).size());
        assertEquals(1, context.getFlowService().listReceived(seller.getId()).size());
        assertTrue(context.getFlowService().listInitiated(other.getId()).isEmpty());
        assertEquals(flow.getId(), context.getFlowService().get(flow.getId()).getId());
        assertThrows(BusinessException.class, () -> context.getFlowService().get(9999));
    }

    private Item publish(String title, TradeMode mode) {
        return TestSupport.publish(context, textbook, title, "教材", mode, seller.getId());
    }
}

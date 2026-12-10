package com.campus.lowcarbon.service;

import com.campus.lowcarbon.TestSupport;
import com.campus.lowcarbon.app.AppContext;
import com.campus.lowcarbon.exception.BusinessException;
import com.campus.lowcarbon.exception.ValidationException;
import com.campus.lowcarbon.model.entity.Category;
import com.campus.lowcarbon.model.entity.FlowRecord;
import com.campus.lowcarbon.model.entity.Item;
import com.campus.lowcarbon.model.entity.User;
import com.campus.lowcarbon.model.enums.CategoryStatus;
import com.campus.lowcarbon.model.enums.ItemStatus;
import com.campus.lowcarbon.model.enums.TradeMode;
import com.campus.lowcarbon.model.enums.TradeType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ItemServiceTest {

    private AppContext context;
    private User alice;
    private User bob;
    private long textbook;

    @BeforeEach
    void setUp() {
        context = TestSupport.reset();
        alice = TestSupport.register(context, "alice_item");
        bob = TestSupport.register(context, "bob_item");
        textbook = TestSupport.categoryId(context, "教材书籍");
    }

    @Test
    void publishValidatesEveryField() {
        assertThrows(ValidationException.class,
                () -> context.getItemService().publish(null, alice.getId()));
        assertThrows(ValidationException.class,
                () -> context.getItemService().publish(item(textbook, " ", TradeMode.SELL), alice.getId()));
        assertThrows(ValidationException.class,
                () -> context.getItemService().publish(item(textbook, "题".repeat(51), TradeMode.SELL),
                        alice.getId()));

        Item longDescription = item(textbook, "长描述", TradeMode.SELL);
        longDescription.setDescription("描".repeat(501));
        assertThrows(ValidationException.class,
                () -> context.getItemService().publish(longDescription, alice.getId()));

        Item negative = item(textbook, "负价", TradeMode.SELL);
        negative.setPrice(-1);
        assertThrows(ValidationException.class,
                () -> context.getItemService().publish(negative, alice.getId()));

        Item noMode = item(textbook, "无方式", null);
        assertThrows(ValidationException.class,
                () -> context.getItemService().publish(noMode, alice.getId()));

        assertThrows(ValidationException.class,
                () -> context.getItemService().publish(item(9999, "无分类", TradeMode.SELL),
                        alice.getId()));
    }

    @Test
    void publishRejectsInactiveCategory() {
        Category category = new Category();
        category.setName("停用分类");
        category.setDescription("测试");
        category.setCo2Factor(1.0);
        category.setStatus(CategoryStatus.DISABLED);
        context.getAdminService().addCategory(category, TestSupport.admin(context).getId());

        assertThrows(ValidationException.class,
                () -> context.getItemService().publish(
                        item(category.getId(), "停用分类物品", TradeMode.SELL), alice.getId()));
    }

    @Test
    void publishNormalizesTagsAndSetsDefaults() {
        Item item = item(textbook, "二手教材", TradeMode.SELL);
        item.setTags(" 教材， 数学,教材 ");
        Item published = context.getItemService().publish(item, alice.getId());
        assertTrue(published.getId() > 0);
        assertEquals(alice.getId(), published.getOwnerId());
        assertEquals(ItemStatus.ON_SALE, published.getStatus());
        assertEquals("教材,数学", published.getTags());
    }

    @Test
    void updateChecksOwnershipStatusAndCategory() {
        Item published = TestSupport.publish(context, textbook, "原教材", "教材", TradeMode.SELL,
                alice.getId());
        Item missing = item(textbook, "不存在", TradeMode.SELL);
        missing.setId(9999);
        assertThrows(BusinessException.class,
                () -> context.getItemService().update(missing, alice.getId()));

        Item notOwner = item(textbook, "越权修改", TradeMode.SELL);
        notOwner.setId(published.getId());
        assertThrows(BusinessException.class,
                () -> context.getItemService().update(notOwner, bob.getId()));

        Item invalidCategory = item(9999, "错误分类", TradeMode.SELL);
        invalidCategory.setId(published.getId());
        assertThrows(ValidationException.class,
                () -> context.getItemService().update(invalidCategory, alice.getId()));

        Item edit = item(textbook, "改名教材", TradeMode.SELL);
        edit.setId(published.getId());
        edit.setTags("教材，二手");
        context.getItemService().update(edit, alice.getId());
        Item updated = context.getItemService().get(published.getId());
        assertEquals("改名教材", updated.getTitle());
        assertEquals("教材,二手", updated.getTags());

        FlowRecord flow = context.getFlowService().initiate(published.getId(), bob.getId(), "想要");
        context.getFlowService().accept(flow.getId(), alice.getId());
        Item lockedEdit = item(textbook, "锁定后修改", TradeMode.SELL);
        lockedEdit.setId(published.getId());
        assertThrows(BusinessException.class,
                () -> context.getItemService().update(lockedEdit, alice.getId()));
    }

    @Test
    void offShelfAndRelistFollowStateMachine() {
        assertThrows(BusinessException.class,
                () -> context.getItemService().offShelf(9999, alice.getId(), "无"));
        Item published = TestSupport.publish(context, textbook, "台灯", "生活", TradeMode.SELL,
                alice.getId());
        assertThrows(BusinessException.class,
                () -> context.getItemService().offShelf(published.getId(), bob.getId(), "越权"));
        assertThrows(ValidationException.class,
                () -> context.getItemService().offShelf(published.getId(), alice.getId(), "因".repeat(201)));

        context.getItemService().offShelf(published.getId(), alice.getId(), " ");
        Item offShelf = context.getItemService().get(published.getId());
        assertEquals(ItemStatus.OFF_SHELF, offShelf.getStatus());
        assertEquals("发布者主动下架", offShelf.getOffShelfReason());

        assertThrows(BusinessException.class,
                () -> context.getItemService().offShelf(published.getId(), alice.getId(), "重复下架"));
        assertThrows(BusinessException.class,
                () -> context.getItemService().relist(published.getId(), bob.getId()));
        context.getItemService().relist(published.getId(), alice.getId());
        assertEquals(ItemStatus.ON_SALE, context.getItemService().get(published.getId()).getStatus());
        assertThrows(BusinessException.class,
                () -> context.getItemService().relist(published.getId(), alice.getId()));

        FlowRecord flow = context.getFlowService().initiate(published.getId(), bob.getId(), null);
        context.getFlowService().accept(flow.getId(), alice.getId());
        assertThrows(BusinessException.class,
                () -> context.getItemService().offShelf(published.getId(), alice.getId(), "锁定中"));
    }

    @Test
    void listMyItemsAndGetMissing() {
        TestSupport.publish(context, textbook, "一", null, TradeMode.SELL, alice.getId());
        Item second = TestSupport.publish(context, textbook, "二", null, TradeMode.SELL, alice.getId());
        context.getItemService().offShelf(second.getId(), alice.getId(), null);

        List<Item> all = context.getItemService().listMyItems(alice.getId(), null);
        assertEquals(2, all.size());
        assertEquals(1, context.getItemService().listMyItems(alice.getId(), ItemStatus.ON_SALE).size());
        assertTrue(context.getItemService().listMyItems(bob.getId(), null).isEmpty());
        assertThrows(BusinessException.class, () -> context.getItemService().get(9999));
    }

    private Item item(long categoryId, String title, TradeMode mode) {
        Item item = new Item();
        item.setCategoryId(categoryId);
        item.setTitle(title);
        item.setDescription("测试描述");
        item.setPrice(10.0);
        item.setTradeMode(mode);
        return item;
    }
}

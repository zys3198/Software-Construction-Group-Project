package com.campus.lowcarbon.service;

import com.campus.lowcarbon.TestSupport;
import com.campus.lowcarbon.app.AppContext;
import com.campus.lowcarbon.exception.BusinessException;
import com.campus.lowcarbon.exception.ValidationException;
import com.campus.lowcarbon.model.entity.FlowRecord;
import com.campus.lowcarbon.model.entity.Item;
import com.campus.lowcarbon.model.entity.Review;
import com.campus.lowcarbon.model.entity.User;
import com.campus.lowcarbon.model.enums.TradeMode;
import com.campus.lowcarbon.model.enums.TradeType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReviewServiceTest {

    private AppContext context;
    private User seller;
    private User buyer;
    private User other;
    private long textbook;

    @BeforeEach
    void setUp() {
        context = TestSupport.reset();
        seller = TestSupport.register(context, "seller_review");
        buyer = TestSupport.register(context, "buyer_review");
        other = TestSupport.register(context, "other_review");
        textbook = TestSupport.categoryId(context, "教材书籍");
    }

    @Test
    void submitValidatesRatingCommentAndFlowState() {
        assertThrows(ValidationException.class,
                () -> context.getReviewService().submit(9999, buyer.getId(), 0, null));
        assertThrows(ValidationException.class,
                () -> context.getReviewService().submit(9999, buyer.getId(), 6, null));
        assertThrows(ValidationException.class,
                () -> context.getReviewService().submit(9999, buyer.getId(), 5, "评".repeat(201)));
        assertThrows(BusinessException.class,
                () -> context.getReviewService().submit(9999, buyer.getId(), 5, null));

        Item item = TestSupport.publish(context, textbook, "待完成教材", "教材", TradeMode.SELL,
                seller.getId());
        FlowRecord flow = context.getFlowService().initiate(item.getId(), buyer.getId(), null);
        assertThrows(BusinessException.class,
                () -> context.getReviewService().submit(flow.getId(), buyer.getId(), 5, null));

        context.getFlowService().accept(flow.getId(), seller.getId());
        context.getFlowService().complete(flow.getId(), seller.getId(), TradeType.SELL);
        assertThrows(BusinessException.class,
                () -> context.getReviewService().submit(flow.getId(), other.getId(), 5, null));
    }

    @Test
    void submitFailuresAreAudited() {
        User admin = TestSupport.admin(context);
        assertThrows(ValidationException.class,
                () -> context.getReviewService().submit(9999, buyer.getId(), 0, null));

        Item item = TestSupport.publish(context, textbook, "审计评价教材", "教材", TradeMode.SELL,
                seller.getId());
        FlowRecord flow = context.getFlowService().initiate(item.getId(), buyer.getId(), null);
        assertThrows(BusinessException.class,
                () -> context.getReviewService().submit(flow.getId(), other.getId(), 5, null));

        assertTrue(context.getAdminService().searchLogs(
                        "REVIEW_SUBMIT", null, null, null, 100, admin.getId())
                .stream().anyMatch(log -> "FAIL".equals(log.getResult())));
    }

    @Test
    void submitUpdatesCreditOncePerReviewer() {
        Item item = TestSupport.publish(context, textbook, "评价教材", "教材", TradeMode.SELL,
                seller.getId());
        FlowRecord flow = context.getFlowService().initiate(item.getId(), buyer.getId(), null);
        context.getFlowService().accept(flow.getId(), seller.getId());
        context.getFlowService().complete(flow.getId(), seller.getId(), TradeType.SELL);

        context.getReviewService().submit(flow.getId(), buyer.getId(), 5, " 很好 ");
        assertTrue(context.getReviewService().hasReviewed(flow.getId(), buyer.getId()));
        assertFalse(context.getReviewService().hasReviewed(flow.getId(), seller.getId()));
        User sellerAfter = context.getUserService().findById(seller.getId()).orElseThrow();
        assertEquals(100, sellerAfter.getCreditScore());
        assertThrows(BusinessException.class,
                () -> context.getReviewService().submit(flow.getId(), buyer.getId(), 5, "重复"));

        context.getReviewService().submit(flow.getId(), seller.getId(), 1, null);
        User buyerAfter = context.getUserService().findById(buyer.getId()).orElseThrow();
        assertEquals(95, buyerAfter.getCreditScore());

        List<Review> reviews = context.getReviewService().listByReviewee(seller.getId());
        assertEquals(1, reviews.size());
        assertEquals(5, reviews.get(0).getRating());
        assertEquals("很好", reviews.get(0).getComment());
        assertTrue(context.getReviewService().listByReviewee(other.getId()).isEmpty());
    }
}

package com.campus.lowcarbon.service;

import com.campus.lowcarbon.TestSupport;
import com.campus.lowcarbon.app.AppContext;
import com.campus.lowcarbon.exception.ValidationException;
import com.campus.lowcarbon.model.entity.FlowRecord;
import com.campus.lowcarbon.model.entity.Item;
import com.campus.lowcarbon.model.entity.Recommendation;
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

class RecommendServiceTest {

    private AppContext context;
    private User alice;
    private User bob;
    private User carol;
    private long textbook;
    private long digital;

    @BeforeEach
    void setUp() {
        context = TestSupport.reset();
        alice = TestSupport.register(context, "alice_recommend");
        bob = TestSupport.register(context, "bob_recommend");
        carol = TestSupport.register(context, "carol_recommend");
        textbook = TestSupport.categoryId(context, "教材书籍");
        digital = TestSupport.categoryId(context, "数码配件");
    }

    @Test
    void ranksByCategoryAndSharedTagsThenExcludesHistory() {
        Item favorite = publish(textbook, "英语笔记", "英语,笔记", bob);
        context.getSearchService().favorite(alice.getId(), favorite.getId());
        Item both = publish(textbook, "英语真题", "英语", bob);
        Item categoryOnly = publish(textbook, "高数教材", "数学", bob);
        Item tagOnly = publish(digital, "英语听力耳机", "英语", bob);

        List<Recommendation> result = context.getRecommendService().recommend(alice.getId(), 10);
        assertEquals(3, result.size());
        assertEquals(both.getId(), result.get(0).item().getId());
        assertEquals(categoryOnly.getId(), result.get(1).item().getId());
        assertEquals(tagOnly.getId(), result.get(2).item().getId());
        assertEquals("你收藏过同类物品「教材书籍」；标签匹配：英语", result.get(0).reason());
        assertEquals("你收藏过同类物品「教材书籍」", result.get(1).reason());
        assertEquals("标签匹配：英语", result.get(2).reason());
        assertFalse(result.stream().anyMatch(row -> row.item().getId() == favorite.getId()));
        assertTrue(result.stream().noneMatch(row -> row.item().getOwnerId() == alice.getId()));

        assertEquals(1, context.getRecommendService().recommend(alice.getId(), 0).size());
        assertEquals(3, context.getRecommendService().recommend(alice.getId(), 100).size());
        assertThrows(ValidationException.class,
                () -> context.getRecommendService().recommend(0, 10));
    }

    @Test
    void usersWithoutHistoryOrCandidatesGetEmptyList() {
        publish(textbook, "无人问津的教材", "教材", bob);
        assertTrue(context.getRecommendService().recommend(carol.getId(), 10).isEmpty());

        context.getSearchService().favorite(carol.getId(),
                context.getSearchService().search(null).get(0).getId());
        Item own = publish(textbook, "自己的教材", "教材", carol);
        assertTrue(context.getRecommendService().recommend(carol.getId(), 10).stream()
                .noneMatch(row -> row.item().getId() == own.getId()));
    }

    @Test
    void completedFlowsWeighMoreThanFavorites() {
        Item bought = publish(digital, "交易过的耳机", "耳机", alice);
        FlowRecord flow = context.getFlowService().initiate(bought.getId(), bob.getId(), null);
        context.getFlowService().accept(flow.getId(), alice.getId());
        context.getFlowService().complete(flow.getId(), alice.getId(), TradeType.SELL);

        Item sharedTag = publish(textbook, "耳机收纳盒", "耳机", carol);
        Item sharedCategory = publish(digital, "充电器", "充电", carol);
        List<Recommendation> result = context.getRecommendService().recommend(bob.getId(), 10);
        assertEquals(2, result.size());
        assertEquals(sharedCategory.getId(), result.get(0).item().getId());
        assertEquals(sharedTag.getId(), result.get(1).item().getId());
        assertEquals("你成交过同类物品「数码配件」", result.get(0).reason());
        assertEquals("标签匹配：耳机", result.get(1).reason());
    }

    @Test
    void sellerCompletedFlowContributesToRecommendation() {
        Item sold = publish(digital, "卖出的耳机", "耳机", alice);
        FlowRecord flow = context.getFlowService().initiate(sold.getId(), bob.getId(), null);
        context.getFlowService().accept(flow.getId(), alice.getId());
        context.getFlowService().complete(flow.getId(), alice.getId(), TradeType.SELL);

        Item candidate = publish(digital, "同分类候选耳机", "耳机", carol);
        List<Recommendation> result = context.getRecommendService().recommend(alice.getId(), 10);
        assertEquals(1, result.size());
        assertEquals(candidate.getId(), result.get(0).item().getId());
        assertEquals("你成交过同类物品「数码配件」；标签匹配：耳机", result.get(0).reason());
    }

    @Test
    void viewHistoryContributesAndIsExplained() {
        Item viewed = publish(textbook, "浏览过的教材", "考研", bob);
        context.getSearchService().recordView(alice.getId(), viewed.getId());
        Item candidate = publish(textbook, "同类教材", "考研", bob);
        publish(digital, "无关耳机", null, bob);

        List<Recommendation> result = context.getRecommendService().recommend(alice.getId(), 10);
        assertEquals(1, result.size());
        assertEquals(candidate.getId(), result.get(0).item().getId());
        assertEquals("你浏览过同类物品「教材书籍」；标签匹配：考研", result.get(0).reason());
        assertFalse(result.stream().anyMatch(row -> row.item().getId() == viewed.getId()));

        context.getSearchService().recordView(alice.getId(), 9999);
        assertThrows(ValidationException.class,
                () -> context.getSearchService().recordView(0, candidate.getId()));
    }

    @Test
    void repeatedViewsRaiseCategoryWeight() {
        Item viewedDigital = publish(digital, "反复浏览的耳机", null, bob);
        context.getSearchService().recordView(alice.getId(), viewedDigital.getId());
        context.getSearchService().recordView(alice.getId(), viewedDigital.getId());
        context.getSearchService().recordView(alice.getId(), viewedDigital.getId());
        Item viewedTextbook = publish(textbook, "浏览一次的教材", null, bob);
        context.getSearchService().recordView(alice.getId(), viewedTextbook.getId());

        Item digitalCandidate = publish(digital, "同类耳机", null, bob);
        Item textbookCandidate = publish(textbook, "同类教材", null, bob);
        List<Recommendation> result = context.getRecommendService().recommend(alice.getId(), 10);
        assertEquals(2, result.size());
        assertEquals(digitalCandidate.getId(), result.get(0).item().getId());
        assertEquals(textbookCandidate.getId(), result.get(1).item().getId());
        assertTrue(result.get(0).score() > result.get(1).score());
    }

    @Test
    void viewWeightCapsAtThreePerItem() {
        Item viewed = publish(digital, "浏览上限", null, bob);
        for (int i = 0; i < 3; i++) {
            context.getSearchService().recordView(alice.getId(), viewed.getId());
        }
        Item candidate = publish(digital, "上限候选", null, bob);
        List<Recommendation> first = context.getRecommendService().recommend(alice.getId(), 10);
        assertEquals(1, first.size());
        long cappedScore = first.get(0).score();

        for (int i = 0; i < 7; i++) {
            context.getSearchService().recordView(alice.getId(), viewed.getId());
        }
        List<Recommendation> second = context.getRecommendService().recommend(alice.getId(), 10);
        assertEquals(1, second.size());
        assertEquals(cappedScore, second.get(0).score());
        assertEquals(9L, second.get(0).score());
    }

    @Test
    void offShelfCandidatesAreNotRecommended() {
        Item favorite = publish(textbook, "收藏教材", "教材", bob);
        context.getSearchService().favorite(alice.getId(), favorite.getId());
        Item candidate = publish(textbook, "待下架教材", "教材", bob);
        context.getItemService().offShelf(candidate.getId(), bob.getId(), null);

        assertTrue(context.getRecommendService().recommend(alice.getId(), 10).isEmpty());
    }

    private Item publish(long categoryId, String title, String tags, User owner) {
        return TestSupport.publish(context, categoryId, title, tags, TradeMode.SELL, owner.getId());
    }
}

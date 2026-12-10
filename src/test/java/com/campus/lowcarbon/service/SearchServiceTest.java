package com.campus.lowcarbon.service;

import com.campus.lowcarbon.TestSupport;
import com.campus.lowcarbon.app.AppContext;
import com.campus.lowcarbon.exception.BusinessException;
import com.campus.lowcarbon.exception.ValidationException;
import com.campus.lowcarbon.model.entity.Category;
import com.campus.lowcarbon.model.entity.Item;
import com.campus.lowcarbon.model.entity.ItemSearchCriteria;
import com.campus.lowcarbon.model.entity.User;
import com.campus.lowcarbon.model.enums.CategoryStatus;
import com.campus.lowcarbon.model.enums.ItemSort;
import com.campus.lowcarbon.model.enums.TradeMode;
import com.campus.lowcarbon.pattern.DataChangeBus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SearchServiceTest {

    private AppContext context;
    private User alice;
    private User bob;
    private long textbook;
    private long digital;
    private Item cheap;
    private Item mid;
    private Item expensive;

    @BeforeEach
    void setUp() {
        context = TestSupport.reset();
        alice = TestSupport.register(context, "alice_search");
        bob = TestSupport.register(context, "bob_search");
        textbook = TestSupport.categoryId(context, "教材书籍");
        digital = TestSupport.categoryId(context, "数码配件");
        cheap = publish(textbook, "高数教材", 10, alice);
        mid = publish(digital, "旧耳机", 20, alice);
        expensive = publish(textbook, "英语教材", 30, bob);
    }

    @Test
    void filtersByKeywordCategoryAndPrice() {
        assertEquals(3, context.getSearchService().search(null).size());
        assertEquals(2, context.getSearchService().search(criteria(null, textbook, null, null)).size());

        ItemSearchCriteria keyword = criteria("教材", null, null, null);
        List<Item> byKeyword = context.getSearchService().search(keyword);
        assertEquals(2, byKeyword.size());
        assertTrue(byKeyword.stream().allMatch(item -> item.getTitle().contains("教材")));

        assertEquals(mid.getId(), context.getSearchService().search(
                criteria(null, null, 15.0, 25.0)).get(0).getId());
        assertThrows(BusinessException.class,
                () -> context.getSearchService().search(criteria(null, null, 30.0, 10.0)));
        assertThrows(ValidationException.class,
                () -> context.getSearchService().search(criteria(null, null, Double.NaN, null)));
        assertThrows(ValidationException.class,
                () -> context.getSearchService().search(
                        criteria(null, null, null, Double.POSITIVE_INFINITY)));
        assertThrows(ValidationException.class,
                () -> context.getSearchService().search(criteria(null, null, -1.0, null)));
    }

    @Test
    void sortsByPriceAndOnlyReturnsOnSale() {
        ItemSearchCriteria ascending = criteria(null, null, null, null);
        ascending.setSort(ItemSort.PRICE_ASC);
        List<Item> asc = context.getSearchService().search(ascending);
        assertEquals(List.of(cheap.getId(), mid.getId(), expensive.getId()),
                asc.stream().map(Item::getId).toList());

        ItemSearchCriteria descending = criteria(null, null, null, null);
        descending.setSort(ItemSort.PRICE_DESC);
        List<Item> desc = context.getSearchService().search(descending);
        assertEquals(List.of(expensive.getId(), mid.getId(), cheap.getId()),
                desc.stream().map(Item::getId).toList());

        context.getItemService().offShelf(mid.getId(), alice.getId(), null);
        assertEquals(2, context.getSearchService().search(null).size());
    }

    @Test
    void favoritesFollowOnSaleStateAndAreIdempotent() {
        assertThrows(BusinessException.class,
                () -> context.getSearchService().favorite(bob.getId(), 9999));
        context.getSearchService().favorite(bob.getId(), cheap.getId());
        context.getSearchService().favorite(bob.getId(), cheap.getId());
        assertTrue(context.getSearchService().isFavorite(bob.getId(), cheap.getId()));
        assertEquals(1, context.getSearchService().listFavorites(bob.getId()).size());
        assertTrue(context.getSearchService().listFavorites(alice.getId()).isEmpty());

        context.getSearchService().unfavorite(bob.getId(), cheap.getId());
        assertFalse(context.getSearchService().isFavorite(bob.getId(), cheap.getId()));
        assertTrue(context.getSearchService().listFavorites(bob.getId()).isEmpty());
        context.getSearchService().unfavorite(bob.getId(), cheap.getId());

        context.getItemService().offShelf(mid.getId(), alice.getId(), null);
        assertThrows(BusinessException.class,
                () -> context.getSearchService().favorite(bob.getId(), mid.getId()));
    }

    @Test
    void recordingViewPublishesViewTopic() throws Exception {
        List<DataChangeBus.Topic> topics = new ArrayList<>();
        try (AutoCloseable subscription = DataChangeBus.getInstance()
                .subscribe(topics::add)) {
            context.getSearchService().recordView(alice.getId(), cheap.getId());
        }
        assertTrue(topics.contains(DataChangeBus.Topic.VIEW));
    }

    @Test
    void categoryListsRespectActiveOnly() {
        assertEquals(5, context.getSearchService().listCategories(true).size());
        Category inactive = new Category();
        inactive.setName("停用类别");
        inactive.setDescription("测试");
        inactive.setCo2Factor(1.0);
        inactive.setStatus(CategoryStatus.DISABLED);
        context.getAdminService().addCategory(inactive, TestSupport.admin(context).getId());

        assertEquals(5, context.getSearchService().listCategories(true).size());
        assertEquals(6, context.getSearchService().listCategories(false).size());
    }

    private ItemSearchCriteria criteria(String keyword, Long categoryId, Double min, Double max) {
        ItemSearchCriteria criteria = new ItemSearchCriteria();
        criteria.setKeyword(keyword);
        criteria.setCategoryId(categoryId);
        criteria.setMinPrice(min);
        criteria.setMaxPrice(max);
        return criteria;
    }

    private Item publish(long categoryId, String title, double price, User owner) {
        Item item = new Item();
        item.setCategoryId(categoryId);
        item.setTitle(title);
        item.setDescription("搜索测试物品");
        item.setPrice(price);
        item.setTradeMode(TradeMode.SELL);
        return context.getItemService().publish(item, owner.getId());
    }
}

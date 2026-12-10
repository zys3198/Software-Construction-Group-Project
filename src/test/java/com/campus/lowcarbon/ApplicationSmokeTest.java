package com.campus.lowcarbon;

import com.campus.lowcarbon.app.AppContext;
import com.campus.lowcarbon.config.ConfigManager;
import com.campus.lowcarbon.exception.AuthException;
import com.campus.lowcarbon.exception.BusinessException;
import com.campus.lowcarbon.model.entity.Category;
import com.campus.lowcarbon.model.entity.FlowRecord;
import com.campus.lowcarbon.model.entity.Item;
import com.campus.lowcarbon.model.entity.ItemSearchCriteria;
import com.campus.lowcarbon.model.entity.StatsRow;
import com.campus.lowcarbon.model.entity.User;
import com.campus.lowcarbon.model.enums.ItemStatus;
import com.campus.lowcarbon.model.enums.TradeMode;
import com.campus.lowcarbon.model.enums.TradeType;
import com.campus.lowcarbon.model.enums.UserStatus;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ApplicationSmokeTest {

    @Test
    void fullBusinessFlow() throws IOException {
        AppContext context = TestSupport.reset();
        ConfigManager config = ConfigManager.getInstance();

        User admin = context.getAuthService().login(
                config.adminUsername(), config.adminPassword());
        assertTrue(admin.isAdmin());

        User alice = context.getAuthService().register(
                "alicesmoke", "Test123456", "Test123456");
        User bob = context.getAuthService().register(
                "bobsmoke", "Test123456", "Test123456");
        User bobLogin = context.getAuthService().login("bobsmoke", "Test123456");
        assertEquals(bob.getId(), bobLogin.getId());

        List<Category> categories = context.getSearchService().listCategories(true);
        assertFalse(categories.isEmpty());
        long categoryId = categories.get(0).getId();

        Item published = context.getItemService().publish(
                newItem(categoryId, "二手教材", TradeMode.SELL), alice.getId());
        assertTrue(published.getId() > 0);

        ItemSearchCriteria criteria = new ItemSearchCriteria();
        criteria.setKeyword("教材");
        assertTrue(context.getSearchService().search(criteria).stream()
                .anyMatch(item -> item.getId() == published.getId()));

        context.getSearchService().favorite(bob.getId(), published.getId());
        assertTrue(context.getSearchService().isFavorite(bob.getId(), published.getId()));
        assertEquals(1, context.getSearchService().listFavorites(bob.getId()).size());

        FlowRecord flow = context.getFlowService().initiate(
                published.getId(), bob.getId(), "希望交换");
        context.getFlowService().accept(flow.getId(), alice.getId());
        assertEquals(ItemStatus.LOCKED,
                context.getItemService().get(published.getId()).getStatus());

        context.getFlowService().complete(flow.getId(), alice.getId(), TradeType.SELL);
        assertEquals(ItemStatus.COMPLETED,
                context.getItemService().get(published.getId()).getStatus());
        assertThrows(BusinessException.class, () ->
                context.getFlowService().accept(flow.getId(), alice.getId()));
        assertTrue(context.getAdminService().searchLogs(
                        "FLOW_ACCEPT", null, null, null, 100, admin.getId())
                .stream().anyMatch(log -> "FAIL".equals(log.getResult())));

        context.getReviewService().submit(flow.getId(), bob.getId(), 5, "非常顺利");
        assertTrue(context.getReviewService().hasReviewed(flow.getId(), bob.getId()));
        assertThrows(BusinessException.class, () ->
                context.getReviewService().submit(flow.getId(), bob.getId(), 4, "重复评价"));

        User aliceUpdated = context.getUserService().findById(alice.getId()).orElseThrow();
        assertTrue(aliceUpdated.getCreditScore() >= 100);

        List<StatsRow> personal = context.getStatsService().personal(alice.getId());
        assertTrue(personal.stream().anyMatch(row -> "合计".equals(row.category())
                && row.completedCount() == 1 && row.sellCount() == 1));
        Path csv = config.appHome().resolve("stats.csv");
        context.getStatsService().exportCsv(personal, csv);
        byte[] bytes = Files.readAllBytes(csv);
        assertEquals(0xEF, bytes[0] & 0xFF);
        assertEquals(0xBB, bytes[1] & 0xFF);
        assertEquals(0xBF, bytes[2] & 0xFF);
        String csvText = Files.readString(csv, StandardCharsets.UTF_8);
        assertTrue(csvText.contains("统计范围,分类,发布数,成交数,收藏数"));
        assertTrue(csvText.contains("合计"));
        assertFalse(context.getStatsService().platform(admin.getId()).isEmpty());
        assertTrue(context.getStatsService().personal(bob.getId()).stream()
                .anyMatch(row -> "合计".equals(row.category()) && row.favoriteCount() == 1));

        assertEquals(2, context.getAdminService().searchUsers("smoke", null, admin.getId()).size());
        assertFalse(context.getAdminService().listUserItems(alice.getId(), admin.getId()).isEmpty());
        assertThrows(BusinessException.class, () ->
                context.getAdminService().setUserStatus(
                        bob.getId(), UserStatus.DISABLED, alice.getId()));
        context.getAdminService().setUserStatus(bob.getId(), UserStatus.DISABLED, admin.getId());
        assertThrows(AuthException.class, () ->
                context.getAuthService().login("bobsmoke", "Test123456"));
        context.getAdminService().setUserStatus(bob.getId(), UserStatus.ACTIVE, admin.getId());

        Item second = context.getItemService().publish(
                newItem(categoryId, "旧台灯", TradeMode.EXCHANGE), alice.getId());
        context.getAdminService().violateOffShelf(second.getId(), "测试违规", admin.getId());
        assertEquals(ItemStatus.VIOLATED,
                context.getItemService().get(second.getId()).getStatus());

        assertFalse(context.getAdminService().searchLogs(
                "LOGIN", null, null, null, 100, admin.getId()).isEmpty());
        assertFalse(context.getAdminService().listAllItems("台灯", null, admin.getId()).isEmpty());
        assertFalse(context.getAdminService().listAllCategories(admin.getId()).isEmpty());
        assertThrows(BusinessException.class, () ->
                context.getAdminService().searchUsers("smoke", null, bob.getId()));
        assertThrows(BusinessException.class, () ->
                context.getStatsService().platform(bob.getId()));
    }

    private Item newItem(long categoryId, String title, TradeMode mode) {
        Item item = new Item();
        item.setCategoryId(categoryId);
        item.setTitle(title);
        item.setDescription("冒烟测试物品");
        item.setPrice(20.0);
        item.setTradeMode(mode);
        item.setTags("测试,冒烟");
        return item;
    }
}

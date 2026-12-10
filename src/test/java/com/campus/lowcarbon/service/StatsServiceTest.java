package com.campus.lowcarbon.service;

import com.campus.lowcarbon.TestSupport;
import com.campus.lowcarbon.app.AppContext;
import com.campus.lowcarbon.exception.AppException;
import com.campus.lowcarbon.exception.BusinessException;
import com.campus.lowcarbon.model.entity.FlowRecord;
import com.campus.lowcarbon.model.entity.Item;
import com.campus.lowcarbon.model.entity.StatsRow;
import com.campus.lowcarbon.model.entity.User;
import com.campus.lowcarbon.model.enums.TradeMode;
import com.campus.lowcarbon.model.enums.TradeType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StatsServiceTest {

    private AppContext context;
    private User admin;
    private User alice;
    private User bob;
    private long textbook;

    @BeforeEach
    void setUp() {
        context = TestSupport.reset();
        admin = TestSupport.admin(context);
        alice = TestSupport.register(context, "alice_stats");
        bob = TestSupport.register(context, "bob_stats");
        textbook = TestSupport.categoryId(context, "教材书籍");
    }

    @Test
    void personalStatsCountPublishCompleteSellExchangeAndFavorites() {
        Item sold = TestSupport.publish(context, textbook, "出售教材", "教材", TradeMode.SELL,
                alice.getId());
        Item exchanged = TestSupport.publish(context, textbook, "交换教材", "教材", TradeMode.EXCHANGE,
                alice.getId());
        Item favorited = TestSupport.publish(context, textbook, "收藏教材", "教材", TradeMode.SELL,
                alice.getId());
        completeFlow(sold, bob, TradeType.SELL);
        completeFlow(exchanged, bob, TradeType.EXCHANGE);
        context.getSearchService().favorite(alice.getId(), favorited.getId());

        List<StatsRow> rows = context.getStatsService().personal(alice.getId());
        StatsRow category = rows.stream()
                .filter(row -> row.category().equals("教材书籍"))
                .findFirst().orElseThrow();
        assertEquals("个人统计", category.scope());
        assertEquals(3, category.publishCount());
        assertEquals(2, category.completedCount());
        assertEquals(1, category.sellCount());
        assertEquals(1, category.exchangeCount());
        assertEquals(5.0, category.co2(), 0.001);

        StatsRow total = rows.get(rows.size() - 1);
        assertEquals("合计", total.category());
        assertEquals(3, total.publishCount());
        assertEquals(2, total.completedCount());
        assertEquals(1, total.favoriteCount());
        assertEquals(5.0, total.co2(), 0.001);

        List<StatsRow> bobRows = context.getStatsService().personal(bob.getId());
        StatsRow bobTotal = bobRows.get(bobRows.size() - 1);
        assertEquals(0, bobTotal.completedCount());
        assertEquals(0, bobTotal.publishCount());
    }

    @Test
    void platformStatsRequireAdminAndAggregateAllUsers() {
        Item item = TestSupport.publish(context, textbook, "平台教材", "教材", TradeMode.SELL,
                alice.getId());
        completeFlow(item, bob, TradeType.SELL);
        assertThrows(BusinessException.class,
                () -> context.getStatsService().platform(alice.getId()));
        assertThrows(BusinessException.class,
                () -> context.getStatsService().platform(9999));

        List<StatsRow> rows = context.getStatsService().platform(admin.getId());
        StatsRow total = rows.get(rows.size() - 1);
        assertEquals("全平台统计", total.scope());
        assertEquals(1, total.publishCount());
        assertEquals(1, total.completedCount());
        assertEquals(1, total.sellCount());
        assertEquals(0, total.favoriteCount());
        assertEquals(2.5, total.co2(), 0.001);
    }

    @Test
    void exportRejectsEmptyRowsAndWritesUtf8Csv(@TempDir Path tempDir) throws Exception {
        assertThrows(AppException.class,
                () -> context.getStatsService().exportCsv(List.of(), tempDir.resolve("empty.csv")));
        assertThrows(AppException.class,
                () -> context.getStatsService().exportCsv(null, tempDir.resolve("null.csv")));

        List<StatsRow> rows = List.of(new StatsRow("个人统计", "教材书籍", 2, 1, 0, 1, 0,
                2.5, "2026-12-09 10:00:00"));
        Path target = tempDir.resolve("nested").resolve("stats.csv");
        context.getStatsService().exportCsv(rows, target);
        assertTrue(Files.isRegularFile(target));
        String content = Files.readString(target, StandardCharsets.UTF_8);
        assertTrue(content.startsWith("\uFEFF"));
        assertTrue(content.contains("统计范围,分类,发布数,成交数,收藏数,售卖数,交换数"));
        assertTrue(content.contains("个人统计,教材书籍,2,1,0,1,0,2.50"));
    }

    private void completeFlow(Item item, User buyer, TradeType type) {
        FlowRecord flow = context.getFlowService().initiate(item.getId(), buyer.getId(), null);
        context.getFlowService().accept(flow.getId(), item.getOwnerId());
        context.getFlowService().complete(flow.getId(), item.getOwnerId(), type);
    }
}

package com.campus.lowcarbon.service;

import com.campus.lowcarbon.TestSupport;
import com.campus.lowcarbon.app.AppContext;
import com.campus.lowcarbon.exception.AppException;
import com.campus.lowcarbon.exception.BusinessException;
import com.campus.lowcarbon.exception.ValidationException;
import com.campus.lowcarbon.model.entity.Category;
import com.campus.lowcarbon.model.entity.FlowRecord;
import com.campus.lowcarbon.model.entity.Item;
import com.campus.lowcarbon.model.entity.OperationLog;
import com.campus.lowcarbon.model.entity.User;
import com.campus.lowcarbon.model.enums.CategoryStatus;
import com.campus.lowcarbon.model.enums.FlowStatus;
import com.campus.lowcarbon.model.enums.ItemStatus;
import com.campus.lowcarbon.model.enums.TradeMode;
import com.campus.lowcarbon.model.enums.TradeType;
import com.campus.lowcarbon.model.enums.UserStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AdminServiceTest {

    private AppContext context;
    private User admin;
    private User alice;
    private User bob;
    private long textbook;

    @BeforeEach
    void setUp() {
        context = TestSupport.reset();
        admin = TestSupport.admin(context);
        alice = TestSupport.register(context, "aliceops");
        bob = TestSupport.register(context, "bobops");
        textbook = TestSupport.categoryId(context, "教材书籍");
    }

    @Test
    void everyOperationRejectsNonAdmin() {
        Category category = category("越权分类", 1.0, CategoryStatus.ACTIVE);
        assertThrows(BusinessException.class,
                () -> context.getAdminService().searchUsers(null, null, alice.getId()));
        assertThrows(BusinessException.class,
                () -> context.getAdminService().setUserStatus(bob.getId(), UserStatus.DISABLED,
                        alice.getId()));
        assertThrows(BusinessException.class,
                () -> context.getAdminService().listAllItems(null, null, alice.getId()));
        assertThrows(BusinessException.class,
                () -> context.getAdminService().listUserItems(alice.getId(), bob.getId()));
        assertThrows(BusinessException.class,
                () -> context.getAdminService().violateOffShelf(1, "违规", alice.getId()));
        assertThrows(BusinessException.class,
                () -> context.getAdminService().listAllCategories(alice.getId()));
        assertThrows(BusinessException.class,
                () -> context.getAdminService().addCategory(category, alice.getId()));
        assertThrows(BusinessException.class,
                () -> context.getAdminService().updateCategory(category, alice.getId()));
        assertThrows(BusinessException.class,
                () -> context.getAdminService().deleteCategory(1, alice.getId()));
        assertThrows(BusinessException.class,
                () -> context.getAdminService().searchLogs(null, null, null, null, 10, alice.getId()));
        assertThrows(BusinessException.class,
                () -> context.getAdminService().backupDatabase(
                        Path.of("target", "test-home", "unauthorized.db"), alice.getId()));
        assertThrows(BusinessException.class,
                () -> context.getAdminService().restoreDatabase(
                        Path.of("target", "test-home", "unauthorized.db"), alice.getId()));
    }

    @Test
    void userStatusRulesAndSearch() {
        assertThrows(BusinessException.class,
                () -> context.getAdminService().setUserStatus(admin.getId(), UserStatus.DISABLED,
                        admin.getId()));
        assertThrows(BusinessException.class,
                () -> context.getAdminService().setUserStatus(bob.getId(), UserStatus.DISABLED,
                        9999));
        assertThrows(BusinessException.class,
                () -> context.getAdminService().setUserStatus(9999, UserStatus.DISABLED,
                        admin.getId()));

        context.getAdminService().setUserStatus(bob.getId(), UserStatus.ACTIVE, admin.getId());
        context.getAdminService().setUserStatus(bob.getId(), UserStatus.DISABLED, admin.getId());
        assertEquals(UserStatus.DISABLED,
                context.getAdminService().searchUsers("bobops", null, admin.getId()).get(0).getStatus());
        context.getAdminService().setUserStatus(bob.getId(), UserStatus.ACTIVE, admin.getId());
        assertEquals(1, context.getAdminService().searchUsers("aliceops", null, admin.getId()).size());
        assertEquals(2, context.getAdminService().searchUsers("ops", UserStatus.ACTIVE,
                admin.getId()).size());
        assertEquals(0, context.getAdminService().searchUsers("nobody", null, admin.getId()).size());
    }

    @Test
    void categoryLifecycleAndValidation() {
        assertThrows(ValidationException.class,
                () -> context.getAdminService().addCategory(category(" ", 1.0, null), admin.getId()));
        assertThrows(ValidationException.class,
                () -> context.getAdminService().addCategory(category("负数系数", -1, null),
                        admin.getId()));
        Category added = category("新分类", 1.5, null);
        context.getAdminService().addCategory(added, admin.getId());
        assertTrue(added.getId() > 0);
        assertTrue(context.getAdminService().listAllCategories(admin.getId()).stream()
                .anyMatch(category -> category.getName().equals("新分类")));
        assertThrows(ValidationException.class,
                () -> context.getAdminService().addCategory(category("新分类", 1.0, null),
                        admin.getId()));

        Category copy = category("名称", 2.0, CategoryStatus.ACTIVE);
        context.getAdminService().addCategory(copy, admin.getId());
        Category conflict = category("新分类", 2.0, CategoryStatus.ACTIVE);
        conflict.setId(copy.getId());
        assertThrows(ValidationException.class,
                () -> context.getAdminService().updateCategory(conflict, admin.getId()));

        Category missing = category("不存在", 1.0, null);
        missing.setId(9999);
        assertThrows(BusinessException.class,
                () -> context.getAdminService().updateCategory(missing, admin.getId()));
        assertThrows(ValidationException.class,
                () -> context.getAdminService().updateCategory(category(" ", 1.0, null),
                        admin.getId()));

        Category renamed = category("改名分类", 3.0, CategoryStatus.DISABLED);
        renamed.setId(copy.getId());
        context.getAdminService().updateCategory(renamed, admin.getId());
        Category updated = context.getAdminService().listAllCategories(admin.getId()).stream()
                .filter(category -> category.getId() == copy.getId())
                .findFirst().orElseThrow();
        assertEquals("改名分类", updated.getName());
        assertEquals(CategoryStatus.DISABLED, updated.getStatus());

        Item item = TestSupport.publish(context, added.getId(), "引用分类", null, TradeMode.SELL,
                alice.getId());
        assertThrows(BusinessException.class,
                () -> context.getAdminService().deleteCategory(added.getId(), admin.getId()));
        context.getAdminService().deleteCategory(copy.getId(), admin.getId());
        assertFalse(context.getAdminService().listAllCategories(admin.getId()).stream()
                .anyMatch(category -> category.getId() == copy.getId()));
        assertThrows(BusinessException.class,
                () -> context.getAdminService().deleteCategory(9999, admin.getId()));
        assertTrue(context.getAdminService().listUserItems(alice.getId(), admin.getId()).stream()
                .anyMatch(found -> found.getId() == item.getId()));
        assertEquals(1, context.getAdminService().listAllItems("引用", null, admin.getId()).size());
    }

    @Test
    void violateOffShelfCancelsFlowsAndChecksState() {
        Item item = TestSupport.publish(context, textbook, "违规教材", "教材", TradeMode.SELL,
                alice.getId());
        FlowRecord flow = context.getFlowService().initiate(item.getId(), bob.getId(), null);
        context.getFlowService().accept(flow.getId(), alice.getId());

        assertThrows(ValidationException.class,
                () -> context.getAdminService().violateOffShelf(item.getId(), " ", admin.getId()));
        assertThrows(ValidationException.class,
                () -> context.getAdminService().violateOffShelf(item.getId(), "因".repeat(201),
                        admin.getId()));
        assertThrows(BusinessException.class,
                () -> context.getAdminService().violateOffShelf(9999, "违规", admin.getId()));

        context.getAdminService().violateOffShelf(item.getId(), "违规内容", admin.getId());
        assertEquals(ItemStatus.VIOLATED, context.getItemService().get(item.getId()).getStatus());
        assertEquals(FlowStatus.CANCELLED, context.getFlowService().get(flow.getId()).getStatus());
        assertThrows(BusinessException.class,
                () -> context.getAdminService().violateOffShelf(item.getId(), "再次", admin.getId()));

        Item completed = TestSupport.publish(context, textbook, "已完成教材", "教材", TradeMode.SELL,
                alice.getId());
        FlowRecord done = context.getFlowService().initiate(completed.getId(), bob.getId(), null);
        context.getFlowService().accept(done.getId(), alice.getId());
        context.getFlowService().complete(done.getId(), alice.getId(), TradeType.SELL);
        assertThrows(BusinessException.class,
                () -> context.getAdminService().violateOffShelf(completed.getId(), "违规", admin.getId()));
    }

    @Test
    void searchLogsValidatesRangeAndFilters() {
        TestSupport.publish(context, textbook, "日志教材", "教材", TradeMode.SELL, alice.getId());
        LocalDate today = LocalDate.now();
        assertThrows(ValidationException.class,
                () -> context.getAdminService().searchLogs(null, null, today, today.minusDays(1),
                        100, admin.getId()));
        List<OperationLog> byUser = context.getAdminService().searchLogs(
                null, "aliceops", null, null, 100, admin.getId());
        assertFalse(byUser.isEmpty());
        assertTrue(byUser.stream().allMatch(log -> "aliceops".equals(log.getUsername())));
        List<OperationLog> todayLogs = context.getAdminService().searchLogs(
                "ITEM_PUBLISH", null, today, today, 100, admin.getId());
        assertFalse(todayLogs.isEmpty());
        assertTrue(context.getAdminService().searchLogs(
                null, null, today.plusDays(1), today.plusDays(2), 100, admin.getId()).isEmpty());
        assertEquals(1, context.getAdminService().searchLogs(null, null, null, null, 0,
                admin.getId()).size());
    }

    @Test
    void backupAndRestoreRoundTrip(@TempDir Path tempDir) throws Exception {
        Path backup = tempDir.resolve("backup.db");
        context.getAdminService().backupDatabase(backup, admin.getId());
        assertTrue(Files.isRegularFile(backup));

        TestSupport.register(context, "afterbackup");
        context.getAdminService().restoreDatabase(backup, admin.getId());
        assertTrue(context.getAdminService().searchUsers("afterbackup", null, admin.getId()).isEmpty());
        assertFalse(context.getAdminService().searchLogs("ADMIN_DB_RESTORE", null, null, null,
                100, admin.getId()).isEmpty());

        Path invalid = tempDir.resolve("invalid.db");
        Files.writeString(invalid, "not a database");
        AppException invalidError = assertThrows(AppException.class,
                () -> context.getAdminService().restoreDatabase(invalid, admin.getId()));
        assertTrue(invalidError.getMessage().contains("不是有效的"));
        assertFalse(context.getAdminService().searchUsers("aliceops", null, admin.getId()).isEmpty());

        Path incomplete = tempDir.resolve("incomplete.db");
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + incomplete);
             Statement statement = connection.createStatement()) {
            statement.execute("CREATE TABLE user (id INTEGER PRIMARY KEY)");
        }
        AppException incompleteError = assertThrows(AppException.class,
                () -> context.getAdminService().restoreDatabase(incomplete, admin.getId()));
        assertTrue(incompleteError.getMessage().contains("缺少数据表"));
        assertFalse(context.getAdminService().searchUsers("aliceops", null, admin.getId()).isEmpty());

        assertThrows(ValidationException.class,
                () -> context.getAdminService().restoreDatabase(tempDir.resolve("missing.db"),
                        admin.getId()));
        assertThrows(ValidationException.class,
                () -> context.getAdminService().backupDatabase(
                        com.campus.lowcarbon.config.ConfigManager.getInstance().dbPath(),
                        admin.getId()));
    }

    @Test
    void restoreUpgradesLegacyBackupWithoutItemView(@TempDir Path tempDir) throws Exception {
        Path legacy = tempDir.resolve("legacy.db");
        context.getAdminService().backupDatabase(legacy, admin.getId());
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + legacy);
             Statement statement = connection.createStatement()) {
            statement.execute("DROP TABLE item_view");
        }

        context.getAdminService().restoreDatabase(legacy, admin.getId());

        Path db = com.campus.lowcarbon.config.ConfigManager.getInstance().dbPath();
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + db);
             Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery(
                     "SELECT name FROM sqlite_master WHERE type = 'table' AND name = 'item_view'")) {
            assertTrue(resultSet.next());
        }
        assertFalse(context.getAdminService().searchUsers("admin", null, admin.getId()).isEmpty());
    }

    @Test
    void restoreStopsWhenCheckpointCannotTruncate(@TempDir Path tempDir) throws Exception {
        Path backup = tempDir.resolve("backup.db");
        context.getAdminService().backupDatabase(backup, admin.getId());

        Path dbPath = com.campus.lowcarbon.config.ConfigManager.getInstance().dbPath();
        try (Connection writer = DriverManager.getConnection("jdbc:sqlite:" + dbPath);
             Statement setup = writer.createStatement()) {
            try (java.sql.ResultSet resultSet = setup.executeQuery("PRAGMA journal_mode=WAL")) {
                assertTrue(resultSet.next());
            }
            setup.execute("CREATE TABLE checkpoint_probe (id INTEGER PRIMARY KEY, value TEXT)");
            setup.execute("INSERT INTO checkpoint_probe (value) VALUES ('probe')");
            try (Connection reader = DriverManager.getConnection("jdbc:sqlite:" + dbPath);
                 Statement statement = reader.createStatement()) {
                reader.setAutoCommit(false);
                java.sql.ResultSet resultSet = statement.executeQuery("SELECT COUNT(*) FROM user");
                assertTrue(resultSet.next());

                AppException error = assertThrows(AppException.class,
                        () -> context.getAdminService().restoreDatabase(backup, admin.getId()));
                assertTrue(error.getMessage().contains("活动连接"));
                assertFalse(context.getAdminService().searchUsers("aliceops", null,
                        admin.getId()).isEmpty());
                resultSet.close();
            }
        }
    }

    private Category category(String name, double factor, CategoryStatus status) {
        Category category = new Category();
        category.setName(name);
        category.setDescription("测试分类");
        category.setCo2Factor(factor);
        category.setStatus(status);
        return category;
    }
}

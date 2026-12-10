package com.campus.lowcarbon;

import com.campus.lowcarbon.app.AppContext;
import com.campus.lowcarbon.config.ConfigManager;
import com.campus.lowcarbon.db.DatabaseManager;
import com.campus.lowcarbon.db.SchemaInitializer;
import com.campus.lowcarbon.model.entity.Category;
import com.campus.lowcarbon.model.entity.Item;
import com.campus.lowcarbon.model.entity.User;
import com.campus.lowcarbon.model.enums.TradeMode;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;

/**
 * 每个用例重建 target/test-home 下的数据库。用例共用同一个 SQLite 文件与应用单例，
 * JUnit 并行执行已在 junit-platform.properties 中关闭。
 */
public final class TestSupport {

    private static final Path HOME = Path.of("target", "test-home").toAbsolutePath().normalize();
    private static boolean prepared;

    private TestSupport() {
    }

    public static synchronized AppContext reset() {
        try {
            if (!prepared) {
                System.setProperty("lowcarbon.home", HOME.toString());
                deleteRecursively(HOME);
                prepared = true;
            }
            ConfigManager config = ConfigManager.getInstance();
            Path db = config.dbPath();
            Files.deleteIfExists(db);
            Files.deleteIfExists(Path.of(db + "-wal"));
            Files.deleteIfExists(Path.of(db + "-shm"));
            new SchemaInitializer(DatabaseManager.getInstance(), config).initialize();
            AppContext context = AppContext.create();
            context.setCurrentUser(null);
            return context;
        } catch (IOException e) {
            throw new IllegalStateException("初始化测试数据库失败", e);
        }
    }

    public static User admin(AppContext context) {
        ConfigManager config = ConfigManager.getInstance();
        return context.getAuthService().login(config.adminUsername(), config.adminPassword());
    }

    public static User register(AppContext context, String username) {
        return context.getAuthService().register(username, "Test123456", "Test123456");
    }

    public static long categoryId(AppContext context, String name) {
        return context.getSearchService().listCategories(true).stream()
                .filter(category -> category.getName().equals(name))
                .map(Category::getId)
                .findFirst()
                .orElseThrow();
    }

    public static Item publish(AppContext context, long categoryId, String title, String tags,
                               TradeMode mode, long ownerId) {
        Item item = new Item();
        item.setCategoryId(categoryId);
        item.setTitle(title);
        item.setDescription("集成测试物品");
        item.setPrice(20.0);
        item.setTradeMode(mode);
        item.setTags(tags);
        return context.getItemService().publish(item, ownerId);
    }

    private static void deleteRecursively(Path path) throws IOException {
        if (!Files.exists(path)) {
            return;
        }
        try (var stream = Files.walk(path)) {
            for (Path current : stream.sorted(Comparator.reverseOrder()).toList()) {
                Files.deleteIfExists(current);
            }
        }
    }
}

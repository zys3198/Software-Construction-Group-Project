package com.campus.lowcarbon.db;

import com.campus.lowcarbon.config.ConfigManager;
import com.campus.lowcarbon.exception.DaoException;
import com.campus.lowcarbon.util.DateUtil;
import com.campus.lowcarbon.util.LogUtil;
import com.campus.lowcarbon.util.PasswordUtil;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * 首次启动建表并补齐初始管理员。建表 SQL 与应用共用同一份 sql/schema.sql。
 */
public final class SchemaInitializer {

    private final DatabaseManager databaseManager;
    private final ConfigManager configManager;

    public SchemaInitializer(DatabaseManager databaseManager, ConfigManager configManager) {
        this.databaseManager = databaseManager;
        this.configManager = configManager;
    }

    public void initialize() {
        String script = loadSchemaScript();
        databaseManager.withConnection(connection -> {
            executeScript(connection, script);
            return null;
        });
        ensureDefaultAdmin();
        LogUtil.info("数据库初始化完成：" + databaseManager.getDbPath());
    }

    /**
     * 对备份文件执行当前版本的建表脚本，用于把缺少新表的旧备份补齐。
     * 脚本全部使用 IF NOT EXISTS 与 INSERT OR IGNORE，不会覆盖备份中的业务数据。
     */
    public static void upgrade(Path file) {
        String script = loadSchemaScript();
        try (Connection connection = DriverManager.getConnection(
                "jdbc:sqlite:" + file.toAbsolutePath().normalize())) {
            executeScript(connection, script);
        } catch (SQLException e) {
            throw new DaoException("升级备份文件失败：" + e.getMessage(), e);
        }
    }

    private static String loadSchemaScript() {
        try (InputStream input = SchemaInitializer.class.getResourceAsStream("/schema.sql")) {
            if (input == null) {
                throw new IllegalStateException("找不到数据库初始化脚本 schema.sql");
            }
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("读取数据库初始化脚本失败", e);
        }
    }

    private static void executeScript(Connection connection, String script) throws SQLException {
        List<String> statements = new ArrayList<>();
        for (String part : script.split(";")) {
            String statement = part.trim();
            if (!statement.isEmpty()) {
                statements.add(statement);
            }
        }
        try (Statement statement = connection.createStatement()) {
            for (String sql : statements) {
                statement.execute(sql);
            }
        }
    }

    private void ensureDefaultAdmin() {
        String username = configManager.adminUsername();
        databaseManager.withConnection(connection -> {
            if (userExists(connection, username)) {
                return null;
            }
            String salt = PasswordUtil.newSalt();
            String hash = PasswordUtil.hash(salt, configManager.adminPassword());
            String sql = "INSERT INTO user (username, password_hash, salt, role, credit_score, status, created_at) "
                    + "VALUES (?, ?, ?, 'ADMIN', 100, 'ACTIVE', ?)";
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, username);
                statement.setString(2, hash);
                statement.setString(3, salt);
                statement.setString(4, DateUtil.nowText());
                statement.executeUpdate();
            }
            LogUtil.info("已创建初始管理员账号：" + username);
            return null;
        });
    }

    private boolean userExists(Connection connection, String username) throws SQLException {
        try (PreparedStatement statement =
                     connection.prepareStatement("SELECT 1 FROM user WHERE username = ?")) {
            statement.setString(1, username);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }
}

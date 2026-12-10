package com.campus.lowcarbon.db;

import com.campus.lowcarbon.config.ConfigManager;
import com.campus.lowcarbon.exception.DaoException;
import com.campus.lowcarbon.util.LogUtil;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

/**
 * 数据库连接单例。连接每次新建，事务连接通过 ThreadLocal 在同一线程内共享。
 */
public final class DatabaseManager {

    private static final List<String> CORE_TABLES = List.of(
            "user", "category", "item", "favorite", "flow_record", "review",
            "operation_log", "app_config");

    private static final List<String> REQUIRED_TABLES = List.of(
            "user", "category", "item", "favorite", "flow_record", "review",
            "operation_log", "app_config", "item_view");

    private static final DatabaseManager INSTANCE = new DatabaseManager();

    private final Path dbPath;
    private final String url;
    private final ThreadLocal<Connection> transactionConnection = new ThreadLocal<>();

    private DatabaseManager() {
        this.dbPath = ConfigManager.getInstance().dbPath();
        try {
            Path parent = dbPath.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Class.forName("org.sqlite.JDBC");
        } catch (Exception e) {
            throw new IllegalStateException("初始化 SQLite 驱动失败", e);
        }
        this.url = "jdbc:sqlite:" + dbPath.toAbsolutePath();
    }

    public static DatabaseManager getInstance() {
        return INSTANCE;
    }

    public Path getDbPath() {
        return dbPath;
    }

    public void vacuumInto(Path target) {
        Path absolute = target.toAbsolutePath().normalize();
        withConnection(connection -> {
            try (Statement statement = connection.createStatement()) {
                // WHY: VACUUM INTO 不支持参数绑定，路径中的单引号在此转义，SpotBugs 告警见 docs/静态分析报告。
                statement.execute("VACUUM INTO '" + absolute.toString().replace("'", "''") + "'");
            }
            return null;
        });
    }

    public void checkpoint() {
        withConnection(connection -> {
            try (Statement statement = connection.createStatement();
                 ResultSet resultSet = statement.executeQuery("PRAGMA wal_checkpoint(TRUNCATE)")) {
                if (!resultSet.next()) {
                    throw new DaoException("数据库检查点未返回结果", null);
                }
                if (resultSet.getInt(1) != 0) {
                    throw new DaoException("数据库仍有活动连接，检查点未完成", null);
                }
            }
            return null;
        });
    }

    public void verifyLegacyDatabaseFile(Path file) {
        verifyDatabaseFile(file, CORE_TABLES);
    }

    public void verifyDatabaseFile(Path file) {
        verifyDatabaseFile(file, REQUIRED_TABLES);
    }

    private void verifyDatabaseFile(Path file, List<String> requiredTables) {
        Path absolute = file.toAbsolutePath().normalize();
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + absolute);
             Statement statement = connection.createStatement()) {
            try (ResultSet resultSet = statement.executeQuery("PRAGMA integrity_check")) {
                if (!resultSet.next() || !"ok".equalsIgnoreCase(resultSet.getString(1))) {
                    throw new DaoException("备份文件完整性检查未通过", null);
                }
            }
            Set<String> tables = new HashSet<>();
            try (ResultSet resultSet = statement.executeQuery(
                    "SELECT name FROM sqlite_master WHERE type = 'table'")) {
                while (resultSet.next()) {
                    tables.add(resultSet.getString(1));
                }
            }
            for (String required : requiredTables) {
                if (!tables.contains(required)) {
                    throw new DaoException("备份文件缺少数据表：" + required
                            + "（请使用当前版本生成的备份）", null);
                }
            }
            try (ResultSet resultSet = statement.executeQuery("PRAGMA foreign_key_check")) {
                if (resultSet.next()) {
                    throw new DaoException("备份文件存在外键引用错误", null);
                }
            }
        } catch (SQLException e) {
            throw new DaoException("备份文件不是有效的 SQLite 数据库：" + e.getMessage(), e);
        }
    }

    public <T> T withConnection(SqlWork<T> work) {
        Connection transaction = transactionConnection.get();
        if (transaction != null) {
            try {
                return work.execute(transaction);
            } catch (SQLException e) {
                throw new DaoException("数据库访问失败：" + e.getMessage(), e);
            }
        }
        try (Connection connection = openConnection()) {
            return work.execute(connection);
        } catch (SQLException e) {
            throw new DaoException("数据库访问失败：" + e.getMessage(), e);
        }
    }

    public void runInTransaction(Runnable work) {
        inTransaction(() -> {
            work.run();
            return null;
        });
    }

    public <T> T inTransaction(Supplier<T> work) {
        Connection existing = transactionConnection.get();
        if (existing != null) {
            return work.get();
        }
        Connection connection = null;
        try {
            connection = openConnection();
            connection.setAutoCommit(false);
            transactionConnection.set(connection);
            T result = work.get();
            connection.commit();
            return result;
        } catch (RuntimeException | Error e) {
            rollbackQuietly(connection);
            throw e;
        } catch (SQLException e) {
            rollbackQuietly(connection);
            throw new DaoException("数据库事务失败：" + e.getMessage(), e);
        } finally {
            transactionConnection.remove();
            closeQuietly(connection);
        }
    }

    private Connection openConnection() throws SQLException {
        Connection connection = DriverManager.getConnection(url);
        try (Statement statement = connection.createStatement()) {
            statement.execute("PRAGMA foreign_keys = ON");
            statement.execute("PRAGMA busy_timeout = 5000");
        }
        return connection;
    }

    private void rollbackQuietly(Connection connection) {
        if (connection == null) {
            return;
        }
        try {
            connection.rollback();
        } catch (SQLException e) {
            LogUtil.error("事务回滚失败", e);
        }
    }

    private void closeQuietly(Connection connection) {
        if (connection == null) {
            return;
        }
        try {
            connection.close();
        } catch (SQLException e) {
            LogUtil.error("关闭数据库连接失败", e);
        }
    }
}

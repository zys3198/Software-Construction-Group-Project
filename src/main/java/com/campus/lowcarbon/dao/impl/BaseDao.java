package com.campus.lowcarbon.dao.impl;

import com.campus.lowcarbon.db.DatabaseManager;
import com.campus.lowcarbon.exception.DaoException;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO 模板方法基类：统一连接获取、参数绑定、异常转换与资源关闭。
 */
public abstract class BaseDao {

    protected final DatabaseManager db = DatabaseManager.getInstance();

    protected <T> List<T> queryList(String sql, RowMapper<T> mapper, Object... params) {
        return db.withConnection(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                bind(statement, params);
                try (ResultSet resultSet = statement.executeQuery()) {
                    List<T> result = new ArrayList<>();
                    while (resultSet.next()) {
                        result.add(mapper.map(resultSet));
                    }
                    return result;
                }
            }
        });
    }

    protected <T> T queryOne(String sql, RowMapper<T> mapper, Object... params) {
        List<T> result = queryList(sql, mapper, params);
        return result.isEmpty() ? null : result.get(0);
    }

    protected long queryLong(String sql, Object... params) {
        return db.withConnection(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                bind(statement, params);
                try (ResultSet resultSet = statement.executeQuery()) {
                    return resultSet.next() ? resultSet.getLong(1) : 0L;
                }
            }
        });
    }

    protected double queryDouble(String sql, Object... params) {
        return db.withConnection(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                bind(statement, params);
                try (ResultSet resultSet = statement.executeQuery()) {
                    return resultSet.next() ? resultSet.getDouble(1) : 0D;
                }
            }
        });
    }

    protected String queryString(String sql, Object... params) {
        return db.withConnection(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                bind(statement, params);
                try (ResultSet resultSet = statement.executeQuery()) {
                    return resultSet.next() ? resultSet.getString(1) : null;
                }
            }
        });
    }

    protected int update(String sql, Object... params) {
        return db.withConnection(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                bind(statement, params);
                return statement.executeUpdate();
            }
        });
    }

    protected long insert(String sql, Object... params) {
        return db.withConnection(connection -> {
            try (PreparedStatement statement =
                         connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                bind(statement, params);
                statement.executeUpdate();
                try (ResultSet keys = statement.getGeneratedKeys()) {
                    if (keys.next()) {
                        return keys.getLong(1);
                    }
                }
                throw new DaoException("插入成功但未取得自增主键", null);
            }
        });
    }

    private void bind(PreparedStatement statement, Object[] params) throws SQLException {
        if (params == null) {
            return;
        }
        for (int i = 0; i < params.length; i++) {
            Object value = params[i];
            if (value == null) {
                statement.setObject(i + 1, null);
            } else if (value instanceof Enum<?> enumValue) {
                statement.setString(i + 1, enumValue.name());
            } else {
                statement.setObject(i + 1, value);
            }
        }
    }
}

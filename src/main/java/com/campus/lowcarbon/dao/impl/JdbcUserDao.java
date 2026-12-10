package com.campus.lowcarbon.dao.impl;

import com.campus.lowcarbon.dao.UserDao;
import com.campus.lowcarbon.model.entity.User;
import com.campus.lowcarbon.model.enums.Role;
import com.campus.lowcarbon.model.enums.UserStatus;
import com.campus.lowcarbon.util.DateUtil;

import java.util.List;
import java.util.Optional;

public class JdbcUserDao extends BaseDao implements UserDao {

    private static final String BASE_SELECT = "SELECT id, username, password_hash, salt, role, "
            + "credit_score, status, created_at, updated_at FROM user";

    private User map(java.sql.ResultSet resultSet) throws java.sql.SQLException {
        User user = new User();
        user.setId(resultSet.getLong("id"));
        user.setUsername(resultSet.getString("username"));
        user.setPasswordHash(resultSet.getString("password_hash"));
        user.setSalt(resultSet.getString("salt"));
        user.setRole(Role.fromDb(resultSet.getString("role")));
        user.setCreditScore(resultSet.getInt("credit_score"));
        user.setStatus(UserStatus.fromDb(resultSet.getString("status")));
        user.setCreatedAt(DateUtil.parse(resultSet.getString("created_at")));
        user.setUpdatedAt(DateUtil.parse(resultSet.getString("updated_at")));
        return user;
    }

    @Override
    public Optional<User> findById(long id) {
        return Optional.ofNullable(queryOne(BASE_SELECT + " WHERE id = ?", this::map, id));
    }

    @Override
    public Optional<User> findByUsername(String username) {
        return Optional.ofNullable(
                queryOne(BASE_SELECT + " WHERE username = ?", this::map, username));
    }

    @Override
    public long insert(User user) {
        String sql = "INSERT INTO user (username, password_hash, salt, role, credit_score, "
                + "status, created_at, updated_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        return insert(sql,
                user.getUsername(),
                user.getPasswordHash(),
                user.getSalt(),
                user.getRole(),
                user.getCreditScore(),
                user.getStatus(),
                DateUtil.format(user.getCreatedAt()) == null ? DateUtil.nowText()
                        : DateUtil.format(user.getCreatedAt()),
                DateUtil.format(user.getUpdatedAt()));
    }

    @Override
    public void updatePassword(long userId, String passwordHash, String salt) {
        update("UPDATE user SET password_hash = ?, salt = ?, updated_at = ? WHERE id = ?",
                passwordHash, salt, DateUtil.nowText(), userId);
    }

    @Override
    public void updateCredit(long userId, int creditScore) {
        update("UPDATE user SET credit_score = ?, updated_at = ? WHERE id = ?",
                creditScore, DateUtil.nowText(), userId);
    }

    @Override
    public void updateStatus(long userId, UserStatus status) {
        update("UPDATE user SET status = ?, updated_at = ? WHERE id = ?",
                status, DateUtil.nowText(), userId);
    }

    @Override
    public List<User> search(String keyword, UserStatus status) {
        StringBuilder sql = new StringBuilder(BASE_SELECT).append(" WHERE 1 = 1");
        java.util.List<Object> params = new java.util.ArrayList<>();
        if (keyword != null && !keyword.isBlank()) {
            sql.append(" AND username LIKE ?");
            params.add("%" + keyword.trim() + "%");
        }
        if (status != null) {
            sql.append(" AND status = ?");
            params.add(status);
        }
        sql.append(" ORDER BY id");
        return queryList(sql.toString(), this::map, params.toArray());
    }

    @Override
    public long countAll() {
        return queryLong("SELECT COUNT(*) FROM user");
    }
}

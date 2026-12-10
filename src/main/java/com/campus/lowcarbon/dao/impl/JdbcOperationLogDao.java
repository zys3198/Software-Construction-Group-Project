package com.campus.lowcarbon.dao.impl;

import com.campus.lowcarbon.dao.OperationLogDao;
import com.campus.lowcarbon.model.entity.OperationLog;
import com.campus.lowcarbon.util.DateUtil;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class JdbcOperationLogDao extends BaseDao implements OperationLogDao {

    private static final String BASE_SELECT = "SELECT l.id, l.user_id, u.username, l.action, "
            + "l.target_type, l.target_id, l.detail, l.result, l.created_at "
            + "FROM operation_log l LEFT JOIN user u ON u.id = l.user_id";

    private OperationLog map(ResultSet resultSet) throws SQLException {
        OperationLog log = new OperationLog();
        log.setId(resultSet.getLong("id"));
        long userId = resultSet.getLong("user_id");
        log.setUserId(resultSet.wasNull() ? null : userId);
        log.setUsername(resultSet.getString("username"));
        log.setAction(resultSet.getString("action"));
        log.setTargetType(resultSet.getString("target_type"));
        long targetId = resultSet.getLong("target_id");
        log.setTargetId(resultSet.wasNull() ? null : targetId);
        log.setDetail(resultSet.getString("detail"));
        log.setResult(resultSet.getString("result"));
        log.setCreatedAt(DateUtil.parse(resultSet.getString("created_at")));
        return log;
    }

    @Override
    public void insert(OperationLog log) {
        update("INSERT INTO operation_log (user_id, action, target_type, target_id, detail, "
                        + "result, created_at) VALUES (?, ?, ?, ?, ?, ?, ?)",
                log.getUserId(), log.getAction(), log.getTargetType(), log.getTargetId(),
                log.getDetail(), log.getResult(),
                log.getCreatedAt() == null ? DateUtil.nowText() : DateUtil.format(log.getCreatedAt()));
    }

    @Override
    public List<OperationLog> search(String keyword, String username, LocalDate from, LocalDate to,
                                     int limit) {
        StringBuilder sql = new StringBuilder(BASE_SELECT).append(" WHERE 1 = 1");
        List<Object> params = new ArrayList<>();
        if (keyword != null && !keyword.isBlank()) {
            String pattern = "%" + keyword.trim() + "%";
            sql.append(" AND (u.username LIKE ? OR l.action LIKE ? OR l.detail LIKE ?)");
            params.add(pattern);
            params.add(pattern);
            params.add(pattern);
        }
        if (username != null && !username.isBlank()) {
            sql.append(" AND u.username LIKE ?");
            params.add("%" + username.trim() + "%");
        }
        if (from != null) {
            sql.append(" AND l.created_at >= ?");
            params.add(from + " 00:00:00");
        }
        if (to != null) {
            sql.append(" AND l.created_at <= ?");
            params.add(to + " 23:59:59");
        }
        sql.append(" ORDER BY l.id DESC LIMIT ?");
        params.add(limit);
        return queryList(sql.toString(), this::map, params.toArray());
    }
}

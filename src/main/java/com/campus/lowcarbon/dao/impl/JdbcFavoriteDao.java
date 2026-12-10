package com.campus.lowcarbon.dao.impl;

import com.campus.lowcarbon.dao.FavoriteDao;
import com.campus.lowcarbon.util.DateUtil;

import java.util.List;

public class JdbcFavoriteDao extends BaseDao implements FavoriteDao {

    @Override
    public void add(long userId, long itemId) {
        update("INSERT OR IGNORE INTO favorite (user_id, item_id, created_at) VALUES (?, ?, ?)",
                userId, itemId, DateUtil.nowText());
    }

    @Override
    public void remove(long userId, long itemId) {
        update("DELETE FROM favorite WHERE user_id = ? AND item_id = ?", userId, itemId);
    }

    @Override
    public boolean exists(long userId, long itemId) {
        return queryLong("SELECT COUNT(*) FROM favorite WHERE user_id = ? AND item_id = ?",
                userId, itemId) > 0;
    }

    @Override
    public long countByUser(long userId) {
        return queryLong("SELECT COUNT(*) FROM favorite WHERE user_id = ?", userId);
    }

    @Override
    public List<Long> listItemIdsByUser(long userId) {
        return queryList("SELECT item_id FROM favorite WHERE user_id = ? ORDER BY created_at DESC, item_id DESC",
                resultSet -> resultSet.getLong(1), userId);
    }
}

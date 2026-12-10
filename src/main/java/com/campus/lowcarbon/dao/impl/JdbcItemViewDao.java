package com.campus.lowcarbon.dao.impl;

import com.campus.lowcarbon.dao.ItemViewDao;
import com.campus.lowcarbon.util.DateUtil;

import java.util.List;

public class JdbcItemViewDao extends BaseDao implements ItemViewDao {

    @Override
    public void record(long userId, long itemId) {
        update("INSERT INTO item_view (user_id, item_id, view_count, last_viewed_at) "
                        + "VALUES (?, ?, 1, ?) "
                        + "ON CONFLICT (user_id, item_id) DO UPDATE SET "
                        + "view_count = view_count + 1, last_viewed_at = excluded.last_viewed_at",
                userId, itemId, DateUtil.nowText());
    }

    @Override
    public List<ViewedItem> listByUser(long userId) {
        return queryList("SELECT item_id, view_count FROM item_view WHERE user_id = ? "
                        + "ORDER BY last_viewed_at DESC, item_id DESC",
                resultSet -> new ViewedItem(resultSet.getLong("item_id"),
                        resultSet.getInt("view_count")), userId);
    }
}

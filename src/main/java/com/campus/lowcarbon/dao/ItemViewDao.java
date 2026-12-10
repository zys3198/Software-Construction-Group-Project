package com.campus.lowcarbon.dao;

import java.util.List;

public interface ItemViewDao {

    void record(long userId, long itemId);

    List<ViewedItem> listByUser(long userId);

    record ViewedItem(long itemId, int viewCount) {
    }
}

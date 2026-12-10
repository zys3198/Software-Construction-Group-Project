package com.campus.lowcarbon.dao;

import java.util.List;

public interface FavoriteDao {

    void add(long userId, long itemId);

    void remove(long userId, long itemId);

    boolean exists(long userId, long itemId);

    long countByUser(long userId);

    List<Long> listItemIdsByUser(long userId);
}

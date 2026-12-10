package com.campus.lowcarbon.service;

import com.campus.lowcarbon.model.entity.Item;
import com.campus.lowcarbon.model.entity.ItemSearchCriteria;
import com.campus.lowcarbon.model.entity.Category;

import java.util.List;

public interface SearchService {

    List<Item> search(ItemSearchCriteria criteria);

    List<Category> listCategories(boolean activeOnly);

    List<Item> listFavorites(long userId);

    void favorite(long userId, long itemId);

    void unfavorite(long userId, long itemId);

    boolean isFavorite(long userId, long itemId);

    void recordView(long userId, long itemId);
}

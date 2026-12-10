package com.campus.lowcarbon.dao;

import com.campus.lowcarbon.model.entity.Item;
import com.campus.lowcarbon.model.entity.ItemSearchCriteria;
import com.campus.lowcarbon.model.entity.StatsRow;
import com.campus.lowcarbon.model.enums.ItemStatus;

import java.util.List;
import java.util.Optional;

public interface ItemDao {

    long insert(Item item);

    void update(Item item);

    Optional<Item> findById(long id);

    List<Item> search(ItemSearchCriteria criteria);

    List<Item> listByOwner(long ownerId, ItemStatus status);

    List<Item> listAll(String keyword, ItemStatus status);

    List<Item> listFavoriteItems(long userId);

    void updateStatus(long itemId, ItemStatus status, String reason);

    long countByOwner(long ownerId);

    long countByOwnerAndStatus(long ownerId, ItemStatus status);

    long countAll();

    List<StatsRow> publishStatsByCategory(Long ownerId);
}

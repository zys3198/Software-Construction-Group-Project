package com.campus.lowcarbon.service;

import com.campus.lowcarbon.model.entity.Item;
import com.campus.lowcarbon.model.enums.ItemStatus;

import java.util.List;

public interface ItemService {

    Item publish(Item item, long ownerId);

    void update(Item item, long operatorId);

    void offShelf(long itemId, long operatorId, String reason);

    void relist(long itemId, long operatorId);

    List<Item> listMyItems(long ownerId, ItemStatus status);

    Item get(long itemId);
}

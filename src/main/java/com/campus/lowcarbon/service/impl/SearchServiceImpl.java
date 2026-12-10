package com.campus.lowcarbon.service.impl;

import com.campus.lowcarbon.dao.CategoryDao;
import com.campus.lowcarbon.dao.FavoriteDao;
import com.campus.lowcarbon.dao.ItemDao;
import com.campus.lowcarbon.dao.ItemViewDao;
import com.campus.lowcarbon.dao.OperationLogDao;
import com.campus.lowcarbon.exception.AppException;
import com.campus.lowcarbon.exception.BusinessException;
import com.campus.lowcarbon.exception.ValidationException;
import com.campus.lowcarbon.model.entity.Category;
import com.campus.lowcarbon.model.entity.Item;
import com.campus.lowcarbon.model.entity.ItemSearchCriteria;
import com.campus.lowcarbon.model.enums.ItemStatus;
import com.campus.lowcarbon.pattern.DataChangeBus;
import com.campus.lowcarbon.service.SearchService;
import com.campus.lowcarbon.util.Validator;

import java.util.List;

public class SearchServiceImpl extends AbstractService implements SearchService {

    private final ItemDao itemDao;
    private final ItemViewDao itemViewDao;
    private final FavoriteDao favoriteDao;
    private final CategoryDao categoryDao;

    public SearchServiceImpl(ItemDao itemDao, ItemViewDao itemViewDao, FavoriteDao favoriteDao,
                             CategoryDao categoryDao, OperationLogDao operationLogDao) {
        super(operationLogDao);
        this.itemDao = itemDao;
        this.itemViewDao = itemViewDao;
        this.favoriteDao = favoriteDao;
        this.categoryDao = categoryDao;
    }

    @Override
    public List<Item> search(ItemSearchCriteria criteria) {
        if (criteria != null && criteria.getMinPrice() != null && criteria.getMaxPrice() != null
                && criteria.getMinPrice() > criteria.getMaxPrice()) {
            throw new BusinessException("价格下限不能大于上限");
        }
        if (criteria != null) {
            validatePriceBound(criteria.getMinPrice(), "价格下限");
            validatePriceBound(criteria.getMaxPrice(), "价格上限");
        }
        return itemDao.search(criteria == null ? new ItemSearchCriteria() : criteria);
    }

    private void validatePriceBound(Double value, String label) {
        if (value != null && (value < 0 || Double.isNaN(value) || Double.isInfinite(value))) {
            throw new ValidationException(label + "必须是非负数字");
        }
    }

    @Override
    public List<Category> listCategories(boolean activeOnly) {
        return categoryDao.findAll(activeOnly);
    }

    @Override
    public List<Item> listFavorites(long userId) {
        return itemDao.listFavoriteItems(userId);
    }

    @Override
    public void favorite(long userId, long itemId) {
        try {
            Item item = itemDao.findById(itemId)
                    .orElseThrow(() -> new BusinessException("物品不存在"));
            if (item.getStatus() != ItemStatus.ON_SALE) {
                throw new BusinessException("只能收藏当前可流转的物品");
            }
            if (favoriteDao.exists(userId, itemId)) {
                return;
            }
            favoriteDao.add(userId, itemId);
            audit(userId, "FAVORITE_ADD", "ITEM", itemId, "收藏物品：" + item.getTitle(), true);
            DataChangeBus.getInstance().publish(DataChangeBus.Topic.ITEM);
        } catch (AppException e) {
            audit(userId, "FAVORITE_ADD", "ITEM", itemId,
                    "收藏失败：" + e.getMessage(), false);
            throw e;
        }
    }

    @Override
    public void unfavorite(long userId, long itemId) {
        try {
            favoriteDao.remove(userId, itemId);
            audit(userId, "FAVORITE_REMOVE", "ITEM", itemId, "取消收藏", true);
            DataChangeBus.getInstance().publish(DataChangeBus.Topic.ITEM);
        } catch (AppException e) {
            audit(userId, "FAVORITE_REMOVE", "ITEM", itemId,
                    "取消收藏失败：" + e.getMessage(), false);
            throw e;
        }
    }

    @Override
    public boolean isFavorite(long userId, long itemId) {
        return favoriteDao.exists(userId, itemId);
    }

    @Override
    public void recordView(long userId, long itemId) {
        if (userId <= 0) {
            throw new ValidationException("用户不存在");
        }
        if (itemId <= 0 || itemDao.findById(itemId).isEmpty()) {
            return;
        }
        itemViewDao.record(userId, itemId);
        DataChangeBus.getInstance().publish(DataChangeBus.Topic.VIEW);
    }
}

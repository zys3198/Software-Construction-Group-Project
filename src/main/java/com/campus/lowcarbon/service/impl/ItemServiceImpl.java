package com.campus.lowcarbon.service.impl;

import com.campus.lowcarbon.dao.CategoryDao;
import com.campus.lowcarbon.dao.ItemDao;
import com.campus.lowcarbon.dao.OperationLogDao;
import com.campus.lowcarbon.exception.AppException;
import com.campus.lowcarbon.exception.BusinessException;
import com.campus.lowcarbon.exception.ValidationException;
import com.campus.lowcarbon.model.entity.Category;
import com.campus.lowcarbon.model.entity.Item;
import com.campus.lowcarbon.model.enums.ItemStatus;
import com.campus.lowcarbon.pattern.DataChangeBus;
import com.campus.lowcarbon.service.ItemService;
import com.campus.lowcarbon.util.Validator;

import java.util.List;

public class ItemServiceImpl extends AbstractService implements ItemService {

    private final ItemDao itemDao;
    private final CategoryDao categoryDao;

    public ItemServiceImpl(ItemDao itemDao, CategoryDao categoryDao,
                           OperationLogDao operationLogDao) {
        super(operationLogDao);
        this.itemDao = itemDao;
        this.categoryDao = categoryDao;
    }

    @Override
    public Item publish(Item item, long ownerId) {
        try {
            validateItem(item);
            Category category = categoryDao.findById(item.getCategoryId())
                    .orElseThrow(() -> new ValidationException("所选分类不存在"));
            if (category.getStatus() != com.campus.lowcarbon.model.enums.CategoryStatus.ACTIVE) {
                throw new ValidationException("所选分类已停用，请更换分类");
            }
            item.setOwnerId(ownerId);
            item.setStatus(ItemStatus.ON_SALE);
            item.setTags(Validator.normalizeTags(item.getTags()));
            long id = itemDao.insert(item);
            item.setId(id);
            audit(ownerId, "ITEM_PUBLISH", "ITEM", id, "发布物品：" + item.getTitle(), true);
            DataChangeBus.getInstance().publish(DataChangeBus.Topic.ITEM);
            return item;
        } catch (AppException e) {
            audit(ownerId, "ITEM_PUBLISH", "ITEM", item == null ? null : item.getId(),
                    "发布失败：" + e.getMessage(), false);
            throw e;
        }
    }

    @Override
    public void update(Item item, long operatorId) {
        try {
            Item existing = itemDao.findById(item.getId())
                    .orElseThrow(() -> new BusinessException("物品不存在"));
            if (existing.getOwnerId() != operatorId) {
                throw new BusinessException("只能修改自己发布的物品");
            }
            if (existing.getStatus() != ItemStatus.ON_SALE
                    && existing.getStatus() != ItemStatus.OFF_SHELF) {
                throw new BusinessException("当前状态的物品不允许修改");
            }
            validateItem(item);
            categoryDao.findById(item.getCategoryId())
                    .orElseThrow(() -> new ValidationException("所选分类不存在"));
            item.setTags(Validator.normalizeTags(item.getTags()));
            itemDao.update(item);
            audit(operatorId, "ITEM_UPDATE", "ITEM", item.getId(), "修改物品：" + item.getTitle(), true);
            DataChangeBus.getInstance().publish(DataChangeBus.Topic.ITEM);
        } catch (AppException e) {
            audit(operatorId, "ITEM_UPDATE", "ITEM", item.getId(),
                    "修改失败：" + e.getMessage(), false);
            throw e;
        }
    }

    @Override
    public void offShelf(long itemId, long operatorId, String reason) {
        try {
            Item item = itemDao.findById(itemId)
                    .orElseThrow(() -> new BusinessException("物品不存在"));
            if (item.getOwnerId() != operatorId) {
                throw new BusinessException("只能下架自己发布的物品");
            }
            if (item.getStatus() == ItemStatus.LOCKED) {
                throw new BusinessException("物品正在沟通中，请先取消对应流转");
            }
            if (item.getStatus() != ItemStatus.ON_SALE) {
                throw new BusinessException("只有可流转的物品可以下架");
            }
            String finalReason = reason == null || reason.isBlank() ? "发布者主动下架" : reason.trim();
            if (finalReason.length() > 200) {
                throw new ValidationException("下架原因不能超过 200 个字");
            }
            itemDao.updateStatus(itemId, ItemStatus.OFF_SHELF, finalReason);
            audit(operatorId, "ITEM_OFF_SHELF", "ITEM", itemId, "下架原因：" + finalReason, true);
            DataChangeBus.getInstance().publish(DataChangeBus.Topic.ITEM);
        } catch (AppException e) {
            audit(operatorId, "ITEM_OFF_SHELF", "ITEM", itemId,
                    "下架失败：" + e.getMessage(), false);
            throw e;
        }
    }

    @Override
    public void relist(long itemId, long operatorId) {
        try {
            Item item = itemDao.findById(itemId)
                    .orElseThrow(() -> new BusinessException("物品不存在"));
            if (item.getOwnerId() != operatorId) {
                throw new BusinessException("只能重新上架自己发布的物品");
            }
            if (item.getStatus() != ItemStatus.OFF_SHELF) {
                throw new BusinessException("只有已下架的物品可以重新上架");
            }
            itemDao.updateStatus(itemId, ItemStatus.ON_SALE, null);
            audit(operatorId, "ITEM_RELIST", "ITEM", itemId, "重新上架", true);
            DataChangeBus.getInstance().publish(DataChangeBus.Topic.ITEM);
        } catch (AppException e) {
            audit(operatorId, "ITEM_RELIST", "ITEM", itemId,
                    "重新上架失败：" + e.getMessage(), false);
            throw e;
        }
    }

    @Override
    public List<Item> listMyItems(long ownerId, ItemStatus status) {
        return itemDao.listByOwner(ownerId, status);
    }

    @Override
    public Item get(long itemId) {
        return itemDao.findById(itemId)
                .orElseThrow(() -> new BusinessException("物品不存在"));
    }

    private void validateItem(Item item) {
        if (item == null) {
            throw new ValidationException("物品信息不能为空");
        }
        Validator.validateTitle(item.getTitle());
        Validator.validateDescription(item.getDescription());
        Validator.validatePrice(item.getPrice());
        if (item.getTradeMode() == null) {
            throw new ValidationException("请选择流转方式");
        }
    }
}

package com.campus.lowcarbon.service.impl;

import com.campus.lowcarbon.dao.FlowRecordDao;
import com.campus.lowcarbon.dao.ItemDao;
import com.campus.lowcarbon.dao.OperationLogDao;
import com.campus.lowcarbon.db.TransactionTemplate;
import com.campus.lowcarbon.exception.AppException;
import com.campus.lowcarbon.exception.BusinessException;
import com.campus.lowcarbon.exception.ValidationException;
import com.campus.lowcarbon.model.entity.FlowRecord;
import com.campus.lowcarbon.model.entity.Item;
import com.campus.lowcarbon.model.enums.FlowStatus;
import com.campus.lowcarbon.model.enums.ItemStatus;
import com.campus.lowcarbon.model.enums.TradeMode;
import com.campus.lowcarbon.model.enums.TradeType;
import com.campus.lowcarbon.pattern.DataChangeBus;
import com.campus.lowcarbon.service.FlowService;
import com.campus.lowcarbon.util.DateUtil;
import com.campus.lowcarbon.util.Validator;

import java.util.List;

public class FlowServiceImpl extends AbstractService implements FlowService {

    private final ItemDao itemDao;
    private final FlowRecordDao flowRecordDao;
    private final TransactionTemplate transactionTemplate;

    public FlowServiceImpl(ItemDao itemDao, FlowRecordDao flowRecordDao,
                           TransactionTemplate transactionTemplate,
                           OperationLogDao operationLogDao) {
        super(operationLogDao);
        this.itemDao = itemDao;
        this.flowRecordDao = flowRecordDao;
        this.transactionTemplate = transactionTemplate;
    }

    @Override
    public FlowRecord initiate(long itemId, long buyerId, String message) {
        try {
            Validator.validateMessage(message);
            Item item = itemDao.findById(itemId)
                    .orElseThrow(() -> new BusinessException("物品不存在"));
            if (item.getOwnerId() == buyerId) {
                throw new BusinessException("不能对自己发布的物品发起意向");
            }
            if (item.getStatus() != ItemStatus.ON_SALE) {
                throw new BusinessException("该物品当前不可流转");
            }
            if (flowRecordDao.findActiveByItemAndBuyer(itemId, buyerId).isPresent()) {
                throw new BusinessException("你已经对该物品发起过意向，请等待处理");
            }
            FlowRecord record = new FlowRecord();
            record.setItemId(itemId);
            record.setBuyerId(buyerId);
            record.setSellerId(item.getOwnerId());
            record.setStatus(FlowStatus.PENDING);
            record.setMessage(message == null || message.isBlank() ? null : message.trim());
            long id = flowRecordDao.insert(record);
            record.setId(id);
            audit(buyerId, "FLOW_INITIATE", "FLOW", id, "物品：" + item.getTitle(), true);
            DataChangeBus.getInstance().publish(DataChangeBus.Topic.FLOW);
            return record;
        } catch (AppException e) {
            audit(buyerId, "FLOW_INITIATE", "ITEM", itemId, "发起意向失败：" + e.getMessage(), false);
            throw e;
        }
    }

    @Override
    public void accept(long flowId, long sellerId) {
        executeFlowAction("FLOW_ACCEPT", flowId, sellerId, () -> {
            FlowRecord flow = requireFlow(flowId);
            if (flow.getStatus() != FlowStatus.PENDING) {
                throw new BusinessException("只有待确认的意向可以接受");
            }
            if (flow.getSellerId() != sellerId) {
                throw new BusinessException("只有物品发布者可以处理意向");
            }
            Item item = itemDao.findById(flow.getItemId())
                    .orElseThrow(() -> new BusinessException("物品不存在"));
            if (item.getStatus() != ItemStatus.ON_SALE) {
                throw new BusinessException("物品当前状态不允许接受意向");
            }
            flowRecordDao.updateStatus(flowId, FlowStatus.NEGOTIATING, null, null, null);
            itemDao.updateStatus(item.getId(), ItemStatus.LOCKED, null);
            flowRecordDao.cancelOtherPending(item.getId(), flowId, "物品已被其他意向锁定");
            audit(sellerId, "FLOW_ACCEPT", "FLOW", flowId, "接受意向：" + item.getTitle(), true);
        });
        DataChangeBus.getInstance().publish(DataChangeBus.Topic.FLOW);
        DataChangeBus.getInstance().publish(DataChangeBus.Topic.ITEM);
    }

    @Override
    public void reject(long flowId, long sellerId, String reason) {
        String finalReason = requireReason(reason, "请填写拒绝原因");
        executeFlowAction("FLOW_REJECT", flowId, sellerId, () -> {
            FlowRecord flow = requireFlow(flowId);
            if (flow.getStatus() != FlowStatus.PENDING) {
                throw new BusinessException("只有待确认的意向可以拒绝");
            }
            if (flow.getSellerId() != sellerId) {
                throw new BusinessException("只有物品发布者可以处理意向");
            }
            flowRecordDao.updateStatus(flowId, FlowStatus.CANCELLED, finalReason, null, null);
            audit(sellerId, "FLOW_REJECT", "FLOW", flowId, "拒绝原因：" + finalReason, true);
        });
        DataChangeBus.getInstance().publish(DataChangeBus.Topic.FLOW);
    }

    @Override
    public void complete(long flowId, long sellerId, TradeType tradeType) {
        executeFlowAction("FLOW_COMPLETE", flowId, sellerId, () -> {
            FlowRecord flow = requireFlow(flowId);
            if (flow.getStatus() != FlowStatus.NEGOTIATING) {
                throw new BusinessException("只有沟通中的意向可以完成");
            }
            if (flow.getSellerId() != sellerId) {
                throw new BusinessException("只有物品发布者可以完成流转");
            }
            Item item = itemDao.findById(flow.getItemId())
                    .orElseThrow(() -> new BusinessException("物品不存在"));
            if (item.getStatus() != ItemStatus.LOCKED) {
                throw new BusinessException("物品当前状态不允许完成流转");
            }
            TradeType finalType = resolveTradeType(item.getTradeMode(), tradeType);
            flowRecordDao.updateStatus(flowId, FlowStatus.COMPLETED, null, finalType,
                    DateUtil.nowText());
            itemDao.updateStatus(item.getId(), ItemStatus.COMPLETED, null);
            audit(sellerId, "FLOW_COMPLETE", "FLOW", flowId,
                    "完成流转：" + item.getTitle() + "，方式：" + finalType.getLabel(), true);
        });
        DataChangeBus.getInstance().publish(DataChangeBus.Topic.FLOW);
        DataChangeBus.getInstance().publish(DataChangeBus.Topic.ITEM);
    }

    @Override
    public void cancel(long flowId, long userId, String reason) {
        String finalReason = requireReason(reason, "请填写取消原因");
        executeFlowAction("FLOW_CANCEL", flowId, userId, () -> {
            FlowRecord flow = requireFlow(flowId);
            if (!flow.getStatus().isActive()) {
                throw new BusinessException("当前状态不允许取消");
            }
            if (flow.getBuyerId() != userId && flow.getSellerId() != userId) {
                throw new BusinessException("只有流转双方可以取消");
            }
            flowRecordDao.updateStatus(flowId, FlowStatus.CANCELLED, finalReason, null, null);
            if (flow.getStatus() == FlowStatus.NEGOTIATING) {
                itemDao.findById(flow.getItemId()).ifPresent(item -> {
                    if (item.getStatus() == ItemStatus.LOCKED) {
                        itemDao.updateStatus(item.getId(), ItemStatus.ON_SALE, null);
                    }
                });
            }
            audit(userId, "FLOW_CANCEL", "FLOW", flowId, "取消原因：" + finalReason, true);
        });
        DataChangeBus.getInstance().publish(DataChangeBus.Topic.FLOW);
        DataChangeBus.getInstance().publish(DataChangeBus.Topic.ITEM);
    }

    @Override
    public List<FlowRecord> listInitiated(long userId) {
        return flowRecordDao.listByBuyer(userId);
    }

    @Override
    public List<FlowRecord> listReceived(long userId) {
        return flowRecordDao.listBySeller(userId);
    }

    @Override
    public FlowRecord get(long flowId) {
        return requireFlow(flowId);
    }

    private void executeFlowAction(String action, long flowId, long userId, Runnable work) {
        try {
            transactionTemplate.execute(work);
        } catch (AppException e) {
            audit(userId, action, "FLOW", flowId, "失败：" + e.getMessage(), false);
            throw e;
        }
    }

    private FlowRecord requireFlow(long flowId) {
        return flowRecordDao.findById(flowId)
                .orElseThrow(() -> new BusinessException("流转记录不存在"));
    }

    private String requireReason(String reason, String message) {
        if (reason == null || reason.isBlank()) {
            throw new ValidationException(message);
        }
        String value = reason.trim();
        if (value.length() > 200) {
            throw new ValidationException("原因不能超过 200 个字");
        }
        return value;
    }

    private TradeType resolveTradeType(TradeMode mode, TradeType requested) {
        if (mode == TradeMode.SELL) {
            if (requested == TradeType.EXCHANGE) {
                throw new BusinessException("该物品只支持售卖");
            }
            return TradeType.SELL;
        }
        if (mode == TradeMode.EXCHANGE) {
            if (requested == TradeType.SELL) {
                throw new BusinessException("该物品只支持交换");
            }
            return TradeType.EXCHANGE;
        }
        if (requested == null) {
            throw new BusinessException("该物品同时支持售卖和交换，请选择交易方式");
        }
        return requested;
    }
}

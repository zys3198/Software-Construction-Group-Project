package com.campus.lowcarbon.service.impl;

import com.campus.lowcarbon.dao.OperationLogDao;
import com.campus.lowcarbon.model.entity.OperationLog;
import com.campus.lowcarbon.pattern.DataChangeBus;
import com.campus.lowcarbon.util.DateUtil;
import com.campus.lowcarbon.util.LogUtil;

/**
 * 业务层公共日志能力：文件日志 + 操作日志表。明细中不写入密码等敏感信息。
 */
public abstract class AbstractService {

    protected final OperationLogDao operationLogDao;

    protected AbstractService(OperationLogDao operationLogDao) {
        this.operationLogDao = operationLogDao;
    }

    protected void audit(Long userId, String action, String targetType, Long targetId,
                         String detail, boolean success) {
        OperationLog log = new OperationLog();
        log.setUserId(userId);
        log.setAction(action);
        log.setTargetType(targetType);
        log.setTargetId(targetId);
        log.setDetail(detail);
        log.setResult(success ? "SUCCESS" : "FAIL");
        log.setCreatedAt(DateUtil.parse(DateUtil.nowText()));
        try {
            operationLogDao.insert(log);
            DataChangeBus.getInstance().publish(DataChangeBus.Topic.LOG);
        } catch (RuntimeException e) {
            LogUtil.error("写入操作日志表失败", e);
        }
        String message = action + " user=" + userId + " target=" + targetType + "#" + targetId
                + (detail == null ? "" : " detail=" + detail);
        if (success) {
            LogUtil.info(message);
        } else {
            LogUtil.warn(message);
        }
    }
}

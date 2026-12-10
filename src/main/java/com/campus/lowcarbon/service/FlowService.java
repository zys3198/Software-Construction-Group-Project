package com.campus.lowcarbon.service;

import com.campus.lowcarbon.model.entity.FlowRecord;
import com.campus.lowcarbon.model.enums.TradeType;

import java.util.List;

public interface FlowService {

    FlowRecord initiate(long itemId, long buyerId, String message);

    void accept(long flowId, long sellerId);

    void reject(long flowId, long sellerId, String reason);

    void complete(long flowId, long sellerId, TradeType tradeType);

    void cancel(long flowId, long userId, String reason);

    List<FlowRecord> listInitiated(long userId);

    List<FlowRecord> listReceived(long userId);

    FlowRecord get(long flowId);
}

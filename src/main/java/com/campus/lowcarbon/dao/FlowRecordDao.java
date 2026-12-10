package com.campus.lowcarbon.dao;

import com.campus.lowcarbon.model.entity.FlowRecord;
import com.campus.lowcarbon.model.entity.StatsRow;
import com.campus.lowcarbon.model.enums.FlowStatus;
import com.campus.lowcarbon.model.enums.TradeType;

import java.util.List;
import java.util.Optional;

public interface FlowRecordDao {

    long insert(FlowRecord record);

    Optional<FlowRecord> findById(long id);

    List<FlowRecord> listByBuyer(long buyerId);

    List<FlowRecord> listBySeller(long sellerId);

    Optional<FlowRecord> findActiveByItemAndBuyer(long itemId, long buyerId);

    boolean hasActiveFlow(long itemId);

    List<FlowRecord> listActiveByItem(long itemId);

    void updateStatus(long flowId, FlowStatus status, String cancelReason,
                      TradeType tradeType, String completedAt);

    void cancelOtherPending(long itemId, long acceptedFlowId, String reason);

    long countCompletedBySeller(long sellerId);

    long countCompletedPlatform();

    long countByStatus(FlowStatus status);

    List<StatsRow> completedStatsByCategory(Long sellerId);
}

package com.campus.lowcarbon.dao.impl;

import com.campus.lowcarbon.dao.FlowRecordDao;
import com.campus.lowcarbon.model.entity.FlowRecord;
import com.campus.lowcarbon.model.entity.StatsRow;
import com.campus.lowcarbon.model.enums.FlowStatus;
import com.campus.lowcarbon.model.enums.TradeType;
import com.campus.lowcarbon.util.DateUtil;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcFlowRecordDao extends BaseDao implements FlowRecordDao {

    private static final String BASE_SELECT = "SELECT f.id, f.item_id, i.title AS item_title, "
            + "f.buyer_id, b.username AS buyer_name, f.seller_id, s.username AS seller_name, "
            + "f.status, f.message, f.cancel_reason, f.trade_type, f.created_at, f.updated_at, "
            + "f.completed_at FROM flow_record f JOIN item i ON i.id = f.item_id "
            + "JOIN user b ON b.id = f.buyer_id JOIN user s ON s.id = f.seller_id";

    private FlowRecord map(ResultSet resultSet) throws SQLException {
        FlowRecord record = new FlowRecord();
        record.setId(resultSet.getLong("id"));
        record.setItemId(resultSet.getLong("item_id"));
        record.setItemTitle(resultSet.getString("item_title"));
        record.setBuyerId(resultSet.getLong("buyer_id"));
        record.setBuyerName(resultSet.getString("buyer_name"));
        record.setSellerId(resultSet.getLong("seller_id"));
        record.setSellerName(resultSet.getString("seller_name"));
        record.setStatus(FlowStatus.fromDb(resultSet.getString("status")));
        record.setMessage(resultSet.getString("message"));
        record.setCancelReason(resultSet.getString("cancel_reason"));
        record.setTradeType(TradeType.fromDb(resultSet.getString("trade_type")));
        record.setCreatedAt(DateUtil.parse(resultSet.getString("created_at")));
        record.setUpdatedAt(DateUtil.parse(resultSet.getString("updated_at")));
        record.setCompletedAt(DateUtil.parse(resultSet.getString("completed_at")));
        return record;
    }

    @Override
    public long insert(FlowRecord record) {
        return insert("INSERT INTO flow_record (item_id, buyer_id, seller_id, status, message, "
                        + "created_at) VALUES (?, ?, ?, ?, ?, ?)",
                record.getItemId(), record.getBuyerId(), record.getSellerId(), record.getStatus(),
                record.getMessage(), DateUtil.nowText());
    }

    @Override
    public Optional<FlowRecord> findById(long id) {
        return Optional.ofNullable(queryOne(BASE_SELECT + " WHERE f.id = ?", this::map, id));
    }

    @Override
    public List<FlowRecord> listByBuyer(long buyerId) {
        return queryList(BASE_SELECT + " WHERE f.buyer_id = ? ORDER BY f.created_at DESC, f.id DESC",
                this::map, buyerId);
    }

    @Override
    public List<FlowRecord> listBySeller(long sellerId) {
        return queryList(BASE_SELECT + " WHERE f.seller_id = ? ORDER BY f.created_at DESC, f.id DESC",
                this::map, sellerId);
    }

    @Override
    public Optional<FlowRecord> findActiveByItemAndBuyer(long itemId, long buyerId) {
        return Optional.ofNullable(queryOne(
                BASE_SELECT + " WHERE f.item_id = ? AND f.buyer_id = ? "
                        + "AND f.status IN ('PENDING', 'NEGOTIATING') ORDER BY f.id DESC LIMIT 1",
                this::map, itemId, buyerId));
    }

    @Override
    public boolean hasActiveFlow(long itemId) {
        return queryLong("SELECT COUNT(*) FROM flow_record WHERE item_id = ? "
                + "AND status IN ('PENDING', 'NEGOTIATING')", itemId) > 0;
    }

    @Override
    public List<FlowRecord> listActiveByItem(long itemId) {
        return queryList(BASE_SELECT + " WHERE f.item_id = ? "
                        + "AND f.status IN ('PENDING', 'NEGOTIATING') ORDER BY f.id",
                this::map, itemId);
    }

    @Override
    public void updateStatus(long flowId, FlowStatus status, String cancelReason,
                             TradeType tradeType, String completedAt) {
        update("UPDATE flow_record SET status = ?, cancel_reason = ?, trade_type = ?, "
                        + "completed_at = ?, updated_at = ? WHERE id = ?",
                status, cancelReason, tradeType, completedAt, DateUtil.nowText(), flowId);
    }

    @Override
    public void cancelOtherPending(long itemId, long acceptedFlowId, String reason) {
        update("UPDATE flow_record SET status = 'CANCELLED', cancel_reason = ?, updated_at = ? "
                        + "WHERE item_id = ? AND status = 'PENDING' AND id <> ?",
                reason, DateUtil.nowText(), itemId, acceptedFlowId);
    }

    @Override
    public long countCompletedBySeller(long sellerId) {
        return queryLong("SELECT COUNT(*) FROM flow_record "
                + "WHERE seller_id = ? AND status = 'COMPLETED'", sellerId);
    }

    @Override
    public long countCompletedPlatform() {
        return queryLong("SELECT COUNT(*) FROM flow_record WHERE status = 'COMPLETED'");
    }

    @Override
    public long countByStatus(FlowStatus status) {
        return queryLong("SELECT COUNT(*) FROM flow_record WHERE status = ?", status);
    }

    @Override
    public List<StatsRow> completedStatsByCategory(Long sellerId) {
        StringBuilder sql = new StringBuilder(
                "SELECT c.name AS category_name, COUNT(f.id) AS completed_count, "
                        + "COALESCE(SUM(CASE WHEN f.trade_type = 'SELL' THEN 1 ELSE 0 END), 0) AS sell_count, "
                        + "COALESCE(SUM(CASE WHEN f.trade_type = 'EXCHANGE' THEN 1 ELSE 0 END), 0) AS exchange_count "
                        + "FROM category c LEFT JOIN item i ON i.category_id = c.id "
                        + "LEFT JOIN flow_record f ON f.item_id = i.id AND f.status = 'COMPLETED'");
        List<Object> params = new ArrayList<>();
        if (sellerId != null) {
            sql.append(" AND f.seller_id = ?");
            params.add(sellerId);
        }
        sql.append(" GROUP BY c.id, c.name ORDER BY c.id");
        return queryList(sql.toString(), resultSet -> new StatsRow(
                null,
                resultSet.getString("category_name"),
                0,
                resultSet.getLong("completed_count"),
                0,
                resultSet.getLong("sell_count"),
                resultSet.getLong("exchange_count"),
                0, null), params.toArray());
    }
}

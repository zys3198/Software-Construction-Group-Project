package com.campus.lowcarbon.ui.table;

import com.campus.lowcarbon.model.entity.FlowRecord;
import com.campus.lowcarbon.util.DateUtil;

public class FlowTableModel extends ListTableModel<FlowRecord> {

    private static final String[] COLUMNS = {
            "编号", "物品", "对方", "状态", "留言/原因", "交易方式", "发起时间", "完成时间"
    };

    private final boolean received;

    public FlowTableModel(boolean received) {
        this.received = received;
    }

    @Override
    public int getColumnCount() {
        return COLUMNS.length;
    }

    @Override
    public String getColumnName(int column) {
        return COLUMNS[column];
    }

    @Override
    public Class<?> getColumnClass(int columnIndex) {
        return columnIndex == 0 ? Long.class : String.class;
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        FlowRecord record = rows.get(rowIndex);
        return switch (columnIndex) {
            case 0 -> record.getId();
            case 1 -> record.getItemTitle();
            case 2 -> received ? record.getBuyerName() : record.getSellerName();
            case 3 -> record.getStatus() == null ? "" : record.getStatus().getLabel();
            case 4 -> detail(record);
            case 5 -> record.getTradeType() == null ? "—" : record.getTradeType().getLabel();
            case 6 -> DateUtil.format(record.getCreatedAt());
            case 7 -> record.getCompletedAt() == null ? "" : DateUtil.format(record.getCompletedAt());
            default -> "";
        };
    }

    private String detail(FlowRecord record) {
        if (record.getCancelReason() != null && !record.getCancelReason().isBlank()) {
            return "取消：" + record.getCancelReason();
        }
        return record.getMessage() == null ? "" : record.getMessage();
    }
}

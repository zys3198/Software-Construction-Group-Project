package com.campus.lowcarbon.ui.table;

import com.campus.lowcarbon.model.entity.OperationLog;
import com.campus.lowcarbon.util.DateUtil;

public class LogTableModel extends ListTableModel<OperationLog> {

    private static final String[] COLUMNS = {
            "时间", "操作者", "动作", "对象", "详情", "结果"
    };

    @Override
    public int getColumnCount() {
        return COLUMNS.length;
    }

    @Override
    public String getColumnName(int column) {
        return COLUMNS[column];
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        OperationLog log = rows.get(rowIndex);
        return switch (columnIndex) {
            case 0 -> DateUtil.format(log.getCreatedAt());
            case 1 -> log.getUsername() == null ? "—" : log.getUsername();
            case 2 -> log.getAction();
            case 3 -> target(log);
            case 4 -> log.getDetail() == null ? "" : log.getDetail();
            case 5 -> "SUCCESS".equals(log.getResult()) ? "成功" : "失败";
            default -> "";
        };
    }

    private String target(OperationLog log) {
        if (log.getTargetType() == null) {
            return "";
        }
        return log.getTargetId() == null
                ? log.getTargetType()
                : log.getTargetType() + "#" + log.getTargetId();
    }
}

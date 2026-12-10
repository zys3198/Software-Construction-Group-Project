package com.campus.lowcarbon.ui.table;

import com.campus.lowcarbon.model.entity.StatsRow;

public class StatsTableModel extends ListTableModel<StatsRow> {

    private static final String[] COLUMNS = {
            "统计范围", "分类", "发布数", "成交数", "收藏数", "售卖数", "交换数",
            "减排量(kg CO2e)", "生成时间"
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
    public Class<?> getColumnClass(int columnIndex) {
        return switch (columnIndex) {
            case 2, 3, 4, 5, 6 -> Long.class;
            case 7 -> Double.class;
            default -> String.class;
        };
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        StatsRow row = rows.get(rowIndex);
        return switch (columnIndex) {
            case 0 -> row.scope();
            case 1 -> row.category();
            case 2 -> row.publishCount();
            case 3 -> row.completedCount();
            case 4 -> row.favoriteCount();
            case 5 -> row.sellCount();
            case 6 -> row.exchangeCount();
            case 7 -> row.co2();
            case 8 -> row.generatedAt();
            default -> "";
        };
    }
}

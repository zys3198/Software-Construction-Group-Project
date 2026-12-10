package com.campus.lowcarbon.ui.table;

import com.campus.lowcarbon.model.entity.Item;
import com.campus.lowcarbon.util.DateUtil;

public class ItemTableModel extends ListTableModel<Item> {

    private static final String[] COLUMNS = {
            "编号", "名称", "分类", "价格", "流转方式", "状态", "发布者", "信用", "标签", "发布时间"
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
            case 0 -> Long.class;
            case 3 -> Double.class;
            case 7 -> Integer.class;
            default -> String.class;
        };
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        Item item = rows.get(rowIndex);
        return switch (columnIndex) {
            case 0 -> item.getId();
            case 1 -> item.getTitle();
            case 2 -> item.getCategoryName();
            case 3 -> item.getPrice();
            case 4 -> item.getTradeMode() == null ? "" : item.getTradeMode().getLabel();
            case 5 -> item.getStatus() == null ? "" : item.getStatus().getLabel();
            case 6 -> item.getOwnerName();
            case 7 -> item.getOwnerCredit();
            case 8 -> item.getTags() == null ? "" : item.getTags();
            case 9 -> DateUtil.format(item.getCreatedAt());
            default -> "";
        };
    }
}

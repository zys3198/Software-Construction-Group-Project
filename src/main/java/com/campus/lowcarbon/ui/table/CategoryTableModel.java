package com.campus.lowcarbon.ui.table;

import com.campus.lowcarbon.model.entity.Category;
import com.campus.lowcarbon.util.DateUtil;

public class CategoryTableModel extends ListTableModel<Category> {

    private static final String[] COLUMNS = {
            "编号", "名称", "描述", "低碳系数", "状态", "创建时间"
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
            default -> String.class;
        };
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        Category category = rows.get(rowIndex);
        return switch (columnIndex) {
            case 0 -> category.getId();
            case 1 -> category.getName();
            case 2 -> category.getDescription() == null ? "" : category.getDescription();
            case 3 -> category.getCo2Factor();
            case 4 -> category.getStatus() == null ? "" : category.getStatus().getLabel();
            case 5 -> DateUtil.format(category.getCreatedAt());
            default -> "";
        };
    }
}

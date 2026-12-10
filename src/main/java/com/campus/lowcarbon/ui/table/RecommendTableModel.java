package com.campus.lowcarbon.ui.table;

import com.campus.lowcarbon.model.entity.Item;
import com.campus.lowcarbon.model.entity.Recommendation;
import com.campus.lowcarbon.util.DateUtil;

public class RecommendTableModel extends ListTableModel<Recommendation> {

    private static final String[] COLUMNS = {
            "编号", "名称", "分类", "价格", "流转方式", "发布者", "信用", "标签", "推荐理由", "发布时间"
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
            case 6 -> Integer.class;
            default -> String.class;
        };
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        Recommendation recommendation = rows.get(rowIndex);
        Item item = recommendation.item();
        return switch (columnIndex) {
            case 0 -> item.getId();
            case 1 -> item.getTitle();
            case 2 -> item.getCategoryName();
            case 3 -> item.getPrice();
            case 4 -> item.getTradeMode() == null ? "" : item.getTradeMode().getLabel();
            case 5 -> item.getOwnerName();
            case 6 -> item.getOwnerCredit();
            case 7 -> item.getTags() == null ? "" : item.getTags();
            case 8 -> recommendation.reason();
            case 9 -> DateUtil.format(item.getCreatedAt());
            default -> "";
        };
    }
}

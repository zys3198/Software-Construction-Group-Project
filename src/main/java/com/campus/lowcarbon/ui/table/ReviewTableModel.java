package com.campus.lowcarbon.ui.table;

import com.campus.lowcarbon.model.entity.Review;
import com.campus.lowcarbon.util.DateUtil;

public class ReviewTableModel extends ListTableModel<Review> {

    private static final String[] COLUMNS = {"时间", "评价人", "评分", "评价内容"};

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
        return columnIndex == 2 ? Integer.class : String.class;
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        Review review = rows.get(rowIndex);
        return switch (columnIndex) {
            case 0 -> DateUtil.format(review.getCreatedAt());
            case 1 -> review.getReviewerName();
            case 2 -> review.getRating();
            case 3 -> review.getComment() == null ? "" : review.getComment();
            default -> "";
        };
    }
}

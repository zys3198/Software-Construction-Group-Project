package com.campus.lowcarbon.ui.table;

import com.campus.lowcarbon.model.entity.User;
import com.campus.lowcarbon.util.DateUtil;

public class UserTableModel extends ListTableModel<User> {

    private static final String[] COLUMNS = {
            "编号", "用户名", "角色", "信用分", "状态", "注册时间"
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
            case 3 -> Integer.class;
            default -> String.class;
        };
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        User user = rows.get(rowIndex);
        return switch (columnIndex) {
            case 0 -> user.getId();
            case 1 -> user.getUsername();
            case 2 -> user.getRole() == null ? "" : user.getRole().getLabel();
            case 3 -> user.getCreditScore();
            case 4 -> user.getStatus() == null ? "" : user.getStatus().getLabel();
            case 5 -> DateUtil.format(user.getCreatedAt());
            default -> "";
        };
    }
}

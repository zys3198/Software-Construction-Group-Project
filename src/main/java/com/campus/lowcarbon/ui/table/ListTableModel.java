package com.campus.lowcarbon.ui.table;

import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.List;

public abstract class ListTableModel<T> extends AbstractTableModel {

    protected final List<T> rows = new ArrayList<>();

    public void setRows(List<T> newRows) {
        rows.clear();
        if (newRows != null) {
            rows.addAll(newRows);
        }
        fireTableDataChanged();
    }

    public T getRow(int modelRow) {
        return rows.get(modelRow);
    }

    public List<T> getRows() {
        return List.copyOf(rows);
    }

    @Override
    public int getRowCount() {
        return rows.size();
    }

    @Override
    public boolean isCellEditable(int rowIndex, int columnIndex) {
        return false;
    }
}

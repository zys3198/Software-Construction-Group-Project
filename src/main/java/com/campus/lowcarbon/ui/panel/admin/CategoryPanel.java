package com.campus.lowcarbon.ui.panel.admin;

import com.campus.lowcarbon.app.AppContext;
import com.campus.lowcarbon.exception.AppException;
import com.campus.lowcarbon.model.entity.Category;
import com.campus.lowcarbon.pattern.DataChangeBus;
import com.campus.lowcarbon.ui.DataChangeBinder;
import com.campus.lowcarbon.ui.UiSupport;
import com.campus.lowcarbon.ui.UiTask;
import com.campus.lowcarbon.ui.dialog.CategoryEditDialog;
import com.campus.lowcarbon.ui.table.CategoryTableModel;

import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.FlowLayout;

public class CategoryPanel extends JPanel {

    private final AppContext context;
    private final CategoryTableModel model = new CategoryTableModel();
    private final JTable table = new JTable(model);
    private int reloadVersion;

    public CategoryPanel(AppContext context) {
        this.context = context;
        buildUi();
        reload();
        DataChangeBinder.bind(this, topic -> {
            if (topic == DataChangeBus.Topic.CATEGORY) {
                SwingUtilities.invokeLater(this::reload);
            }
        });
    }

    private void buildUi() {
        setLayout(new BorderLayout(0, 8));
        table.setAutoCreateRowSorter(true);
        UiSupport.widths(table, 60, 140, 360, 110, 100);
        add(UiSupport.scroll(table), BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
        JButton refreshButton = UiSupport.secondaryButton("刷新");
        JButton addButton = UiSupport.primaryButton("新增类别");
        JButton editButton = UiSupport.secondaryButton("编辑类别");
        JButton deleteButton = UiSupport.dangerButton("删除类别");
        refreshButton.addActionListener(event -> reload());
        addButton.addActionListener(event -> openEditor(null));
        editButton.addActionListener(event -> editSelected());
        deleteButton.addActionListener(event -> deleteSelected());
        actions.add(refreshButton);
        actions.add(addButton);
        actions.add(editButton);
        actions.add(deleteButton);
        add(actions, BorderLayout.SOUTH);
    }

    public void refresh() {
        reload();
    }

    private void reload() {
        int version = ++reloadVersion;
        UiTask.run(this, "正在加载类别…",
                () -> context.getAdminService().listAllCategories(context.currentUserId()),
                rows -> {
                    if (version == reloadVersion) {
                        model.setRows(rows);
                    }
                });
    }

    private void openEditor(Category category) {
        new CategoryEditDialog(SwingUtilities.getWindowAncestor(this), context, category)
                .setVisible(true);
    }

    private void editSelected() {
        Category category = UiSupport.selected(table, model);
        if (category == null) {
            UiSupport.info(this, "请先在表格中选择一个类别。");
            return;
        }
        openEditor(category);
    }

    private void deleteSelected() {
        Category category = UiSupport.selected(table, model);
        if (category == null) {
            UiSupport.info(this, "请先在表格中选择一个类别。");
            return;
        }
        if (!UiSupport.confirm(this, "确定删除类别「" + category.getName()
                + "」吗？已被物品引用的类别不能删除。", "删除类别")) {
            return;
        }
        UiTask.runVoid(this, "正在删除类别…",
                () -> context.getAdminService().deleteCategory(
                        category.getId(), context.currentUserId()),
                () -> {
                    UiSupport.info(this, "类别已删除。");
                    reload();
                });
    }
}

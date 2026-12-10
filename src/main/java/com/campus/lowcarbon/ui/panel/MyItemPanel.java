package com.campus.lowcarbon.ui.panel;

import com.campus.lowcarbon.app.AppContext;
import com.campus.lowcarbon.exception.AppException;
import com.campus.lowcarbon.model.entity.Item;
import com.campus.lowcarbon.model.enums.ItemStatus;
import com.campus.lowcarbon.pattern.DataChangeBus;
import com.campus.lowcarbon.ui.DataChangeBinder;
import com.campus.lowcarbon.ui.UiSupport;
import com.campus.lowcarbon.ui.UiTask;
import com.campus.lowcarbon.ui.dialog.ItemDetailDialog;
import com.campus.lowcarbon.ui.dialog.ItemEditDialog;
import com.campus.lowcarbon.ui.table.ItemTableModel;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.FlowLayout;

public class MyItemPanel extends JPanel {

    private final AppContext context;
    private final ItemTableModel model = new ItemTableModel();
    private final JTable table = new JTable(model);
    private final JComboBox<Object> statusCombo = new JComboBox<>();
    private int reloadVersion;

    public MyItemPanel(AppContext context) {
        this.context = context;
        buildUi();
        reload();
        DataChangeBinder.bind(this, topic -> {
            if (topic == DataChangeBus.Topic.ITEM || topic == DataChangeBus.Topic.USER) {
                SwingUtilities.invokeLater(this::reload);
            }
        });
    }

    private void buildUi() {
        setLayout(new BorderLayout(0, 8));
        statusCombo.addItem("全部状态");
        for (ItemStatus status : ItemStatus.values()) {
            statusCombo.addItem(status);
        }
        statusCombo.addActionListener(event -> reload());
        JPanel filter = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 8));
        filter.add(new JLabel("状态："));
        filter.add(statusCombo);
        add(filter, BorderLayout.NORTH);

        table.setAutoCreateRowSorter(true);
        UiSupport.widths(table, 50, 210, 95, 75, 95, 110, 125, 55, 130, 150);
        UiSupport.onDoubleClick(table, this::showDetail);
        add(UiSupport.scroll(table), BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
        JButton publishButton = UiSupport.primaryButton("发布物品");
        JButton editButton = UiSupport.secondaryButton("修改");
        JButton offShelfButton = UiSupport.secondaryButton("下架");
        JButton relistButton = UiSupport.secondaryButton("重新上架");
        JButton detailButton = UiSupport.secondaryButton("查看详情");
        JButton refreshButton = UiSupport.secondaryButton("刷新");
        publishButton.addActionListener(event -> openEditor(null));
        editButton.addActionListener(event -> editSelected());
        offShelfButton.addActionListener(event -> offShelfSelected());
        relistButton.addActionListener(event -> relistSelected());
        detailButton.addActionListener(event -> showDetail());
        refreshButton.addActionListener(event -> reload());
        actions.add(refreshButton);
        actions.add(publishButton);
        actions.add(editButton);
        actions.add(offShelfButton);
        actions.add(relistButton);
        actions.add(detailButton);
        add(actions, BorderLayout.SOUTH);
    }

    public void refresh() {
        reload();
    }

    public void publishNew() {
        openEditor(null);
    }

    private void reload() {
        Object selected = statusCombo.getSelectedItem();
        ItemStatus status = selected instanceof ItemStatus itemStatus ? itemStatus : null;
        int version = ++reloadVersion;
        UiTask.run(this, "正在加载我的物品…",
                () -> context.getItemService().listMyItems(context.currentUserId(), status),
                rows -> {
                    if (version == reloadVersion) {
                        model.setRows(rows);
                    }
                });
    }

    private Item selectedItem() {
        Item item = UiSupport.selected(table, model);
        if (item == null) {
            UiSupport.info(this, "请先在表格中选择一个物品。");
        }
        return item;
    }

    private void openEditor(Item item) {
        new ItemEditDialog(SwingUtilities.getWindowAncestor(this), context, item).setVisible(true);
    }

    private void editSelected() {
        Item item = selectedItem();
        if (item == null) {
            return;
        }
        if (item.getStatus() != ItemStatus.ON_SALE && item.getStatus() != ItemStatus.OFF_SHELF) {
            UiSupport.info(this, "当前状态的物品不允许修改。");
            return;
        }
        openEditor(item);
    }

    private void offShelfSelected() {
        Item item = selectedItem();
        if (item == null) {
            return;
        }
        String reason = UiSupport.input(this, "请填写下架原因（可留空）：", "物品下架");
        if (reason == null) {
            return;
        }
        if (!UiSupport.confirm(this, "确定下架「" + item.getTitle() + "」吗？", "确认下架")) {
            return;
        }
        UiTask.runVoid(this, "正在下架…",
                () -> context.getItemService().offShelf(item.getId(), context.currentUserId(), reason),
                () -> UiSupport.info(this, "物品已下架。"));
    }

    private void relistSelected() {
        Item item = selectedItem();
        if (item == null) {
            return;
        }
        if (!UiSupport.confirm(this, "确定重新上架「" + item.getTitle() + "」吗？", "确认上架")) {
            return;
        }
        UiTask.runVoid(this, "正在重新上架…",
                () -> context.getItemService().relist(item.getId(), context.currentUserId()),
                () -> UiSupport.info(this, "物品已重新上架。"));
    }

    private void showDetail() {
        Item item = selectedItem();
        if (item != null) {
            new ItemDetailDialog(SwingUtilities.getWindowAncestor(this), context, item)
                    .setVisible(true);
        }
    }
}

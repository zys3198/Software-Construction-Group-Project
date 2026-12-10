package com.campus.lowcarbon.ui.panel.admin;

import com.campus.lowcarbon.app.AppContext;
import com.campus.lowcarbon.exception.AppException;
import com.campus.lowcarbon.model.entity.Item;
import com.campus.lowcarbon.model.enums.ItemStatus;
import com.campus.lowcarbon.pattern.DataChangeBus;
import com.campus.lowcarbon.ui.DataChangeBinder;
import com.campus.lowcarbon.ui.UiSupport;
import com.campus.lowcarbon.ui.UiTask;
import com.campus.lowcarbon.ui.dialog.ItemDetailDialog;
import com.campus.lowcarbon.ui.table.ItemTableModel;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.FlowLayout;

public class AdminItemPanel extends JPanel {

    private final AppContext context;
    private final ItemTableModel model = new ItemTableModel();
    private final JTable table = new JTable(model);
    private final JTextField keywordField = new JTextField(14);
    private final JComboBox<Object> statusCombo = new JComboBox<>();
    private int reloadVersion;

    public AdminItemPanel(AppContext context) {
        this.context = context;
        buildUi();
        reload();
        DataChangeBinder.bind(this, topic -> {
            if (topic == DataChangeBus.Topic.ITEM) {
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
        JPanel filter = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 8));
        filter.add(new JLabel("关键词："));
        filter.add(keywordField);
        filter.add(new JLabel("状态："));
        filter.add(statusCombo);
        JButton searchButton = UiSupport.primaryButton("查询");
        searchButton.addActionListener(event -> reload());
        filter.add(searchButton);
        add(filter, BorderLayout.NORTH);

        table.setAutoCreateRowSorter(true);
        UiSupport.widths(table, 50, 210, 95, 75, 95, 110, 125, 55, 130, 150);
        UiSupport.onDoubleClick(table, this::showDetail);
        add(UiSupport.scroll(table), BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
        JButton refreshButton = UiSupport.secondaryButton("刷新");
        JButton detailButton = UiSupport.secondaryButton("查看详情");
        JButton violateButton = UiSupport.dangerButton("违规下架");
        refreshButton.addActionListener(event -> reload());
        detailButton.addActionListener(event -> showDetail());
        violateButton.addActionListener(event -> violateSelected());
        actions.add(refreshButton);
        actions.add(detailButton);
        actions.add(violateButton);
        add(actions, BorderLayout.SOUTH);
    }

    public void refresh() {
        reload();
    }

    private void reload() {
        Object selected = statusCombo.getSelectedItem();
        ItemStatus status = selected instanceof ItemStatus itemStatus ? itemStatus : null;
        String keyword = keywordField.getText();
        int version = ++reloadVersion;
        UiTask.run(this, "正在查询物品…",
                () -> context.getAdminService().listAllItems(
                        keyword, status, context.currentUserId()),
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

    private void showDetail() {
        Item item = selectedItem();
        if (item != null) {
            new ItemDetailDialog(SwingUtilities.getWindowAncestor(this), context, item)
                    .setVisible(true);
        }
    }

    private void violateSelected() {
        Item item = selectedItem();
        if (item == null) {
            return;
        }
        String reason = JOptionPane.showInputDialog(this,
                "请填写违规下架原因（将同时取消该物品进行中的流转）：",
                "违规下架", JOptionPane.WARNING_MESSAGE);
        if (reason == null) {
            return;
        }
        if (reason.isBlank()) {
            UiSupport.error(this, "请填写违规下架原因。");
            return;
        }
        if (!UiSupport.confirm(this, "确定将「" + item.getTitle()
                + "」违规下架吗？该物品进行中的流转将被取消。", "确认违规下架")) {
            return;
        }
        UiTask.runVoid(this, "正在违规下架…",
                () -> context.getAdminService().violateOffShelf(
                        item.getId(), reason, context.currentUserId()),
                () -> {
                    UiSupport.info(this, "物品已违规下架，相关流转已取消。");
                    reload();
                });
    }
}

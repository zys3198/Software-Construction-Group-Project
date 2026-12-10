package com.campus.lowcarbon.ui.panel;

import com.campus.lowcarbon.app.AppContext;
import com.campus.lowcarbon.exception.AppException;
import com.campus.lowcarbon.model.entity.Item;
import com.campus.lowcarbon.pattern.DataChangeBus;
import com.campus.lowcarbon.ui.DataChangeBinder;
import com.campus.lowcarbon.ui.UiSupport;
import com.campus.lowcarbon.ui.UiTask;
import com.campus.lowcarbon.ui.dialog.FlowInitiateDialog;
import com.campus.lowcarbon.ui.dialog.ItemDetailDialog;
import com.campus.lowcarbon.ui.table.ItemTableModel;

import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.FlowLayout;

public class FavoritePanel extends JPanel {

    private final AppContext context;
    private final ItemTableModel model = new ItemTableModel();
    private final JTable table = new JTable(model);
    private int reloadVersion;

    public FavoritePanel(AppContext context) {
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
        table.setAutoCreateRowSorter(true);
        UiSupport.widths(table, 50, 210, 95, 75, 95, 110, 125, 55, 130, 150);
        UiSupport.onDoubleClick(table, this::showDetail);
        add(UiSupport.scroll(table,
                "还没有收藏", "在物品市场点击收藏，物品会出现在这里"), BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
        JButton detailButton = UiSupport.secondaryButton("查看详情");
        JButton unfavoriteButton = UiSupport.secondaryButton("取消收藏");
        JButton flowButton = UiSupport.primaryButton("发起意向");
        JButton refreshButton = UiSupport.secondaryButton("刷新");
        detailButton.addActionListener(event -> showDetail());
        unfavoriteButton.addActionListener(event -> unfavoriteSelected());
        flowButton.addActionListener(event -> initiateFlow());
        refreshButton.addActionListener(event -> reload());
        actions.add(refreshButton);
        actions.add(detailButton);
        actions.add(unfavoriteButton);
        actions.add(flowButton);
        add(actions, BorderLayout.SOUTH);
    }

    public void refresh() {
        reload();
    }

    private void reload() {
        int version = ++reloadVersion;
        UiTask.run(this, "正在加载收藏…",
                () -> context.getSearchService().listFavorites(context.currentUserId()),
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

    private void unfavoriteSelected() {
        Item item = selectedItem();
        if (item == null) {
            return;
        }
        if (!UiSupport.confirm(this, "确定取消收藏「" + item.getTitle() + "」吗？", "取消收藏")) {
            return;
        }
        UiTask.runVoid(this, "正在取消收藏…",
                () -> context.getSearchService().unfavorite(context.currentUserId(), item.getId()),
                () -> UiSupport.info(this, "已取消收藏。"));
    }

    private void initiateFlow() {
        Item item = selectedItem();
        if (item == null) {
            return;
        }
        if (item.getOwnerId() == context.currentUserId()) {
            UiSupport.error(this, "不能对自己发布的物品发起意向。");
            return;
        }
        String message = FlowInitiateDialog.show(this, item.getTitle());
        if (message == null) {
            return;
        }
        UiTask.runVoid(this, "正在提交意向…",
                () -> context.getFlowService().initiate(item.getId(), context.currentUserId(), message),
                () -> UiSupport.info(this, "意向已提交，等待发布者处理。"));
    }
}

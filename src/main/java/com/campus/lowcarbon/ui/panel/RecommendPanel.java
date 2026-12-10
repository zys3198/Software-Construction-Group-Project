package com.campus.lowcarbon.ui.panel;

import com.campus.lowcarbon.app.AppContext;
import com.campus.lowcarbon.model.entity.Item;
import com.campus.lowcarbon.model.entity.Recommendation;
import com.campus.lowcarbon.pattern.DataChangeBus;
import com.campus.lowcarbon.ui.DataChangeBinder;
import com.campus.lowcarbon.ui.UiSupport;
import com.campus.lowcarbon.ui.UiTask;
import com.campus.lowcarbon.ui.table.RecommendTableModel;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.FlowLayout;

public class RecommendPanel extends JPanel {

    private static final int TOP_N = 10;

    private final AppContext context;
    private final RecommendTableModel model = new RecommendTableModel();
    private final JTable table = new JTable(model);
    private int reloadVersion;

    public RecommendPanel(AppContext context) {
        this.context = context;
        buildUi();
        reload();
        DataChangeBinder.bind(this, topic -> {
            if (topic == DataChangeBus.Topic.ITEM || topic == DataChangeBus.Topic.VIEW
                    || topic == DataChangeBus.Topic.FLOW) {
                SwingUtilities.invokeLater(this::reload);
            }
        });
    }

    private void buildUi() {
        setLayout(new BorderLayout(0, 8));
        JPanel hint = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 8));
        hint.add(new JLabel("依据浏览、收藏与已完成流转的分类、标签相似度排序，每条给出推荐理由，最多 " + TOP_N + " 条"));
        add(hint, BorderLayout.NORTH);

        UiSupport.widths(table, 50, 190, 90, 70, 80, 105, 50, 120, 260, 140);
        UiSupport.onDoubleClick(table, this::showDetail);
        add(UiSupport.scroll(table, "暂无推荐",
                "浏览、收藏物品或完成一次流转后，这里会推荐分类与标签相近的在售物品"), BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
        JButton refreshButton = UiSupport.secondaryButton("刷新");
        JButton detailButton = UiSupport.secondaryButton("查看详情");
        JButton favoriteButton = UiSupport.secondaryButton("收藏");
        JButton flowButton = UiSupport.primaryButton("发起意向");
        refreshButton.addActionListener(event -> reload());
        detailButton.addActionListener(event -> showDetail());
        favoriteButton.addActionListener(event -> favorite());
        flowButton.addActionListener(event -> initiateFlow());
        actions.add(refreshButton);
        actions.add(detailButton);
        actions.add(favoriteButton);
        actions.add(flowButton);
        add(actions, BorderLayout.SOUTH);
    }

    public void refresh() {
        reload();
    }

    private void reload() {
        int version = ++reloadVersion;
        UiTask.run(this, "正在生成推荐…",
                () -> context.getRecommendService().recommend(context.currentUserId(), TOP_N),
                rows -> {
                    if (version == reloadVersion) {
                        model.setRows(rows);
                    }
                });
    }

    private Item selectedItem() {
        Recommendation recommendation = UiSupport.selected(table, model);
        if (recommendation == null) {
            UiSupport.info(this, "请先在表格中选择一个物品。");
            return null;
        }
        return recommendation.item();
    }

    private void showDetail() {
        Item item = selectedItem();
        if (item != null) {
            ItemActions.showDetail(this, context, item);
        }
    }

    private void favorite() {
        Item item = selectedItem();
        if (item != null) {
            ItemActions.favorite(this, context, item);
        }
    }

    private void initiateFlow() {
        Item item = selectedItem();
        if (item != null) {
            ItemActions.initiateFlow(this, context, item);
        }
    }
}

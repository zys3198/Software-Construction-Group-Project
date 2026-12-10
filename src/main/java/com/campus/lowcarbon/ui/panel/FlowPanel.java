package com.campus.lowcarbon.ui.panel;

import com.campus.lowcarbon.app.AppContext;
import com.campus.lowcarbon.exception.AppException;
import com.campus.lowcarbon.model.entity.FlowRecord;
import com.campus.lowcarbon.model.entity.Item;
import com.campus.lowcarbon.model.enums.FlowStatus;
import com.campus.lowcarbon.model.enums.TradeMode;
import com.campus.lowcarbon.model.enums.TradeType;
import com.campus.lowcarbon.pattern.DataChangeBus;
import com.campus.lowcarbon.ui.DataChangeBinder;
import com.campus.lowcarbon.ui.UiSupport;
import com.campus.lowcarbon.ui.UiTask;
import com.campus.lowcarbon.ui.dialog.ReviewDialog;
import com.campus.lowcarbon.ui.table.FlowTableModel;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.event.ListSelectionEvent;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class FlowPanel extends JPanel {

    private final AppContext context;
    private final FlowTableModel initiatedModel = new FlowTableModel(false);
    private final FlowTableModel receivedModel = new FlowTableModel(true);
    private final JTable initiatedTable = new JTable(initiatedModel);
    private final JTable receivedTable = new JTable(receivedModel);
    private final JTabbedPane tabs = new JTabbedPane();
    private final JComboBox<Object> statusCombo = new JComboBox<>();
    private List<FlowRecord> allInitiated = new ArrayList<>();
    private List<FlowRecord> allReceived = new ArrayList<>();
    private final Set<Long> reviewedFlowIds = new HashSet<>();
    private int reloadVersion;
    private final JButton acceptButton = UiSupport.primaryButton("接受意向");
    private final JButton rejectButton = UiSupport.secondaryButton("拒绝意向");
    private final JButton completeButton = UiSupport.primaryButton("完成流转");
    private final JButton cancelButton = UiSupport.secondaryButton("取消流转");
    private final JButton reviewButton = UiSupport.secondaryButton("评价");

    public FlowPanel(AppContext context) {
        this.context = context;
        buildUi();
        reload();
        DataChangeBinder.bind(this, topic -> {
            if (topic == DataChangeBus.Topic.FLOW || topic == DataChangeBus.Topic.REVIEW
                    || topic == DataChangeBus.Topic.ITEM) {
                SwingUtilities.invokeLater(this::reload);
            }
        });
    }

    private void buildUi() {
        setLayout(new BorderLayout(0, 8));
        initiatedTable.setAutoCreateRowSorter(true);
        receivedTable.setAutoCreateRowSorter(true);
        UiSupport.widths(initiatedTable, 50, 200, 100, 90, 180, 90, 145, 145);
        UiSupport.widths(receivedTable, 50, 200, 100, 90, 180, 90, 145, 145);
        initiatedTable.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        receivedTable.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        initiatedTable.getSelectionModel().addListSelectionListener(this::selectionChanged);
        receivedTable.getSelectionModel().addListSelectionListener(this::selectionChanged);
        tabs.addTab("我发起的", UiSupport.scroll(initiatedTable));
        tabs.addTab("我收到的", UiSupport.scroll(receivedTable));
        tabs.setSelectedIndex(1);
        tabs.addChangeListener(event -> {
            initiatedTable.clearSelection();
            receivedTable.clearSelection();
            updateButtons();
        });

        statusCombo.addItem("全部状态");
        for (FlowStatus status : FlowStatus.values()) {
            statusCombo.addItem(status);
        }
        statusCombo.addActionListener(event -> applyFilter());
        JPanel filter = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 8));
        filter.add(new JLabel("状态："));
        filter.add(statusCombo);
        add(filter, BorderLayout.NORTH);
        add(tabs, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
        JButton refreshButton = UiSupport.secondaryButton("刷新");
        refreshButton.addActionListener(event -> reload());
        acceptButton.addActionListener(event -> acceptSelected());
        rejectButton.addActionListener(event -> rejectSelected());
        completeButton.addActionListener(event -> completeSelected());
        cancelButton.addActionListener(event -> cancelSelected());
        reviewButton.addActionListener(event -> reviewSelected());
        actions.add(refreshButton);
        actions.add(acceptButton);
        actions.add(rejectButton);
        actions.add(completeButton);
        actions.add(cancelButton);
        actions.add(reviewButton);
        add(actions, BorderLayout.SOUTH);
        updateButtons();
    }

    private void selectionChanged(ListSelectionEvent event) {
        if (!event.getValueIsAdjusting()) {
            updateButtons();
        }
    }

    public void refresh() {
        reload();
    }

    private void reload() {
        long userId = context.currentUserId();
        int version = ++reloadVersion;
        UiTask.run(this, "正在加载流转记录…", () -> loadData(userId), data -> {
            if (version != reloadVersion) {
                return;
            }
            allInitiated = data.initiated();
            allReceived = data.received();
            reviewedFlowIds.clear();
            reviewedFlowIds.addAll(data.reviewed());
            applyFilter();
        });
    }

    private FlowData loadData(long userId) {
        List<FlowRecord> initiated = context.getFlowService().listInitiated(userId);
        List<FlowRecord> received = context.getFlowService().listReceived(userId);
        Set<Long> reviewed = new HashSet<>();
        collectReviewed(initiated, userId, reviewed);
        collectReviewed(received, userId, reviewed);
        return new FlowData(initiated, received, reviewed);
    }

    private void collectReviewed(List<FlowRecord> records, long userId, Set<Long> reviewed) {
        for (FlowRecord record : records) {
            if (record.getStatus() != FlowStatus.COMPLETED) {
                continue;
            }
            if (record.getBuyerId() != userId && record.getSellerId() != userId) {
                continue;
            }
            if (context.getReviewService().hasReviewed(record.getId(), userId)) {
                reviewed.add(record.getId());
            }
        }
    }

    private void applyFilter() {
        Object selected = statusCombo.getSelectedItem();
        FlowStatus status = selected instanceof FlowStatus flowStatus ? flowStatus : null;
        initiatedModel.setRows(filterByStatus(allInitiated, status));
        receivedModel.setRows(filterByStatus(allReceived, status));
        updateButtons();
    }

    private List<FlowRecord> filterByStatus(List<FlowRecord> records, FlowStatus status) {
        if (status == null) {
            return records;
        }
        List<FlowRecord> filtered = new ArrayList<>();
        for (FlowRecord record : records) {
            if (record.getStatus() == status) {
                filtered.add(record);
            }
        }
        return filtered;
    }

    private FlowRecord selectedFlow() {
        if (tabs.getSelectedIndex() == 0) {
            return UiSupport.selected(initiatedTable, initiatedModel);
        }
        return UiSupport.selected(receivedTable, receivedModel);
    }

    private void updateButtons() {
        FlowRecord flow = selectedFlow();
        long userId = context.currentUserId();
        boolean seller = flow != null && flow.getSellerId() == userId;
        boolean participant = flow != null
                && (flow.getBuyerId() == userId || flow.getSellerId() == userId);
        boolean receivedTab = tabs.getSelectedIndex() == 1;
        acceptButton.setEnabled(flow != null && receivedTab && seller
                && flow.getStatus() == FlowStatus.PENDING);
        rejectButton.setEnabled(flow != null && receivedTab && seller
                && flow.getStatus() == FlowStatus.PENDING);
        completeButton.setEnabled(flow != null && seller
                && flow.getStatus() == FlowStatus.NEGOTIATING);
        cancelButton.setEnabled(flow != null && participant && flow.getStatus().isActive());
        boolean reviewed = flow != null && reviewedFlowIds.contains(flow.getId());
        reviewButton.setEnabled(flow != null && flow.getStatus() == FlowStatus.COMPLETED
                && participant && !reviewed);
    }

    private void acceptSelected() {
        FlowRecord flow = selectedFlow();
        if (flow == null) {
            UiSupport.info(this, "请先选择一条流转记录。");
            return;
        }
        if (!UiSupport.confirm(this, "接受后物品将被锁定，其他待确认意向会自动取消。确定接受吗？",
                "接受意向")) {
            return;
        }
        UiTask.runVoid(this, "正在接受意向…",
                () -> context.getFlowService().accept(flow.getId(), context.currentUserId()),
                () -> UiSupport.info(this, "已接受意向，物品进入沟通锁定状态。"));
    }

    private void rejectSelected() {
        FlowRecord flow = selectedFlow();
        if (flow == null) {
            UiSupport.info(this, "请先选择一条流转记录。");
            return;
        }
        String reason = UiSupport.input(this, "请填写拒绝原因：", "拒绝意向");
        if (reason == null) {
            return;
        }
        UiTask.runVoid(this, "正在拒绝意向…",
                () -> context.getFlowService().reject(flow.getId(), context.currentUserId(), reason),
                () -> UiSupport.info(this, "已拒绝该意向。"));
    }

    private void completeSelected() {
        FlowRecord flow = selectedFlow();
        if (flow == null) {
            UiSupport.info(this, "请先选择一条流转记录。");
            return;
        }
        UiTask.run(this, "正在读取物品信息…",
                () -> context.getItemService().get(flow.getItemId()),
                item -> {
                    TradeType tradeType = null;
                    if (item.getTradeMode() == TradeMode.BOTH) {
                        Object[] options = {"售卖", "交换"};
                        int choice = JOptionPane.showOptionDialog(this,
                                "该物品支持售卖或交换，请选择本次交易方式：",
                                "选择交易方式", JOptionPane.DEFAULT_OPTION,
                                JOptionPane.QUESTION_MESSAGE, null, options, options[0]);
                        if (choice < 0) {
                            return;
                        }
                        tradeType = choice == 0 ? TradeType.SELL : TradeType.EXCHANGE;
                    }
                    if (!UiSupport.confirm(this, "完成后物品将标记为已完成，不能继续流转。确定完成吗？",
                            "完成流转")) {
                        return;
                    }
                    TradeType selectedType = tradeType;
                    UiTask.runVoid(this, "正在完成流转…",
                            () -> context.getFlowService().complete(flow.getId(),
                                    context.currentUserId(), selectedType),
                            () -> UiSupport.info(this, "流转已完成，双方可以互相评价。"));
                });
    }

    private void cancelSelected() {
        FlowRecord flow = selectedFlow();
        if (flow == null) {
            UiSupport.info(this, "请先选择一条流转记录。");
            return;
        }
        String reason = UiSupport.input(this, "请填写取消原因：", "取消流转");
        if (reason == null) {
            return;
        }
        UiTask.runVoid(this, "正在取消流转…",
                () -> context.getFlowService().cancel(flow.getId(), context.currentUserId(), reason),
                () -> UiSupport.info(this, "流转已取消。"));
    }

    private void reviewSelected() {
        FlowRecord flow = selectedFlow();
        if (flow == null) {
            UiSupport.info(this, "请先选择一条流转记录。");
            return;
        }
        ReviewDialog.ReviewInput input = ReviewDialog.show(this, flow.getItemTitle());
        if (input == null) {
            return;
        }
        UiTask.runVoid(this, "正在提交评价…",
                () -> context.getReviewService().submit(flow.getId(), context.currentUserId(),
                        input.rating(), input.comment()),
                () -> UiSupport.info(this, "评价提交成功，信用分已更新。"));
    }

    private record FlowData(List<FlowRecord> initiated, List<FlowRecord> received,
                            Set<Long> reviewed) {
    }
}

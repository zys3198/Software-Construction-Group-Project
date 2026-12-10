package com.campus.lowcarbon.ui.panel.admin;

import com.campus.lowcarbon.app.AppContext;
import com.campus.lowcarbon.exception.AppException;
import com.campus.lowcarbon.model.entity.User;
import com.campus.lowcarbon.model.enums.UserStatus;
import com.campus.lowcarbon.pattern.DataChangeBus;
import com.campus.lowcarbon.ui.DataChangeBinder;
import com.campus.lowcarbon.ui.UiSupport;
import com.campus.lowcarbon.ui.UiTask;
import com.campus.lowcarbon.ui.dialog.UserDetailDialog;
import com.campus.lowcarbon.ui.table.UserTableModel;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.FlowLayout;

public class UserManagePanel extends JPanel {

    private final AppContext context;
    private final UserTableModel model = new UserTableModel();
    private final JTable table = new JTable(model);
    private final JTextField keywordField = new JTextField(14);
    private final JComboBox<Object> statusCombo = new JComboBox<>();
    private int reloadVersion;

    public UserManagePanel(AppContext context) {
        this.context = context;
        buildUi();
        reload();
        DataChangeBinder.bind(this, topic -> {
            if (topic == DataChangeBus.Topic.USER) {
                SwingUtilities.invokeLater(this::reload);
            }
        });
    }

    private void buildUi() {
        setLayout(new BorderLayout(0, 8));
        statusCombo.addItem("全部状态");
        for (UserStatus status : UserStatus.values()) {
            statusCombo.addItem(status);
        }
        JPanel filter = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 8));
        filter.add(new JLabel("用户名："));
        filter.add(keywordField);
        filter.add(new JLabel("状态："));
        filter.add(statusCombo);
        JButton searchButton = UiSupport.primaryButton("查询");
        searchButton.addActionListener(event -> reload());
        filter.add(searchButton);
        statusCombo.addActionListener(event -> reload());
        add(filter, BorderLayout.NORTH);

        table.setAutoCreateRowSorter(true);
        UiSupport.widths(table, 60, 160, 110, 80, 100, 180);
        UiSupport.onDoubleClick(table, this::showDetail);
        add(UiSupport.scroll(table), BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
        JButton refreshButton = UiSupport.secondaryButton("刷新");
        JButton detailButton = UiSupport.secondaryButton("查看详情");
        JButton disableButton = UiSupport.dangerButton("禁用账号");
        JButton enableButton = UiSupport.secondaryButton("启用账号");
        refreshButton.addActionListener(event -> reload());
        detailButton.addActionListener(event -> showDetail());
        disableButton.addActionListener(event -> changeStatus(UserStatus.DISABLED));
        enableButton.addActionListener(event -> changeStatus(UserStatus.ACTIVE));
        actions.add(refreshButton);
        actions.add(detailButton);
        actions.add(disableButton);
        actions.add(enableButton);
        add(actions, BorderLayout.SOUTH);
    }

    public void refresh() {
        reload();
    }

    private void showDetail() {
        User user = UiSupport.selected(table, model);
        if (user == null) {
            UiSupport.info(this, "请先在表格中选择一个用户。");
            return;
        }
        try {
            new UserDetailDialog(SwingUtilities.getWindowAncestor(this), context, user)
                    .setVisible(true);
        } catch (AppException e) {
            UiSupport.error(this, e.getMessage());
        }
    }

    private void reload() {
        Object selected = statusCombo.getSelectedItem();
        UserStatus status = selected instanceof UserStatus userStatus ? userStatus : null;
        String keyword = keywordField.getText();
        int version = ++reloadVersion;
        UiTask.run(this, "正在查询用户…",
                () -> context.getAdminService().searchUsers(
                        keyword, status, context.currentUserId()),
                rows -> {
                    if (version == reloadVersion) {
                        model.setRows(rows);
                    }
                });
    }

    private void changeStatus(UserStatus status) {
        User user = UiSupport.selected(table, model);
        if (user == null) {
            UiSupport.info(this, "请先在表格中选择一个用户。");
            return;
        }
        String action = status == UserStatus.DISABLED ? "禁用" : "启用";
        if (!UiSupport.confirm(this, "确定" + action + "用户「" + user.getUsername() + "」吗？",
                action + "账号")) {
            return;
        }
        UiTask.runVoid(this, "正在" + action + "账号…",
                () -> context.getAdminService().setUserStatus(
                        user.getId(), status, context.currentUserId()),
                () -> {
                    UiSupport.info(this, "已" + action + "该账号。");
                    reload();
                });
    }
}

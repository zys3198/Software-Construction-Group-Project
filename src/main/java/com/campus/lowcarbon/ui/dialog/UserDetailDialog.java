package com.campus.lowcarbon.ui.dialog;

import com.campus.lowcarbon.app.AppContext;
import com.campus.lowcarbon.model.entity.Item;
import com.campus.lowcarbon.model.entity.Review;
import com.campus.lowcarbon.model.entity.User;
import com.campus.lowcarbon.ui.UiSupport;
import com.campus.lowcarbon.ui.UiTask;
import com.campus.lowcarbon.ui.table.ItemTableModel;
import com.campus.lowcarbon.ui.table.ReviewTableModel;
import com.campus.lowcarbon.util.DateUtil;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Window;
import java.util.List;

public class UserDetailDialog extends JDialog {

    private final AppContext context;
    private final User user;
    private final ItemTableModel itemModel = new ItemTableModel();
    private final ReviewTableModel reviewModel = new ReviewTableModel();
    private final JTabbedPane tabs = new JTabbedPane();

    public UserDetailDialog(Window owner, AppContext context, User user) {
        super(owner, "用户详情 - " + user.getUsername(), ModalityType.APPLICATION_MODAL);
        this.context = context;
        this.user = user;
        buildUi();
        loadData();
        pack();
        setLocationRelativeTo(owner);
    }

    private void buildUi() {
        JLabel summary = new JLabel("用户名：" + user.getUsername()
                + "    角色：" + user.getRole().getLabel()
                + "    信用分：" + user.getCreditScore()
                + "    状态：" + user.getStatus().getLabel()
                + "    注册时间：" + DateUtil.format(user.getCreatedAt()));
        summary.setFont(summary.getFont().deriveFont(Font.BOLD, 14f));
        summary.setBorder(BorderFactory.createEmptyBorder(12, 14, 8, 14));

        JTable itemTable = new JTable(itemModel);
        itemTable.setAutoCreateRowSorter(true);
        JTable reviewTable = new JTable(reviewModel);
        reviewTable.setAutoCreateRowSorter(true);

        tabs.addTab("发布记录（…）", UiSupport.scroll(itemTable));
        tabs.addTab("收到评价（…）", UiSupport.scroll(reviewTable));
        tabs.setPreferredSize(new Dimension(860, 380));

        JButton closeButton = UiSupport.secondaryButton("关闭");
        closeButton.addActionListener(event -> dispose());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(closeButton);

        setLayout(new BorderLayout());
        add(summary, BorderLayout.NORTH);
        add(tabs, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
    }

    private void loadData() {
        long userId = user.getId();
        long adminId = context.currentUserId();
        UiTask.run(this, "正在加载用户详情…", () -> {
            List<Item> items = context.getAdminService().listUserItems(userId, adminId);
            List<Review> reviews = context.getUserService().listReviews(userId);
            return new DetailData(items, reviews);
        }, data -> {
            itemModel.setRows(data.items());
            reviewModel.setRows(data.reviews());
            tabs.setTitleAt(0, "发布记录（" + data.items().size() + "）");
            tabs.setTitleAt(1, "收到评价（" + data.reviews().size() + "）");
        });
    }

    private record DetailData(List<Item> items, List<Review> reviews) {
    }
}

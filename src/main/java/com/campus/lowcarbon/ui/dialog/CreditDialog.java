package com.campus.lowcarbon.ui.dialog;

import com.campus.lowcarbon.app.AppContext;
import com.campus.lowcarbon.model.entity.Review;
import com.campus.lowcarbon.model.entity.User;
import com.campus.lowcarbon.ui.UiSupport;
import com.campus.lowcarbon.ui.UiTask;
import com.campus.lowcarbon.ui.table.ReviewTableModel;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Window;
import java.util.List;

public class CreditDialog extends JDialog {

    private final AppContext context;
    private final JLabel summary = new JLabel("正在加载信用信息…");
    private final ReviewTableModel model = new ReviewTableModel();
    private final JTable table = new JTable(model);

    public CreditDialog(Window owner, AppContext context) {
        super(owner, "我的信用", ModalityType.APPLICATION_MODAL);
        this.context = context;
        User cached = context.getCurrentUser();
        if (cached != null) {
            summary.setText("当前信用分：" + cached.getCreditScore() + "    正在加载评价…");
        }
        buildUi();
        loadData();
        pack();
        setLocationRelativeTo(owner);
    }

    private void buildUi() {
        summary.setFont(summary.getFont().deriveFont(Font.BOLD, 16f));
        summary.setBorder(BorderFactory.createEmptyBorder(12, 16, 8, 16));

        table.setAutoCreateRowSorter(true);
        table.getColumnModel().getColumn(0).setPreferredWidth(140);
        table.getColumnModel().getColumn(1).setPreferredWidth(100);
        table.getColumnModel().getColumn(2).setPreferredWidth(60);
        table.getColumnModel().getColumn(3).setPreferredWidth(320);

        JButton closeButton = UiSupport.secondaryButton("关闭");
        closeButton.addActionListener(event -> dispose());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(closeButton);

        JPanel center = UiSupport.scroll(table, "暂无评价", "完成流转后，对方的评价会显示在这里");
        center.setPreferredSize(new Dimension(640, 280));

        setLayout(new BorderLayout());
        add(summary, BorderLayout.NORTH);
        add(center, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
    }

    private void loadData() {
        long userId = context.currentUserId();
        UiTask.run(this, "正在加载信用信息…", () -> {
            context.refreshCurrentUser();
            User user = context.getCurrentUser();
            List<Review> reviews = context.getUserService().listReviews(userId);
            return new CreditData(user, reviews);
        }, data -> {
            if (data.user() != null) {
                summary.setText("当前信用分：" + data.user().getCreditScore()
                        + "    收到评价：" + data.reviews().size() + " 条");
            } else {
                summary.setText("收到评价：" + data.reviews().size() + " 条");
            }
            model.setRows(data.reviews());
        });
    }

    private record CreditData(User user, List<Review> reviews) {
    }
}

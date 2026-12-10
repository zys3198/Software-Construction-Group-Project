package com.campus.lowcarbon.ui.dialog;

import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.GridLayout;

/**
 * 评价输入框。返回 null 表示取消。
 */
public final class ReviewDialog {

    private ReviewDialog() {
    }

    public record ReviewInput(int rating, String comment) {
    }

    public static ReviewInput show(Component parent, String itemTitle) {
        JComboBox<String> ratingCombo = new JComboBox<>(new String[]{
                "5 分 - 非常好", "4 分 - 好", "3 分 - 一般", "2 分 - 较差", "1 分 - 很差"
        });
        JTextArea commentArea = new JTextArea(4, 30);
        commentArea.setLineWrap(true);
        commentArea.setWrapStyleWord(true);
        JPanel ratingPanel = new JPanel(new GridLayout(1, 2, 8, 0));
        ratingPanel.add(new JLabel("评分："));
        ratingPanel.add(ratingCombo);
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.add(new JLabel("评价「" + itemTitle + "」的本次流转："), BorderLayout.NORTH);
        JPanel center = new JPanel(new BorderLayout(0, 8));
        center.add(ratingPanel, BorderLayout.NORTH);
        center.add(new JScrollPane(commentArea), BorderLayout.CENTER);
        panel.add(center, BorderLayout.CENTER);
        int result = JOptionPane.showConfirmDialog(parent, panel, "评价",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (result != JOptionPane.OK_OPTION) {
            return null;
        }
        int rating = 5 - ratingCombo.getSelectedIndex();
        return new ReviewInput(rating, commentArea.getText());
    }
}

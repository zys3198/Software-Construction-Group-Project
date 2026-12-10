package com.campus.lowcarbon.ui.dialog;

import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import java.awt.BorderLayout;
import java.awt.Component;

/**
 * 发起意向的留言输入框。返回 null 表示取消。
 */
public final class FlowInitiateDialog {

    private FlowInitiateDialog() {
    }

    public static String show(Component parent, String itemTitle) {
        JTextArea messageArea = new JTextArea(5, 32);
        messageArea.setLineWrap(true);
        messageArea.setWrapStyleWord(true);
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.add(new JLabel("向「" + itemTitle + "」发起意向，可填写留言（300 字以内）："),
                BorderLayout.NORTH);
        panel.add(new JScrollPane(messageArea), BorderLayout.CENTER);
        int result = JOptionPane.showConfirmDialog(parent, panel, "发起意向",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        return result == JOptionPane.OK_OPTION ? messageArea.getText() : null;
    }
}

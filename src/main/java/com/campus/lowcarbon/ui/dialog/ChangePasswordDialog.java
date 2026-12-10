package com.campus.lowcarbon.ui.dialog;

import com.campus.lowcarbon.app.AppContext;
import com.campus.lowcarbon.ui.UiSupport;
import com.campus.lowcarbon.ui.UiTask;

import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;

public class ChangePasswordDialog extends JDialog {

    private final AppContext context;
    private final JPasswordField oldField = new JPasswordField(18);
    private final JPasswordField newField = new JPasswordField(18);
    private final JPasswordField confirmField = new JPasswordField(18);
    private final JButton saveButton = UiSupport.primaryButton("保存");

    public ChangePasswordDialog(Window owner, AppContext context) {
        super(owner, "修改密码", ModalityType.APPLICATION_MODAL);
        this.context = context;
        buildUi();
        pack();
        setLocationRelativeTo(owner);
    }

    private void buildUi() {
        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 10, 8, 10);
        gbc.anchor = GridBagConstraints.WEST;

        gbc.gridx = 0;
        gbc.gridy = 0;
        form.add(new JLabel("旧密码："), gbc);
        gbc.gridx = 1;
        form.add(oldField, gbc);

        gbc.gridx = 0;
        gbc.gridy = 1;
        form.add(new JLabel("新密码："), gbc);
        gbc.gridx = 1;
        form.add(newField, gbc);

        gbc.gridx = 0;
        gbc.gridy = 2;
        form.add(new JLabel("确认新密码："), gbc);
        gbc.gridx = 1;
        form.add(confirmField, gbc);

        gbc.gridx = 0;
        gbc.gridy = 3;
        gbc.gridwidth = 2;
        form.add(new JLabel("新密码至少 6 位，且同时包含字母和数字"), gbc);

        JButton cancelButton = UiSupport.secondaryButton("取消");
        saveButton.addActionListener(event -> save());
        cancelButton.addActionListener(event -> dispose());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(saveButton);
        buttons.add(cancelButton);

        setLayout(new BorderLayout());
        add(form, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
        getRootPane().setDefaultButton(saveButton);
    }

    private void save() {
        String newPassword = new String(newField.getPassword());
        String confirm = new String(confirmField.getPassword());
        if (!newPassword.equals(confirm)) {
            UiSupport.error(this, "两次输入的新密码不一致");
            return;
        }
        String oldPassword = new String(oldField.getPassword());
        saveButton.setEnabled(false);
        UiTask.runVoid(this, "正在修改密码…",
                () -> context.getAuthService().changePassword(
                        context.currentUserId(), oldPassword, newPassword),
                () -> {
                    UiSupport.info(this, "密码修改成功，请牢记新密码。");
                    dispose();
                },
                null,
                () -> saveButton.setEnabled(true));
    }
}

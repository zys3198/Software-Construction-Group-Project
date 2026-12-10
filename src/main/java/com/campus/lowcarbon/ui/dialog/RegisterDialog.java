package com.campus.lowcarbon.ui.dialog;

import com.campus.lowcarbon.app.AppContext;
import com.campus.lowcarbon.ui.UiSupport;
import com.campus.lowcarbon.ui.UiTask;

import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.util.function.Consumer;

public class RegisterDialog extends JDialog {

    private final AppContext context;
    private final Consumer<String> onSuccess;
    private final JTextField usernameField = new JTextField(18);
    private final JPasswordField passwordField = new JPasswordField(18);
    private final JPasswordField confirmField = new JPasswordField(18);
    private final JButton registerButton = UiSupport.primaryButton("注册");

    public RegisterDialog(Window owner, AppContext context, Consumer<String> onSuccess) {
        super(owner, "用户注册", ModalityType.APPLICATION_MODAL);
        this.context = context;
        this.onSuccess = onSuccess;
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
        form.add(new JLabel("用户名："), gbc);
        gbc.gridx = 1;
        form.add(usernameField, gbc);

        gbc.gridx = 0;
        gbc.gridy = 1;
        form.add(new JLabel("密码："), gbc);
        gbc.gridx = 1;
        form.add(passwordField, gbc);

        gbc.gridx = 0;
        gbc.gridy = 2;
        form.add(new JLabel("确认密码："), gbc);
        gbc.gridx = 1;
        form.add(confirmField, gbc);

        gbc.gridx = 0;
        gbc.gridy = 3;
        gbc.gridwidth = 2;
        form.add(new JLabel("用户名 3—20 位字母数字下划线；密码至少 6 位且含字母和数字"), gbc);

        JButton cancelButton = UiSupport.secondaryButton("取消");
        registerButton.addActionListener(event -> submit());
        cancelButton.addActionListener(event -> dispose());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(registerButton);
        buttons.add(cancelButton);

        setLayout(new BorderLayout());
        add(form, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
        getRootPane().setDefaultButton(registerButton);
    }

    private void submit() {
        String username = usernameField.getText();
        String password = new String(passwordField.getPassword());
        String confirm = new String(confirmField.getPassword());
        registerButton.setEnabled(false);
        UiTask.run(this, "正在注册…",
                () -> context.getAuthService().register(username, password, confirm),
                user -> {
                    UiSupport.info(this, "注册成功，请使用新账号登录。");
                    if (onSuccess != null) {
                        onSuccess.accept(user.getUsername());
                    }
                    dispose();
                },
                null,
                () -> registerButton.setEnabled(true));
    }
}

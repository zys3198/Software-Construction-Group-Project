package com.campus.lowcarbon.ui;

import com.campus.lowcarbon.app.AppContext;
import com.campus.lowcarbon.ui.dialog.RegisterDialog;
import com.formdev.flatlaf.FlatClientProperties;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

public class LoginFrame extends JFrame {

    private final AppContext context;
    private final JTextField usernameField = new JTextField();
    private final JPasswordField passwordField = new JPasswordField();
    private final JButton loginButton = UiSupport.primaryButton("登录");

    public LoginFrame(AppContext context) {
        super("低碳校园资源循环流转系统 - 登录");
        this.context = context;
        buildUi();
        setSize(960, 620);
        setResizable(false);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
    }

    private void buildUi() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UiTheme.BACKGROUND);
        root.add(buildBrandPanel(), BorderLayout.WEST);
        root.add(buildFormPanel(), BorderLayout.CENTER);
        setContentPane(root);
    }

    private JPanel buildBrandPanel() {
        JPanel brand = new JPanel();
        brand.setLayout(new BoxLayout(brand, BoxLayout.Y_AXIS));
        brand.setBackground(UiTheme.PRIMARY_DARK);
        brand.setPreferredSize(new Dimension(396, 0));
        brand.setBorder(BorderFactory.createEmptyBorder(44, 42, 34, 42));

        JLabel eyebrow = new JLabel("LOW CARBON CAMPUS");
        eyebrow.setFont(UiTheme.font(Font.BOLD, 11));
        eyebrow.setForeground(new Color(0xA5D6A7));
        eyebrow.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel title = new JLabel("低碳校园");
        title.setFont(UiTheme.font(Font.BOLD, 30));
        title.setForeground(Color.WHITE);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel subtitle = new JLabel("资源循环流转系统");
        subtitle.setFont(UiTheme.font(Font.PLAIN, 15));
        subtitle.setForeground(new Color(0xC8E6C9));
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel tagline = new JLabel("让闲置物品在校园里继续流转");
        tagline.setFont(UiTheme.font(Font.PLAIN, 12));
        tagline.setForeground(new Color(0x9CCC9C));
        tagline.setAlignmentX(Component.LEFT_ALIGNMENT);

        brand.add(eyebrow);
        brand.add(Box.createVerticalStrut(20));
        brand.add(title);
        brand.add(Box.createVerticalStrut(6));
        brand.add(subtitle);
        brand.add(Box.createVerticalStrut(14));
        brand.add(tagline);
        brand.add(Box.createVerticalGlue());
        brand.add(feature("发布闲置物品", "填写信息，快速上架"));
        brand.add(Box.createVerticalStrut(18));
        brand.add(feature("发起流转意向", "与校内同学完成交接"));
        brand.add(Box.createVerticalStrut(18));
        brand.add(feature("积累低碳记录", "查看流转与减排统计"));
        brand.add(Box.createVerticalStrut(32));

        JLabel footer = new JLabel("每一件闲置，都值得继续使用");
        footer.setFont(UiTheme.font(Font.PLAIN, 11));
        footer.setForeground(new Color(0x81C784));
        footer.setAlignmentX(Component.LEFT_ALIGNMENT);
        brand.add(footer);

        return brand;
    }

    private JPanel feature(String title, String description) {
        JPanel row = new JPanel();
        row.setOpaque(false);
        row.setLayout(new BoxLayout(row, BoxLayout.X_AXIS));
        row.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel check = new JLabel("✓");
        check.setFont(UiTheme.font(Font.BOLD, 14));
        check.setForeground(new Color(0xA5D6A7));
        check.setAlignmentY(Component.TOP_ALIGNMENT);

        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(UiTheme.font(Font.BOLD, 13));
        titleLabel.setForeground(Color.WHITE);
        titleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel descriptionLabel = new JLabel(description);
        descriptionLabel.setFont(UiTheme.font(Font.PLAIN, 11));
        descriptionLabel.setForeground(new Color(0xA5D6A7));
        descriptionLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        text.add(titleLabel);
        text.add(Box.createVerticalStrut(3));
        text.add(descriptionLabel);

        row.add(check);
        row.add(Box.createHorizontalStrut(10));
        row.add(text);
        return row;
    }

    private JPanel buildFormPanel() {
        JPanel right = new JPanel(new BorderLayout());
        right.setBackground(UiTheme.BACKGROUND);
        right.setBorder(BorderFactory.createEmptyBorder(24, 0, 18, 0));

        JPanel center = new JPanel(new GridBagLayout());
        center.setOpaque(false);
        center.add(buildLoginCard());

        JLabel local = new JLabel("数据保存在本机 SQLite 数据库", SwingConstants.CENTER);
        local.setFont(UiTheme.font(Font.PLAIN, 11));
        local.setForeground(UiTheme.MUTED);
        local.setBorder(BorderFactory.createEmptyBorder(12, 0, 0, 0));

        right.add(center, BorderLayout.CENTER);
        right.add(local, BorderLayout.SOUTH);
        return right;
    }

    private JPanel buildLoginCard() {
        JPanel card = new JPanel(new GridBagLayout());
        card.setBackground(UiTheme.SURFACE);
        card.setPreferredSize(new Dimension(360, 440));
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.BORDER, 1, true),
                BorderFactory.createEmptyBorder(32, 32, 28, 32)));

        JLabel title = new JLabel("账号登录");
        title.setFont(UiTheme.font(Font.BOLD, 20));
        title.setForeground(UiTheme.TEXT);

        JLabel subtitle = new JLabel("使用校园账号进入系统");
        subtitle.setFont(UiTheme.font(Font.PLAIN, 12));
        subtitle.setForeground(UiTheme.MUTED);

        usernameField.setFont(UiTheme.font(Font.PLAIN, 14));
        usernameField.setPreferredSize(new Dimension(0, 36));
        usernameField.setMinimumSize(new Dimension(0, 36));
        usernameField.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "请输入用户名");
        usernameField.addActionListener(event -> login());

        passwordField.setFont(UiTheme.font(Font.PLAIN, 14));
        passwordField.setPreferredSize(new Dimension(0, 36));
        passwordField.setMinimumSize(new Dimension(0, 36));
        passwordField.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "请输入密码");
        passwordField.addActionListener(event -> login());

        loginButton.addActionListener(event -> login());
        loginButton.setPreferredSize(new Dimension(0, 40));

        JButton registerButton = UiSupport.textButton("注册新用户");
        registerButton.addActionListener(event -> openRegister());

        JLabel hint = new JLabel("初始管理员账号 admin，首次登录后请修改密码", SwingConstants.CENTER);
        hint.setFont(UiTheme.font(Font.PLAIN, 11));
        hint.setForeground(UiTheme.MUTED);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.weightx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.WEST;

        gbc.gridy = 0;
        gbc.insets = new Insets(0, 0, 0, 0);
        card.add(title, gbc);
        gbc.gridy = 1;
        gbc.insets = new Insets(6, 0, 26, 0);
        card.add(subtitle, gbc);
        gbc.gridy = 2;
        gbc.insets = new Insets(0, 0, 6, 0);
        card.add(fieldLabel("用户名"), gbc);
        gbc.gridy = 3;
        gbc.insets = new Insets(0, 0, 16, 0);
        card.add(usernameField, gbc);
        gbc.gridy = 4;
        gbc.insets = new Insets(0, 0, 6, 0);
        card.add(fieldLabel("密码"), gbc);
        gbc.gridy = 5;
        gbc.insets = new Insets(0, 0, 24, 0);
        card.add(passwordField, gbc);
        gbc.gridy = 6;
        gbc.insets = new Insets(0, 0, 12, 0);
        card.add(loginButton, gbc);
        gbc.gridy = 7;
        gbc.insets = new Insets(0, 0, 18, 0);
        card.add(registerButton, gbc);
        gbc.gridy = 8;
        gbc.insets = new Insets(0, 0, 0, 0);
        card.add(hint, gbc);
        return card;
    }

    private JLabel fieldLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(UiTheme.font(Font.BOLD, 12));
        label.setForeground(UiTheme.MUTED);
        return label;
    }

    private void login() {
        String username = usernameField.getText();
        String password = new String(passwordField.getPassword());
        loginButton.setEnabled(false);
        UiTask.run(this, "正在登录…",
                () -> context.getAuthService().login(username, password),
                user -> {
                    context.setCurrentUser(user);
                    MainFrame mainFrame = new MainFrame(context);
                    mainFrame.setVisible(true);
                    dispose();
                },
                cause -> {
                    UiSupport.error(this, cause.getMessage());
                    passwordField.setText("");
                },
                () -> loginButton.setEnabled(true));
    }

    private void openRegister() {
        RegisterDialog dialog = new RegisterDialog(this, context,
                username -> usernameField.setText(username));
        dialog.setVisible(true);
    }
}

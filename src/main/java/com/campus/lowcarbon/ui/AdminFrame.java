package com.campus.lowcarbon.ui;

import com.campus.lowcarbon.app.AppContext;
import com.campus.lowcarbon.exception.BusinessException;
import com.campus.lowcarbon.model.entity.User;
import com.campus.lowcarbon.ui.panel.StatsPanel;
import com.campus.lowcarbon.ui.panel.admin.AdminItemPanel;
import com.campus.lowcarbon.ui.panel.admin.CategoryPanel;
import com.campus.lowcarbon.ui.panel.admin.LogPanel;
import com.campus.lowcarbon.ui.panel.admin.UserManagePanel;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.JToolBar;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class AdminFrame extends JFrame {

    private static final DateTimeFormatter BACKUP_STAMP = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");

    private final AppContext context;
    private final JTabbedPane tabs = new JTabbedPane();
    private final JLabel statusLabel = new JLabel("就绪");
    private final UserManagePanel userManagePanel;
    private final CategoryPanel categoryPanel;
    private final AdminItemPanel adminItemPanel;
    private final StatsPanel statsPanel;
    private final LogPanel logPanel;

    public AdminFrame(AppContext context) {
        super("管理员后台");
        User user = context.getCurrentUser();
        if (user == null || !user.isAdmin()) {
            throw new BusinessException("无管理员权限");
        }
        this.context = context;
        UiTask.bindStatus(this, statusLabel);
        this.userManagePanel = new UserManagePanel(context);
        this.categoryPanel = new CategoryPanel(context);
        this.adminItemPanel = new AdminItemPanel(context);
        this.statsPanel = new StatsPanel(context, true);
        this.logPanel = new LogPanel(context);

        setJMenuBar(buildMenuBar());
        JPanel north = new JPanel(new BorderLayout());
        north.add(buildTopBar(user), BorderLayout.NORTH);
        north.add(buildToolBar(), BorderLayout.SOUTH);
        add(north, BorderLayout.NORTH);
        add(buildTabs(), BorderLayout.CENTER);
        add(buildStatusBar(), BorderLayout.SOUTH);
        installShortcuts();
        setSize(1240, 800);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
    }

    private JMenuBar buildMenuBar() {
        JMenuBar menuBar = new JMenuBar();
        menuBar.setBackground(UiTheme.SURFACE);
        menuBar.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, UiTheme.BORDER));

        JMenu systemMenu = new JMenu("系统");
        systemMenu.setFont(UiTheme.font(Font.PLAIN, 13));
        systemMenu.add(UiSupport.menuItem("刷新当前页", "F5", this::refreshCurrentTab));
        systemMenu.addSeparator();
        systemMenu.add(UiSupport.menuItem("备份数据库…", null, this::chooseBackupTarget));
        systemMenu.add(UiSupport.menuItem("恢复数据库…", null, this::chooseRestoreSource));
        systemMenu.addSeparator();
        systemMenu.add(UiSupport.menuItem("关闭后台", "control W", this::dispose));
        menuBar.add(systemMenu);

        JMenu manageMenu = new JMenu("管理");
        manageMenu.setFont(UiTheme.font(Font.PLAIN, 13));
        manageMenu.add(UiSupport.menuItem("用户管理", "control 1", () -> selectTab(0)));
        manageMenu.add(UiSupport.menuItem("类别维护", "control 2", () -> selectTab(1)));
        manageMenu.add(UiSupport.menuItem("物品监管", "control 3", () -> selectTab(2)));
        manageMenu.add(UiSupport.menuItem("全平台统计", "control 4", () -> selectTab(3)));
        manageMenu.add(UiSupport.menuItem("操作日志", "control 5", () -> selectTab(4)));
        menuBar.add(manageMenu);

        JMenu helpMenu = new JMenu("帮助");
        helpMenu.setFont(UiTheme.font(Font.PLAIN, 13));
        helpMenu.add(UiSupport.menuItem("关于", null, () -> UiSupport.info(this,
                "低碳校园资源循环流转桌面系统 · 管理员后台\n版本 1.0.0")));
        menuBar.add(helpMenu);
        return menuBar;
    }

    private JPanel buildTopBar(User user) {
        JPanel bar = new JPanel(new BorderLayout(18, 0));
        bar.setBackground(UiTheme.SURFACE);
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UiTheme.BORDER),
                BorderFactory.createEmptyBorder(10, 24, 10, 24)));
        bar.setPreferredSize(new Dimension(0, 64));

        JPanel brand = new JPanel();
        brand.setOpaque(false);
        brand.setLayout(new BoxLayout(brand, BoxLayout.X_AXIS));

        JLabel logo = new JLabel("管", JLabel.CENTER);
        logo.setOpaque(true);
        logo.setBackground(UiTheme.PRIMARY_DARK);
        logo.setForeground(Color.WHITE);
        logo.setFont(UiTheme.font(Font.BOLD, 18));
        logo.setPreferredSize(new Dimension(36, 36));
        logo.setMaximumSize(new Dimension(36, 36));
        logo.setMinimumSize(new Dimension(36, 36));

        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("管理员后台");
        title.setFont(UiTheme.font(Font.BOLD, 20));
        title.setForeground(UiTheme.PRIMARY_DARK);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel subtitle = new JLabel("用户 · 类别 · 物品 · 统计 · 日志");
        subtitle.setFont(UiTheme.font(Font.PLAIN, 11));
        subtitle.setForeground(UiTheme.MUTED);
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        text.add(title);
        text.add(Box.createVerticalStrut(2));
        text.add(subtitle);

        brand.add(logo);
        brand.add(Box.createHorizontalStrut(12));
        brand.add(text);
        bar.add(brand, BorderLayout.WEST);

        JPanel right = new JPanel();
        right.setOpaque(false);
        right.setLayout(new BoxLayout(right, BoxLayout.X_AXIS));
        JLabel userLabel = new JLabel(user.getUsername());
        userLabel.setFont(UiTheme.font(Font.BOLD, 13));
        userLabel.setForeground(UiTheme.TEXT);
        right.add(userLabel);
        right.add(Box.createHorizontalStrut(12));

        JLabel badge = new JLabel("管理员模式");
        badge.setOpaque(true);
        badge.setBackground(UiTheme.PRIMARY_LIGHT);
        badge.setForeground(UiTheme.PRIMARY_DARK);
        badge.setFont(UiTheme.font(Font.BOLD, 12));
        badge.setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 12));
        right.add(badge);
        bar.add(right, BorderLayout.EAST);
        return bar;
    }

    private JToolBar buildToolBar() {
        JToolBar toolBar = new JToolBar();
        toolBar.setFloatable(false);
        toolBar.setRollover(true);
        toolBar.setBackground(UiTheme.SURFACE);
        toolBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UiTheme.BORDER),
                BorderFactory.createEmptyBorder(6, 18, 6, 18)));
        toolBar.add(UiSupport.toolButton("刷新", this::refreshCurrentTab));
        toolBar.addSeparator(new Dimension(18, 0));
        toolBar.add(UiSupport.toolButton("用户管理", () -> selectTab(0)));
        toolBar.add(UiSupport.toolButton("类别维护", () -> selectTab(1)));
        toolBar.add(UiSupport.toolButton("物品监管", () -> selectTab(2)));
        toolBar.add(UiSupport.toolButton("全平台统计", () -> selectTab(3)));
        toolBar.add(UiSupport.toolButton("操作日志", () -> selectTab(4)));
        toolBar.addSeparator(new Dimension(18, 0));
        toolBar.add(UiSupport.toolButton("备份数据库", this::chooseBackupTarget));
        toolBar.add(UiSupport.toolButton("恢复数据库", this::chooseRestoreSource));
        return toolBar;
    }

    private JTabbedPane buildTabs() {
        tabs.setFont(UiTheme.font(Font.BOLD, 13));
        tabs.setBackground(UiTheme.BACKGROUND);
        tabs.setBorder(BorderFactory.createEmptyBorder(8, 8, 0, 8));
        tabs.addTab("用户管理", UiSupport.page(
                "用户管理", "查看账号状态、信用分与操作详情", userManagePanel));
        tabs.addTab("类别维护", UiSupport.page(
                "类别维护", "维护物品分类，保证发布时可以选择", categoryPanel));
        tabs.addTab("物品监管", UiSupport.page(
                "物品监管", "审核在售物品并处理违规内容", adminItemPanel));
        tabs.addTab("全平台统计", UiSupport.page(
                "全平台统计", "查看全平台用户、物品、流转与减排数据", statsPanel));
        tabs.addTab("操作日志", UiSupport.page(
                "操作日志", "检索系统操作记录，追溯关键动作", logPanel));
        return tabs;
    }

    private JPanel buildStatusBar() {
        JPanel statusPanel = new JPanel(new BorderLayout());
        statusPanel.setBackground(UiTheme.SURFACE);
        statusPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, UiTheme.BORDER),
                BorderFactory.createEmptyBorder(7, 24, 7, 24)));
        statusLabel.setFont(UiTheme.font(Font.PLAIN, 11));
        statusLabel.setForeground(UiTheme.MUTED);
        statusPanel.add(statusLabel, BorderLayout.WEST);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        right.setOpaque(false);
        JLabel mode = new JLabel("管理员会话");
        mode.setFont(UiTheme.font(Font.PLAIN, 11));
        mode.setForeground(UiTheme.MUTED);
        right.add(mode);
        statusPanel.add(right, BorderLayout.EAST);
        return statusPanel;
    }

    private void chooseBackupTarget() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("备份数据库");
        Path dbFile = context.getConfigManager().dbPath();
        if (dbFile.getParent() != null) {
            chooser.setCurrentDirectory(dbFile.getParent().toFile());
        }
        chooser.setSelectedFile(new File("lowcarbon-backup-"
                + LocalDateTime.now().format(BACKUP_STAMP) + ".db"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File selected = chooser.getSelectedFile();
        if (selected == null) {
            return;
        }
        if (selected.exists() && !UiSupport.confirm(this,
                "文件已存在，备份会覆盖它：\n" + selected.getAbsolutePath(), "备份数据库")) {
            return;
        }
        Path target = selected.toPath();
        UiTask.runVoid(this, "正在备份数据库…",
                () -> context.getAdminService().backupDatabase(target, context.currentUserId()),
                () -> UiSupport.info(this, "数据库已备份到：\n" + target.toAbsolutePath()));
    }

    private void chooseRestoreSource() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("恢复数据库");
        Path dbFile = context.getConfigManager().dbPath();
        if (dbFile.getParent() != null) {
            chooser.setCurrentDirectory(dbFile.getParent().toFile());
        }
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File selected = chooser.getSelectedFile();
        if (selected == null) {
            return;
        }
        Path source = selected.toPath();
        if (!Files.isRegularFile(source)) {
            UiSupport.error(this, "备份文件不存在：" + source.toAbsolutePath());
            return;
        }
        if (!UiSupport.confirm(this,
                "将用备份文件覆盖当前数据库：\n" + source.toAbsolutePath()
                        + "\n\n恢复完成后需要重新登录，是否继续？",
                "恢复数据库（第 1 步确认）")) {
            return;
        }
        if (!UiSupport.confirm(this,
                "再次确认：备份之后产生的数据会永久丢失，当前数据库将被覆盖。\n"
                        + "恢复完成后会退出当前会话并回到登录界面。",
                "恢复数据库（第 2 步确认）")) {
            return;
        }
        UiTask.runVoid(this, "正在恢复数据库…",
                () -> context.getAdminService().restoreDatabase(source, context.currentUserId()),
                this::afterRestore);
    }

    private void afterRestore() {
        context.setCurrentUser(null);
        for (Window window : Window.getWindows()) {
            window.dispose();
        }
        new LoginFrame(context).setVisible(true);
    }

    private void installShortcuts() {
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke("F5"), "refreshPage");
        getRootPane().getActionMap().put("refreshPage", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent event) {
                refreshCurrentTab();
            }
        });
    }

    private void selectTab(int index) {
        if (index >= 0 && index < tabs.getTabCount()) {
            tabs.setSelectedIndex(index);
        }
    }

    public void refresh() {
        userManagePanel.refresh();
        categoryPanel.refresh();
        adminItemPanel.refresh();
        statsPanel.refresh();
        logPanel.refresh();
    }

    private void refreshCurrentTab() {
        switch (tabs.getSelectedIndex()) {
            case 0 -> userManagePanel.refresh();
            case 1 -> categoryPanel.refresh();
            case 2 -> adminItemPanel.refresh();
            case 3 -> statsPanel.refresh();
            case 4 -> logPanel.refresh();
            default -> {
            }
        }
    }
}

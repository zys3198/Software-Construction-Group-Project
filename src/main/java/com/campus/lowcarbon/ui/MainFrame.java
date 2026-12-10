package com.campus.lowcarbon.ui;

import com.campus.lowcarbon.app.AppContext;
import com.campus.lowcarbon.model.entity.User;
import com.campus.lowcarbon.pattern.DataChangeBus;
import com.campus.lowcarbon.ui.dialog.ChangePasswordDialog;
import com.campus.lowcarbon.ui.dialog.CreditDialog;
import com.campus.lowcarbon.ui.panel.FavoritePanel;
import com.campus.lowcarbon.ui.panel.FlowPanel;
import com.campus.lowcarbon.ui.panel.ItemListPanel;
import com.campus.lowcarbon.ui.panel.MyItemPanel;
import com.campus.lowcarbon.ui.panel.RecommendPanel;
import com.campus.lowcarbon.ui.panel.StatsPanel;
import com.campus.lowcarbon.util.LogUtil;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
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
import java.awt.event.ActionEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

public class MainFrame extends JFrame {

    private final AppContext context;
    private final ItemListPanel itemListPanel;
    private final MyItemPanel myItemPanel;
    private final FavoritePanel favoritePanel;
    private final FlowPanel flowPanel;
    private final StatsPanel statsPanel;
    private final RecommendPanel recommendPanel;
    private final JTabbedPane tabs = new JTabbedPane();
    private final JButton accountButton = UiSupport.ghostButton("账户");
    private final JLabel creditLabel = new JLabel();
    private final JLabel statusLabel = new JLabel("就绪");
    private final DataChangeBus bus = DataChangeBus.getInstance();
    private AutoCloseable busSubscription;
    private AdminFrame adminFrame;

    public MainFrame(AppContext context) {
        super("低碳校园资源循环流转系统");
        this.context = context;
        UiTask.bindStatus(this, statusLabel);
        this.itemListPanel = new ItemListPanel(context);
        this.myItemPanel = new MyItemPanel(context);
        this.favoritePanel = new FavoritePanel(context);
        this.flowPanel = new FlowPanel(context);
        this.statsPanel = new StatsPanel(context, false);
        this.recommendPanel = new RecommendPanel(context);

        setJMenuBar(buildMenuBar());
        JPanel north = new JPanel(new BorderLayout());
        north.add(buildTopBar(), BorderLayout.NORTH);
        north.add(buildToolBar(), BorderLayout.SOUTH);
        add(north, BorderLayout.NORTH);
        buildTabs();
        buildStatusBar();
        installShortcuts();
        busSubscription = bus.subscribe(topic -> {
            if (topic == DataChangeBus.Topic.USER) {
                SwingUtilities.invokeLater(this::refreshUser);
            }
        });
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent event) {
                closeBusSubscription();
            }
        });
        refreshUser();
        setSize(1240, 800);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
    }

    private JMenuBar buildMenuBar() {
        JMenuBar menuBar = new JMenuBar();
        menuBar.setBackground(UiTheme.SURFACE);
        menuBar.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, UiTheme.BORDER));

        JMenu systemMenu = new JMenu("系统");
        systemMenu.setFont(UiTheme.font(Font.PLAIN, 13));
        systemMenu.add(UiSupport.menuItem("发布物品", "control N", this::publishNew));
        systemMenu.add(UiSupport.menuItem("刷新当前页", "F5", this::refreshCurrentTab));
        systemMenu.addSeparator();
        systemMenu.add(UiSupport.menuItem("修改密码", null,
                () -> new ChangePasswordDialog(this, context).setVisible(true)));
        systemMenu.addSeparator();
        systemMenu.add(UiSupport.menuItem("退出系统", "control Q", this::exitSystem));
        menuBar.add(systemMenu);

        JMenu viewMenu = new JMenu("视图");
        viewMenu.setFont(UiTheme.font(Font.PLAIN, 13));
        viewMenu.add(UiSupport.menuItem("物品市场", "control 1", () -> selectTab(0)));
        viewMenu.add(UiSupport.menuItem("我的物品", "control 2", () -> selectTab(1)));
        viewMenu.add(UiSupport.menuItem("我的收藏", "control 3", () -> selectTab(2)));
        viewMenu.add(UiSupport.menuItem("流转记录", "control 4", () -> selectTab(3)));
        viewMenu.add(UiSupport.menuItem("统计报表", "control 5", () -> selectTab(4)));
        viewMenu.add(UiSupport.menuItem("为你推荐", "control 6", () -> selectTab(5)));
        menuBar.add(viewMenu);

        JMenu accountMenu = new JMenu("账户");
        accountMenu.setFont(UiTheme.font(Font.PLAIN, 13));
        accountMenu.add(UiSupport.menuItem("我的信用", null,
                () -> new CreditDialog(this, context).setVisible(true)));
        accountMenu.add(UiSupport.menuItem("修改密码", null,
                () -> new ChangePasswordDialog(this, context).setVisible(true)));
        menuBar.add(accountMenu);

        if (context.getCurrentUser().isAdmin()) {
            JMenu adminMenu = new JMenu("管理");
            adminMenu.setFont(UiTheme.font(Font.PLAIN, 13));
            adminMenu.add(UiSupport.menuItem("打开管理员后台", "control M", this::openAdmin));
            menuBar.add(adminMenu);
        }

        JMenu helpMenu = new JMenu("帮助");
        helpMenu.setFont(UiTheme.font(Font.PLAIN, 13));
        helpMenu.add(UiSupport.menuItem("关于", null, this::showAbout));
        menuBar.add(helpMenu);
        return menuBar;
    }

    private JToolBar buildToolBar() {
        JToolBar toolBar = new JToolBar();
        toolBar.setFloatable(false);
        toolBar.setRollover(true);
        toolBar.setBackground(UiTheme.SURFACE);
        toolBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UiTheme.BORDER),
                BorderFactory.createEmptyBorder(6, 18, 6, 18)));

        JButton publishButton = UiSupport.primaryButton("发布物品");
        publishButton.setFocusable(false);
        publishButton.setMargin(new java.awt.Insets(4, 14, 4, 14));
        publishButton.addActionListener(event -> publishNew());
        JPanel publishHolder = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        publishHolder.setOpaque(false);
        publishHolder.add(publishButton);
        Dimension holderSize = publishHolder.getPreferredSize();
        publishHolder.setMinimumSize(holderSize);
        publishHolder.setMaximumSize(holderSize);
        toolBar.add(publishHolder);
        toolBar.addSeparator(new Dimension(12, 0));
        toolBar.add(UiSupport.toolButton("刷新", this::refreshCurrentTab));
        toolBar.addSeparator(new Dimension(18, 0));
        toolBar.add(UiSupport.toolButton("物品市场", () -> selectTab(0)));
        toolBar.add(UiSupport.toolButton("我的物品", () -> selectTab(1)));
        toolBar.add(UiSupport.toolButton("我的收藏", () -> selectTab(2)));
        toolBar.add(UiSupport.toolButton("流转记录", () -> selectTab(3)));
        toolBar.add(UiSupport.toolButton("统计报表", () -> selectTab(4)));
        toolBar.add(UiSupport.toolButton("为你推荐", () -> selectTab(5)));
        if (context.getCurrentUser().isAdmin()) {
            toolBar.addSeparator(new Dimension(18, 0));
            toolBar.add(UiSupport.toolButton("管理员后台", this::openAdmin));
        }
        return toolBar;
    }

    private JPopupMenu buildAccountMenu() {
        JPopupMenu menu = new JPopupMenu();
        JMenuItem creditItem = new JMenuItem("我的信用");
        creditItem.addActionListener(event -> new CreditDialog(this, context).setVisible(true));
        JMenuItem passwordItem = new JMenuItem("修改密码");
        passwordItem.addActionListener(event -> new ChangePasswordDialog(this, context).setVisible(true));
        JMenuItem aboutItem = new JMenuItem("关于");
        aboutItem.addActionListener(event -> showAbout());
        JMenuItem exitItem = new JMenuItem("退出系统");
        exitItem.addActionListener(event -> exitSystem());
        menu.add(creditItem);
        menu.add(passwordItem);
        menu.addSeparator();
        menu.add(aboutItem);
        menu.addSeparator();
        menu.add(exitItem);
        return menu;
    }

    private JPanel buildTopBar() {
        JPanel bar = new JPanel(new BorderLayout(18, 0));
        bar.setBackground(UiTheme.SURFACE);
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UiTheme.BORDER),
                BorderFactory.createEmptyBorder(10, 24, 10, 24)));
        bar.setPreferredSize(new Dimension(0, 64));

        JPanel brand = new JPanel();
        brand.setOpaque(false);
        brand.setLayout(new BoxLayout(brand, BoxLayout.X_AXIS));

        JLabel logo = new JLabel("低", JLabel.CENTER);
        logo.setOpaque(true);
        logo.setBackground(UiTheme.PRIMARY);
        logo.setForeground(Color.WHITE);
        logo.setFont(UiTheme.font(Font.BOLD, 18));
        logo.setPreferredSize(new Dimension(36, 36));
        logo.setMaximumSize(new Dimension(36, 36));
        logo.setMinimumSize(new Dimension(36, 36));

        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("低碳校园");
        title.setFont(UiTheme.font(Font.BOLD, 20));
        title.setForeground(UiTheme.PRIMARY_DARK);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel subtitle = new JLabel("资源循环流转系统");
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

        accountButton.setFont(UiTheme.font(Font.BOLD, 13));
        accountButton.addActionListener(event -> {
            JPopupMenu menu = buildAccountMenu();
            menu.show(accountButton, 0, accountButton.getHeight());
        });
        right.add(accountButton);
        right.add(Box.createHorizontalStrut(12));

        creditLabel.setOpaque(true);
        creditLabel.setBackground(UiTheme.PRIMARY_LIGHT);
        creditLabel.setForeground(UiTheme.PRIMARY_DARK);
        creditLabel.setFont(UiTheme.font(Font.BOLD, 12));
        creditLabel.setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 12));
        right.add(creditLabel);

        if (context.getCurrentUser().isAdmin()) {
            right.add(Box.createHorizontalStrut(14));
            JButton adminButton = UiSupport.secondaryButton("管理员后台");
            adminButton.addActionListener(event -> openAdmin());
            right.add(adminButton);
        }
        bar.add(right, BorderLayout.EAST);
        return bar;
    }

    private void buildTabs() {
        tabs.setFont(UiTheme.font(Font.BOLD, 13));
        tabs.setBackground(UiTheme.BACKGROUND);
        tabs.setBorder(BorderFactory.createEmptyBorder(8, 8, 0, 8));
        tabs.addTab("物品市场", UiSupport.page(
                "物品市场", "浏览校内闲置物品，查看详情或发起流转意向", itemListPanel));
        tabs.addTab("我的物品", UiSupport.page(
                "我的物品", "发布、编辑与维护自己上架的物品", myItemPanel));
        tabs.addTab("我的收藏", UiSupport.page(
                "我的收藏", "保存感兴趣的物品，准备随时发起流转", favoritePanel));
        tabs.addTab("流转记录", UiSupport.page(
                "流转记录", "处理收到的意向，跟进交接与评价", flowPanel));
        tabs.addTab("统计报表", UiSupport.page(
                "统计报表", "查看个人流转与低碳减排统计", statsPanel));
        tabs.addTab("为你推荐", UiSupport.page(
                "为你推荐", "按浏览、收藏与流转历史的分类、标签相似度推荐在售物品", recommendPanel));
        add(tabs, BorderLayout.CENTER);
    }

    private void buildStatusBar() {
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
        JLabel local = new JLabel("SQLite 本地数据库");
        local.setFont(UiTheme.font(Font.PLAIN, 11));
        local.setForeground(UiTheme.MUTED);
        JLabel version = new JLabel("v1.0.0");
        version.setFont(UiTheme.font(Font.PLAIN, 11));
        version.setForeground(UiTheme.MUTED);
        right.add(local);
        right.add(version);
        statusPanel.add(right, BorderLayout.EAST);
        add(statusPanel, BorderLayout.SOUTH);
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

    private void refreshUser() {
        User cached = context.getCurrentUser();
        if (cached == null) {
            return;
        }
        applyUser(cached);
        UiTask.run(this, "正在刷新账户信息…", () -> {
            context.refreshCurrentUser();
            return context.getCurrentUser();
        }, this::applyUser);
    }

    private void applyUser(User user) {
        if (user == null) {
            return;
        }
        accountButton.setText(user.getUsername() + " · " + user.getRole().getLabel());
        creditLabel.setText("信用分 " + user.getCreditScore());
    }

    private void selectTab(int index) {
        if (index >= 0 && index < tabs.getTabCount()) {
            tabs.setSelectedIndex(index);
        }
    }

    private void refreshCurrentTab() {
        switch (tabs.getSelectedIndex()) {
            case 0 -> itemListPanel.refresh();
            case 1 -> myItemPanel.refresh();
            case 2 -> favoritePanel.refresh();
            case 3 -> flowPanel.refresh();
            case 4 -> statsPanel.refresh();
            case 5 -> recommendPanel.refresh();
            default -> {
            }
        }
    }

    private void publishNew() {
        selectTab(1);
        myItemPanel.publishNew();
    }

    private void showAbout() {
        UiSupport.info(this, "低碳校园资源循环流转桌面系统\n版本 1.0.0\nJava Swing + FlatLaf + SQLite");
    }

    private void exitSystem() {
        if (UiSupport.confirm(this, "确定要退出系统吗？", "退出")) {
            closeBusSubscription();
            dispose();
            System.exit(0);
        }
    }

    private void openAdmin() {
        if (adminFrame == null) {
            adminFrame = new AdminFrame(context);
            adminFrame.setVisible(true);
        } else {
            adminFrame.setVisible(true);
            adminFrame.refresh();
        }
        adminFrame.toFront();
    }

    private void closeBusSubscription() {
        if (busSubscription == null) {
            return;
        }
        try {
            busSubscription.close();
        } catch (Exception e) {
            LogUtil.error("关闭数据变更订阅失败", e);
        }
        busSubscription = null;
    }
}

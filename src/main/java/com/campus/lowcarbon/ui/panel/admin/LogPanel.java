package com.campus.lowcarbon.ui.panel.admin;

import com.campus.lowcarbon.app.AppContext;
import com.campus.lowcarbon.exception.AppException;
import com.campus.lowcarbon.pattern.DataChangeBus;
import com.campus.lowcarbon.ui.DataChangeBinder;
import com.campus.lowcarbon.ui.UiSupport;
import com.campus.lowcarbon.ui.UiTask;
import com.campus.lowcarbon.ui.table.LogTableModel;
import com.formdev.flatlaf.FlatClientProperties;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

public class LogPanel extends JPanel {

    private final AppContext context;
    private final LogTableModel model = new LogTableModel();
    private final JTable table = new JTable(model);
    private final JTextField keywordField = new JTextField(12);
    private final JTextField userField = new JTextField(9);
    private final JTextField fromField = new JTextField(9);
    private final JTextField toField = new JTextField(9);
    private final JComboBox<Integer> limitCombo =
            new JComboBox<>(new Integer[]{100, 200, 500, 1000});
    private int reloadVersion;

    public LogPanel(AppContext context) {
        this.context = context;
        buildUi();
        reload();
        DataChangeBinder.bind(this, topic -> {
            if (topic == DataChangeBus.Topic.LOG) {
                SwingUtilities.invokeLater(this::reload);
            }
        });
    }

    private void buildUi() {
        setLayout(new BorderLayout(0, 8));
        limitCombo.setSelectedItem(200);
        keywordField.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "动作、详情或操作者");
        userField.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "用户名");
        fromField.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "yyyy-MM-dd");
        toField.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "yyyy-MM-dd");
        JPanel filter = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 8));
        filter.add(new JLabel("关键词："));
        filter.add(keywordField);
        filter.add(new JLabel("用户："));
        filter.add(userField);
        filter.add(new JLabel("日期："));
        filter.add(fromField);
        filter.add(new JLabel("—"));
        filter.add(toField);
        filter.add(new JLabel("条数："));
        filter.add(limitCombo);
        JButton searchButton = UiSupport.primaryButton("查询");
        searchButton.addActionListener(event -> reload());
        filter.add(searchButton);
        add(filter, BorderLayout.NORTH);

        table.setAutoCreateRowSorter(true);
        UiSupport.widths(table, 155, 105, 135, 110, 420, 70);
        add(UiSupport.scroll(table), BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
        JButton refreshButton = UiSupport.secondaryButton("刷新");
        refreshButton.addActionListener(event -> reload());
        actions.add(refreshButton);
        add(actions, BorderLayout.SOUTH);
    }

    public void refresh() {
        reload();
    }

    private void reload() {
        LocalDate from;
        LocalDate to;
        try {
            from = parseDate(fromField.getText(), "开始日期");
            to = parseDate(toField.getText(), "结束日期");
            if (from != null && to != null && from.isAfter(to)) {
                throw new AppException("开始日期不能晚于结束日期");
            }
        } catch (AppException e) {
            UiSupport.error(this, e.getMessage());
            return;
        }
        Integer limit = (Integer) limitCombo.getSelectedItem();
        String keyword = keywordField.getText();
        String username = userField.getText();
        LocalDate fromDate = from;
        LocalDate toDate = to;
        int version = ++reloadVersion;
        UiTask.run(this, "正在查询操作日志…",
                () -> context.getAdminService().searchLogs(keyword, username, fromDate, toDate,
                        limit == null ? 200 : limit, context.currentUserId()),
                rows -> {
                    if (version == reloadVersion) {
                        model.setRows(rows);
                    }
                });
    }

    private LocalDate parseDate(String text, String label) {
        if (text == null || text.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(text.trim());
        } catch (DateTimeParseException e) {
            throw new AppException(label + "格式应为 yyyy-MM-dd");
        }
    }
}

package com.campus.lowcarbon.ui;

import com.campus.lowcarbon.ui.table.ListTableModel;
import com.formdev.flatlaf.FlatClientProperties;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.Locale;

/**
 * 界面通用小工具：消息弹窗、表格选中行、金额格式化与统一控件样式。
 */
public final class UiSupport {

    private static final DefaultTableCellRenderer CELL_RENDERER = new AlignedRenderer();

    private UiSupport() {
    }

    public static void info(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "提示", JOptionPane.INFORMATION_MESSAGE);
    }

    public static void error(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "错误", JOptionPane.ERROR_MESSAGE);
    }

    public static boolean confirm(Component parent, String message, String title) {
        return JOptionPane.showConfirmDialog(parent, message, title,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE)
                == JOptionPane.OK_OPTION;
    }

    public static String input(Component parent, String message, String title) {
        return JOptionPane.showInputDialog(parent, message, title, JOptionPane.PLAIN_MESSAGE);
    }

    public static <T> T selected(JTable table, ListTableModel<T> model) {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            return null;
        }
        return model.getRow(table.convertRowIndexToModel(viewRow));
    }

    public static JPanel scroll(JTable table) {
        return scroll(table, "暂无数据", "调整筛选条件，或稍后刷新");
    }

    public static JPanel scroll(JTable table, String emptyTitle, String emptyHint) {
        styleTable(table);
        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.getViewport().setBackground(UiTheme.SURFACE);
        scrollPane.setBackground(UiTheme.SURFACE);
        scrollPane.setWheelScrollingEnabled(true);

        JPanel empty = emptyState(emptyTitle, emptyHint);
        JPanel stack = new JPanel(new java.awt.CardLayout());
        stack.setBackground(UiTheme.SURFACE);
        stack.add(empty, "empty");
        stack.add(scrollPane, "table");
        Runnable update = () -> ((java.awt.CardLayout) stack.getLayout())
                .show(stack, table.getRowCount() == 0 ? "empty" : "table");
        table.getModel().addTableModelListener(event -> update.run());
        update.run();
        return stack;
    }

    private static JPanel emptyState(String emptyTitle, String emptyHint) {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(UiTheme.SURFACE);
        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        JLabel title = new JLabel(emptyTitle);
        title.setFont(UiTheme.font(Font.BOLD, 15));
        title.setForeground(UiTheme.MUTED);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel hint = new JLabel(emptyHint);
        hint.setFont(UiTheme.font(Font.PLAIN, 12));
        hint.setForeground(new java.awt.Color(0x8A959C));
        hint.setAlignmentX(Component.CENTER_ALIGNMENT);
        text.add(title);
        text.add(Box.createVerticalStrut(6));
        text.add(hint);
        panel.add(text);
        return panel;
    }

    public static JPanel page(Component content) {
        JPanel page = new JPanel(new BorderLayout(0, 16));
        page.setBackground(UiTheme.BACKGROUND);
        page.setBorder(BorderFactory.createEmptyBorder(16, 24, 24, 24));
        page.add(contentCard(content), BorderLayout.CENTER);
        return page;
    }

    public static JPanel page(String title, String subtitle, Component content) {
        JPanel page = new JPanel(new BorderLayout(0, 16));
        page.setBackground(UiTheme.BACKGROUND);
        page.setBorder(BorderFactory.createEmptyBorder(16, 24, 24, 24));
        page.add(header(title, subtitle), BorderLayout.NORTH);
        page.add(contentCard(content), BorderLayout.CENTER);
        return page;
    }

    public static JPanel header(String title, String subtitle) {
        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(UiTheme.font(Font.BOLD, 20));
        titleLabel.setForeground(UiTheme.TEXT);
        header.add(titleLabel);
        if (subtitle != null && !subtitle.isBlank()) {
            header.add(Box.createVerticalStrut(4));
            JLabel subtitleLabel = new JLabel(subtitle);
            subtitleLabel.setFont(UiTheme.font(Font.PLAIN, 12));
            subtitleLabel.setForeground(UiTheme.MUTED);
            header.add(subtitleLabel);
        }
        header.add(Box.createVerticalStrut(2));
        return header;
    }

    public static JPanel contentCard(Component content) {
        JPanel card = new JPanel(new BorderLayout());
        card.setBackground(UiTheme.SURFACE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.BORDER, 1, true),
                BorderFactory.createEmptyBorder(12, 16, 12, 16)));
        card.add(content, BorderLayout.CENTER);
        return card;
    }

    public static JPanel card(Component content) {
        JPanel card = new JPanel(new BorderLayout());
        card.setBackground(UiTheme.SURFACE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.BORDER, 1, true),
                BorderFactory.createEmptyBorder(24, 28, 24, 28)));
        card.add(content, BorderLayout.CENTER);
        return card;
    }

    public static JButton primaryButton(String text) {
        return styledButton(text,
                "background: #2E7D32; foreground: #FFFFFF; hoverBackground: #276B2B; "
                        + "pressedBackground: #1B5E20; borderWidth: 0; focusWidth: 0; arc: 8;");
    }

    public static JButton secondaryButton(String text) {
        return styledButton(text,
                "background: #FFFFFF; foreground: #1F2937; borderColor: #849185; "
                        + "hoverBackground: #F0F6F0; pressedBackground: #E2EEE2; "
                        + "focusWidth: 0; arc: 8;");
    }

    public static JButton dangerButton(String text) {
        return styledButton(text,
                "background: #C62828; foreground: #FFFFFF; hoverBackground: #A91F1F; "
                        + "pressedBackground: #8E1A1A; borderWidth: 0; focusWidth: 0; arc: 8;");
    }

    public static JButton textButton(String text) {
        return styledButton(text,
                "background: null; foreground: #2E7D32; hoverBackground: #E8F5E9; "
                        + "pressedBackground: #D7EBD8; borderWidth: 0; focusWidth: 0; arc: 8;");
    }

    public static JButton ghostButton(String text) {
        return styledButton(text,
                "background: null; foreground: #1F2937; hoverBackground: #F0F6F0; "
                        + "pressedBackground: #E2EEE2; borderWidth: 0; focusWidth: 0; arc: 8;");
    }

    public static JButton navButton(String text) {
        return styledButton(text,
                "background: null; foreground: #5B6770; hoverBackground: #F0F6F0; "
                        + "selectedBackground: #E8F5E9; selectedForeground: #1B5E20; "
                        + "borderWidth: 0; focusWidth: 0; arc: 8;");
    }

    public static JMenuItem menuItem(String text, String accelerator, Runnable action) {
        JMenuItem item = new JMenuItem(text);
        item.setFont(UiTheme.font(Font.PLAIN, 13));
        if (accelerator != null && !accelerator.isBlank()) {
            item.setAccelerator(KeyStroke.getKeyStroke(accelerator));
        }
        item.addActionListener(event -> action.run());
        return item;
    }

    public static JButton toolButton(String text, Runnable action) {
        JButton button = ghostButton(text);
        button.setFocusable(false);
        button.setMargin(new Insets(4, 12, 4, 12));
        button.addActionListener(event -> action.run());
        return button;
    }

    public static String money(double value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }

    public static void onDoubleClick(JTable table, Runnable action) {
        table.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent event) {
                if (event.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(event)) {
                    action.run();
                }
            }
        });
    }

    public static void widths(JTable table, int... widths) {
        for (int i = 0; i < widths.length && i < table.getColumnModel().getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
    }

    private static JButton styledButton(String text, String style) {
        JButton button = new JButton(text);
        button.setFont(UiTheme.font(Font.BOLD, 13));
        button.putClientProperty(FlatClientProperties.STYLE, style);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }

    private static void styleTable(JTable table) {
        if (Boolean.TRUE.equals(table.getClientProperty("lowcarbon.styled"))) {
            return;
        }
        table.putClientProperty("lowcarbon.styled", Boolean.TRUE);
        table.setRowHeight(40);
        table.setRowMargin(0);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setGridColor(UiTheme.GRID);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setSelectionBackground(UiTheme.PRIMARY_LIGHT);
        table.setSelectionForeground(UiTheme.TEXT);
        table.setFont(UiTheme.font(Font.PLAIN, 13));
        table.setFillsViewportHeight(true);
        table.setDefaultRenderer(Object.class, CELL_RENDERER);
        table.setDefaultRenderer(Number.class, CELL_RENDERER);
        table.setDefaultRenderer(Double.class, CELL_RENDERER);
        table.setDefaultRenderer(Float.class, CELL_RENDERER);
        JTableHeader header = table.getTableHeader();
        header.setFont(UiTheme.font(Font.BOLD, 13));
        header.setForeground(new java.awt.Color(0x374151));
        header.setPreferredSize(new Dimension(0, 40));
        header.setReorderingAllowed(false);
    }

    private static int alignmentFor(String columnName) {
        if (columnName == null) {
            return SwingConstants.LEFT;
        }
        return columnName.contains("价格") || columnName.contains("金额")
                || columnName.contains("数量") || columnName.contains("数")
                || columnName.contains("信用") || columnName.contains("评分")
                || columnName.contains("积分") || columnName.contains("次数")
                || columnName.contains("系数") || columnName.contains("减排")
                ? SwingConstants.RIGHT : SwingConstants.LEFT;
    }

    private static final class AlignedRenderer extends DefaultTableCellRenderer {

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                                                       boolean isSelected, boolean hasFocus,
                                                       int row, int column) {
            String columnName = table.getColumnName(column);
            super.getTableCellRendererComponent(table, displayValue(columnName, value),
                    isSelected, hasFocus, row, column);
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
            setHorizontalAlignment(alignmentFor(columnName));
            return this;
        }

        private Object displayValue(String columnName, Object value) {
            if (value instanceof Double || value instanceof Float) {
                if (columnName.contains("价格") || columnName.contains("系数")
                        || columnName.contains("减排")) {
                    return String.format(Locale.ROOT, "%.2f", ((Number) value).doubleValue());
                }
            }
            if (columnName.contains("评分") && value instanceof Number number) {
                return number + " 分";
            }
            return value;
        }
    }
}

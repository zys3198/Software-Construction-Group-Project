package com.campus.lowcarbon.ui;

import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.FlatLightLaf;

import javax.swing.UIManager;
import javax.swing.plaf.ColorUIResource;
import javax.swing.plaf.FontUIResource;
import javax.swing.plaf.InsetsUIResource;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 界面主题：FlatLaf 浅色外观、低碳绿色语义色与统一控件尺寸。
 */
public final class UiTheme {

    public static final Color PRIMARY = new Color(0x2E7D32);
    public static final Color PRIMARY_DARK = new Color(0x1B5E20);
    public static final Color PRIMARY_HOVER = new Color(0x276B2B);
    public static final Color PRIMARY_LIGHT = new Color(0xE8F5E9);
    public static final Color BACKGROUND = new Color(0xF5F7F5);
    public static final Color SURFACE = Color.WHITE;
    public static final Color ROW_ALT = new Color(0xFAFBFA);
    public static final Color TEXT = new Color(0x1F2937);
    public static final Color MUTED = new Color(0x5B6770);
    public static final Color BORDER = new Color(0xE3E8E3);
    public static final Color CONTROL_BORDER = new Color(0x849185);
    public static final Color GRID = new Color(0xEEF2EE);
    public static final Color DANGER = new Color(0xC62828);
    public static final Color DANGER_HOVER = new Color(0xA91F1F);
    public static final Color WARNING = new Color(0xB45309);

    private static final int BASE_SIZE = 13;
    private static String fontFamily = Font.DIALOG;

    private UiTheme() {
    }

    public static void install() {
        fontFamily = chooseFontFamily();
        Map<String, String> extras = new HashMap<>();
        extras.put("@accentColor", "#2E7D32");
        extras.put("@background", "#F5F7F5");
        FlatLaf.setGlobalExtraDefaults(extras);
        FlatLightLaf.setup();
        UIManager.put("defaultFont", new FontUIResource(font(Font.PLAIN, BASE_SIZE)));
        applyColors();
        applyComponentDefaults();
    }

    public static Font font(int style, int size) {
        return new Font(fontFamily, style, size);
    }

    private static void applyColors() {
        UIManager.put("Component.accentColor", new ColorUIResource(PRIMARY));
        UIManager.put("Component.borderColor", new ColorUIResource(CONTROL_BORDER));
        UIManager.put("Component.disabledBorderColor", new ColorUIResource(BORDER));
        UIManager.put("Component.focusColor", new ColorUIResource(PRIMARY));
        UIManager.put("Component.foreground", new ColorUIResource(TEXT));
        UIManager.put("Panel.background", new ColorUIResource(SURFACE));
        UIManager.put("Label.foreground", new ColorUIResource(TEXT));
        UIManager.put("Label.disabledForeground", new ColorUIResource(MUTED));
        UIManager.put("Button.foreground", new ColorUIResource(TEXT));
        UIManager.put("Button.default.background", new ColorUIResource(PRIMARY));
        UIManager.put("Button.default.foreground", new ColorUIResource(Color.WHITE));
        UIManager.put("Button.default.borderColor", new ColorUIResource(PRIMARY_DARK));
        UIManager.put("Button.default.hoverBackground", new ColorUIResource(PRIMARY_HOVER));
        UIManager.put("Button.default.pressedBackground", new ColorUIResource(PRIMARY_DARK));
        UIManager.put("Viewport.background", new ColorUIResource(SURFACE));
        UIManager.put("ScrollPane.background", new ColorUIResource(SURFACE));
        UIManager.put("Table.background", new ColorUIResource(SURFACE));
        UIManager.put("Table.foreground", new ColorUIResource(TEXT));
        UIManager.put("Table.selectionBackground", new ColorUIResource(PRIMARY_LIGHT));
        UIManager.put("Table.selectionForeground", new ColorUIResource(TEXT));
        UIManager.put("Table.selectionInactiveBackground", new ColorUIResource(PRIMARY_LIGHT));
        UIManager.put("Table.selectionInactiveForeground", new ColorUIResource(TEXT));
        UIManager.put("TableHeader.background", new ColorUIResource(new Color(0xF7F9F7)));
        UIManager.put("TableHeader.foreground", new ColorUIResource(new Color(0x374151)));
        UIManager.put("TableHeader.separatorColor", new ColorUIResource(BORDER));
        UIManager.put("TabbedPane.background", new ColorUIResource(BACKGROUND));
        UIManager.put("TabbedPane.foreground", new ColorUIResource(MUTED));
        UIManager.put("TabbedPane.selectedBackground", new ColorUIResource(SURFACE));
        UIManager.put("TabbedPane.selectedForeground", new ColorUIResource(PRIMARY_DARK));
        UIManager.put("TabbedPane.hoverColor", new ColorUIResource(PRIMARY_LIGHT));
        UIManager.put("TabbedPane.focusColor", new ColorUIResource(PRIMARY_LIGHT));
        UIManager.put("TabbedPane.underlineColor", new ColorUIResource(PRIMARY));
        UIManager.put("TabbedPane.tabSeparatorColor", new ColorUIResource(BORDER));
        UIManager.put("TabbedPane.contentSeparatorColor", new ColorUIResource(BORDER));
        UIManager.put("MenuBar.background", new ColorUIResource(SURFACE));
        UIManager.put("MenuBar.borderColor", new ColorUIResource(BORDER));
        UIManager.put("Menu.background", new ColorUIResource(SURFACE));
        UIManager.put("Menu.foreground", new ColorUIResource(TEXT));
        UIManager.put("Menu.selectionBackground", new ColorUIResource(PRIMARY_LIGHT));
        UIManager.put("Menu.selectionForeground", new ColorUIResource(PRIMARY_DARK));
        UIManager.put("MenuItem.background", new ColorUIResource(SURFACE));
        UIManager.put("MenuItem.foreground", new ColorUIResource(TEXT));
        UIManager.put("MenuItem.selectionBackground", new ColorUIResource(PRIMARY_LIGHT));
        UIManager.put("MenuItem.selectionForeground", new ColorUIResource(PRIMARY_DARK));
        UIManager.put("PopupMenu.borderColor", new ColorUIResource(BORDER));
        UIManager.put("ToolTip.background", new ColorUIResource(TEXT));
        UIManager.put("ToolTip.foreground", new ColorUIResource(SURFACE));
        UIManager.put("OptionPane.background", new ColorUIResource(BACKGROUND));
        UIManager.put("OptionPane.messageForeground", new ColorUIResource(TEXT));
        UIManager.put("ScrollBar.track", new ColorUIResource(BACKGROUND));
        UIManager.put("ScrollBar.thumb", new ColorUIResource(new Color(0xC9D5CA)));
        UIManager.put("ScrollBar.hoverThumbColor", new ColorUIResource(new Color(0x9FB3A1)));
    }

    private static void applyComponentDefaults() {
        UIManager.put("Component.arc", 8);
        UIManager.put("Button.arc", 8);
        UIManager.put("TextComponent.arc", 8);
        UIManager.put("CheckBox.arc", 4);
        UIManager.put("ProgressBar.arc", 999);
        UIManager.put("Component.focusWidth", 1);
        UIManager.put("Component.arrowType", "chevron");
        UIManager.put("Button.margin", new InsetsUIResource(6, 16, 6, 16));
        UIManager.put("Button.font", new FontUIResource(font(Font.BOLD, BASE_SIZE)));
        UIManager.put("Table.font", new FontUIResource(font(Font.PLAIN, BASE_SIZE)));
        UIManager.put("Table.rowHeight", 40);
        UIManager.put("Table.showHorizontalLines", Boolean.TRUE);
        UIManager.put("Table.showVerticalLines", Boolean.FALSE);
        UIManager.put("Table.gridColor", new ColorUIResource(GRID));
        UIManager.put("Table.alternateRowColor", new ColorUIResource(ROW_ALT));
        UIManager.put("Table.intercellSpacing", new Dimension(0, 1));
        UIManager.put("Table.selectionArc", 8);
        UIManager.put("TableHeader.font", new FontUIResource(font(Font.BOLD, BASE_SIZE)));
        UIManager.put("TableHeader.height", 40);
        UIManager.put("Tree.rowHeight", 28);
        UIManager.put("Tree.font", new FontUIResource(font(Font.PLAIN, BASE_SIZE)));
        UIManager.put("TabbedPane.font", new FontUIResource(font(Font.BOLD, BASE_SIZE)));
        UIManager.put("TabbedPane.tabHeight", 40);
        UIManager.put("TabbedPane.tabSelectionHeight", 2);
        UIManager.put("TabbedPane.showTabSeparators", Boolean.TRUE);
        UIManager.put("TabbedPane.tabInsets", new InsetsUIResource(6, 16, 6, 16));
        UIManager.put("TabbedPane.tabAreaInsets", new InsetsUIResource(0, 0, 0, 0));
        UIManager.put("TabbedPane.contentBorderInsets", new InsetsUIResource(0, 0, 0, 0));
        UIManager.put("ScrollBar.width", 12);
        UIManager.put("ScrollBar.thumbArc", 999);
        UIManager.put("ScrollBar.showButtons", Boolean.FALSE);
        UIManager.put("OptionPane.messageFont", new FontUIResource(font(Font.PLAIN, BASE_SIZE)));
        UIManager.put("OptionPane.buttonFont", new FontUIResource(font(Font.PLAIN, BASE_SIZE)));
    }

    private static String chooseFontFamily() {
        String[] candidates = {
                "Microsoft YaHei UI", "Microsoft YaHei", "微软雅黑",
                "PingFang SC", "Noto Sans CJK SC", "Source Han Sans SC", "SimHei"
        };
        List<String> installed = List.of(
                GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames());
        for (String candidate : candidates) {
            if (installed.contains(candidate)) {
                return candidate;
            }
        }
        return Font.DIALOG;
    }
}

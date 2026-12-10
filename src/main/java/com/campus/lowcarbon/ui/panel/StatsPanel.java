package com.campus.lowcarbon.ui.panel;

import com.campus.lowcarbon.app.AppContext;
import com.campus.lowcarbon.exception.AppException;
import com.campus.lowcarbon.model.entity.StatsRow;
import com.campus.lowcarbon.pattern.DataChangeBus;
import com.campus.lowcarbon.ui.DataChangeBinder;
import com.campus.lowcarbon.ui.UiSupport;
import com.campus.lowcarbon.ui.UiTask;
import com.campus.lowcarbon.ui.UiTheme;
import com.campus.lowcarbon.ui.table.StatsTableModel;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class StatsPanel extends JPanel {

    private final AppContext context;
    private final boolean platform;
    private final StatsTableModel model = new StatsTableModel();
    private final JTable table = new JTable(model);
    private final JButton exportButton = UiSupport.primaryButton("导出 CSV");
    private List<StatsRow> currentRows = new ArrayList<>();
    private int reloadVersion;

    public StatsPanel(AppContext context, boolean platform) {
        this.context = context;
        this.platform = platform;
        buildUi();
        reload();
        DataChangeBinder.bind(this, topic -> {
            if (topic == DataChangeBus.Topic.ITEM || topic == DataChangeBus.Topic.FLOW
                    || topic == DataChangeBus.Topic.CATEGORY) {
                SwingUtilities.invokeLater(this::reload);
            }
        });
    }

    private void buildUi() {
        setLayout(new BorderLayout(0, 8));
        JLabel note = new JLabel("统计口径：个人统计的成交数只计本人作为卖方完成的流转，全平台统计计全部已完成流转；收藏数为本人收藏总数；减排量 = 成交数 × 分类低碳系数。");
        note.setFont(UiTheme.font(Font.PLAIN, 12));
        note.setForeground(UiTheme.MUTED);
        note.setBorder(BorderFactory.createEmptyBorder(0, 0, 4, 0));
        add(note, BorderLayout.NORTH);

        table.setAutoCreateRowSorter(true);
        UiSupport.widths(table, 100, 140, 80, 80, 80, 80, 80, 120, 165);
        add(UiSupport.scroll(table), BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
        JButton refreshButton = UiSupport.secondaryButton("刷新");
        refreshButton.addActionListener(event -> reload());
        exportButton.addActionListener(event -> exportCsv());
        actions.add(refreshButton);
        actions.add(exportButton);
        add(actions, BorderLayout.SOUTH);
    }

    public void refresh() {
        reload();
    }

    private void reload() {
        int version = ++reloadVersion;
        UiTask.run(this, platform ? "正在刷新全平台统计…" : "正在刷新个人统计…",
                () -> platform
                        ? context.getStatsService().platform(context.currentUserId())
                        : context.getStatsService().personal(context.currentUserId()),
                rows -> {
                    if (version != reloadVersion) {
                        return;
                    }
                    currentRows = rows;
                    model.setRows(rows);
                });
    }

    private void exportCsv() {
        if (currentRows.isEmpty()) {
            UiSupport.info(this, "当前没有可导出的统计数据。");
            return;
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("导出统计报表");
        String timestamp = LocalDateTime.now()
                .format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        chooser.setSelectedFile(new File("统计报表_" + timestamp + ".csv"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        Path chosen = chooser.getSelectedFile().toPath();
        Path target = chosen;
        if (!chosen.toString().toLowerCase(java.util.Locale.ROOT).endsWith(".csv")) {
            target = Path.of(chosen + ".csv");
        }
        if (Files.exists(target)) {
            boolean overwrite = UiSupport.confirm(this,
                    "文件已存在，是否覆盖？\n" + target.toAbsolutePath(), "导出统计报表");
            if (!overwrite) {
                return;
            }
        }
        Path exportTarget = target;
        List<StatsRow> rows = List.copyOf(currentRows);
        exportButton.setEnabled(false);
        UiTask.runVoid(this, "正在导出 CSV…",
                () -> context.getStatsService().exportCsv(rows, exportTarget),
                () -> UiSupport.info(this, "导出成功：\n" + exportTarget.toAbsolutePath()),
                null,
                () -> exportButton.setEnabled(true));
    }
}

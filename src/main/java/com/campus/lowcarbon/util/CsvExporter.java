package com.campus.lowcarbon.util;

import com.campus.lowcarbon.model.entity.StatsRow;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Locale;

/**
 * 报表导出。UTF-8 BOM 保证 Excel 直接打开不乱码。
 */
public final class CsvExporter {

    private static final String HEADER =
            "统计范围,分类,发布数,成交数,收藏数,售卖数,交换数,估算减排量(kg CO2e),生成时间";

    private CsvExporter() {
    }

    public static void exportStats(List<StatsRow> rows, Path target) throws IOException {
        Path destination = target.toAbsolutePath().normalize();
        Path parent = destination.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Path temp = destination.resolveSibling(destination.getFileName() + ".tmp");
        try {
            try (BufferedWriter writer = Files.newBufferedWriter(temp, StandardCharsets.UTF_8)) {
                writer.write('\uFEFF');
                writer.write(HEADER);
                writer.newLine();
                for (StatsRow row : rows) {
                    writer.write(escape(row.scope()));
                    writer.write(',');
                    writer.write(escape(row.category()));
                    writer.write(',');
                    writer.write(Long.toString(row.publishCount()));
                    writer.write(',');
                    writer.write(Long.toString(row.completedCount()));
                    writer.write(',');
                    writer.write(Long.toString(row.favoriteCount()));
                    writer.write(',');
                    writer.write(Long.toString(row.sellCount()));
                    writer.write(',');
                    writer.write(Long.toString(row.exchangeCount()));
                    writer.write(',');
                    writer.write(String.format(Locale.ROOT, "%.2f", row.co2()));
                    writer.write(',');
                    writer.write(escape(row.generatedAt()));
                    writer.newLine();
                }
            }
            Files.move(temp, destination, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            try {
                Files.deleteIfExists(temp);
            } catch (IOException ignored) {
                // 保留原始失败原因，临时文件留给下次清理
            }
            throw e;
        }
    }

    private static String escape(String value) {
        if (value == null) {
            return "";
        }
        String guarded = value;
        if (!value.isEmpty() && "=+-@\t\r".indexOf(value.charAt(0)) >= 0) {
            guarded = "'" + value;
        }
        if (guarded.indexOf(',') >= 0 || guarded.indexOf('"') >= 0
                || guarded.indexOf('\n') >= 0 || guarded.indexOf('\r') >= 0) {
            return "\"" + guarded.replace("\"", "\"\"") + "\"";
        }
        return guarded;
    }
}

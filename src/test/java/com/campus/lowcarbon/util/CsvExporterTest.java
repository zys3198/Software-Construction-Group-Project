package com.campus.lowcarbon.util;

import com.campus.lowcarbon.model.entity.StatsRow;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CsvExporterTest {

    @TempDir
    Path tempDir;

    @Test
    void writesBomHeaderAndEscapesFields() throws Exception {
        Path target = tempDir.resolve("nested/report.csv");
        List<StatsRow> rows = List.of(
                new StatsRow("个人统计", "教材,书籍", 3, 2, 1, 1, 1, 5.0, "2026-12-09 20:00:00"),
                new StatsRow("个人统计", "带\"引号\"\n分类", 0, 0, 0, 0, 0, 0.0, null));
        CsvExporter.exportStats(rows, target);

        byte[] bytes = Files.readAllBytes(target);
        assertEquals(0xEF, bytes[0] & 0xFF);
        assertEquals(0xBB, bytes[1] & 0xFF);
        assertEquals(0xBF, bytes[2] & 0xFF);

        String text = Files.readString(target, StandardCharsets.UTF_8).substring(1);
        assertTrue(text.startsWith("统计范围,分类,发布数,成交数,收藏数,售卖数,交换数"));
        assertTrue(text.contains("\"教材,书籍\""));
        assertTrue(text.contains("\"带\"\"引号\"\"\n分类\""));
        assertTrue(text.contains("5.00"));
        assertTrue(text.contains("0.00"));
        assertTrue(text.endsWith("," + System.lineSeparator()) || text.endsWith(","));
    }

    @Test
    void guardsFormulaPrefixAndReplacesTargetAtomically() throws Exception {
        Path target = tempDir.resolve("guarded.csv");
        Files.writeString(target, "旧内容", StandardCharsets.UTF_8);
        List<StatsRow> rows = List.of(
                new StatsRow("=1+1", "-2+3", 0, 0, 0, 0, 0, 0.0, "@SUM(A1)"));
        CsvExporter.exportStats(rows, target);

        String text = Files.readString(target, StandardCharsets.UTF_8).substring(1);
        assertTrue(text.contains("'=1+1,'-2+3,"));
        assertTrue(text.contains(",'@SUM(A1)"));
        assertTrue(Files.notExists(tempDir.resolve("guarded.csv.tmp")));
    }

    @Test
    void nullTextFieldsBecomeEmptyColumns() throws Exception {
        Path target = tempDir.resolve("null.csv");
        StatsRow row = new StatsRow(null, null, 0, 0, 0, 0, 0, 1.235, null);
        CsvExporter.exportStats(List.of(row), target);
        String text = Files.readString(target, StandardCharsets.UTF_8).substring(1);
        assertTrue(text.contains(",,"));
        assertTrue(text.contains("1.24"));
    }
}

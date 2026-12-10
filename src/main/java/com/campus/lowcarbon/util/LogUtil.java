package com.campus.lowcarbon.util;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.logging.FileHandler;
import java.util.logging.Formatter;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

/**
 * 应用日志：UTF-8，按天分文件，单日按大小滚动，保留最近 7 天。
 */
public final class LogUtil {

    private static final Logger LOGGER = Logger.getLogger("com.campus.lowcarbon");
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final String FILE_PREFIX = "app-";
    private static final String FILE_SUFFIX = "-%g.log";
    private static final int RETENTION_DAYS = 7;
    private static boolean configured;

    private LogUtil() {
    }

    public static synchronized void configure(Path logDir, String level) {
        if (configured) {
            return;
        }
        try {
            Files.createDirectories(logDir);
            DailyFileHandler handler = new DailyFileHandler(
                    logDir, 1_000_000, 5, RETENTION_DAYS);
            handler.setEncoding("UTF-8");
            handler.setFormatter(new PlainFormatter());
            LOGGER.addHandler(handler);
            LOGGER.setLevel(Level.parse(level == null ? "INFO" : level));
            configured = true;
        } catch (IOException e) {
            LOGGER.warning("初始化文件日志失败，仅输出到控制台：" + e.getMessage());
        }
    }

    public static void info(String message) {
        LOGGER.info(message);
    }

    public static void warn(String message) {
        LOGGER.warning(message);
    }

    public static void error(String message, Throwable throwable) {
        if (throwable == null) {
            LOGGER.severe(message);
        } else {
            LOGGER.log(Level.SEVERE, message, throwable);
        }
    }

    /**
     * 按天打开新的 FileHandler，跨天时切换文件；单日达到大小上限后由 FileHandler 生成 %g 序号文件。
     */
    private static final class DailyFileHandler extends Handler {

        private final Path logDir;
        private final int limit;
        private final int count;
        private final int retentionDays;
        private FileHandler delegate;
        private LocalDate currentDay;

        private DailyFileHandler(Path logDir, int limit, int count, int retentionDays) {
            this.logDir = logDir;
            this.limit = limit;
            this.count = count;
            this.retentionDays = retentionDays;
        }

        @Override
        public synchronized void publish(LogRecord record) {
            try {
                rotateIfNeeded();
                delegate.publish(record);
            } catch (IOException e) {
                System.err.println("写入文件日志失败：" + e.getMessage());
            }
        }

        private void rotateIfNeeded() throws IOException {
            LocalDate today = LocalDate.now();
            if (today.equals(currentDay) && delegate != null) {
                return;
            }
            if (delegate != null) {
                delegate.close();
            }
            String pattern = FILE_PREFIX + today.format(DAY) + FILE_SUFFIX;
            delegate = new FileHandler(logDir.resolve(pattern).toString(), limit, count, true);
            delegate.setEncoding("UTF-8");
            delegate.setFormatter(getFormatter());
            currentDay = today;
            cleanup(today);
        }

        private void cleanup(LocalDate today) {
            LocalDate oldest = today.minusDays(retentionDays - 1L);
            try (DirectoryStream<Path> stream =
                         Files.newDirectoryStream(logDir, FILE_PREFIX + "*.log")) {
                for (Path file : stream) {
                    LocalDate day = dayOf(file);
                    if (day != null && day.isBefore(oldest)) {
                        Files.deleteIfExists(file);
                    }
                }
            } catch (IOException e) {
                System.err.println("清理过期日志失败：" + e.getMessage());
            }
        }

        private LocalDate dayOf(Path file) {
            Path fileName = file.getFileName();
            String name = fileName == null ? "" : fileName.toString();
            int start = FILE_PREFIX.length();
            if (name.length() < start + 10) {
                return null;
            }
            try {
                return LocalDate.parse(name.substring(start, start + 10), DAY);
            } catch (DateTimeParseException e) {
                return null;
            }
        }

        @Override
        public synchronized void flush() {
            if (delegate != null) {
                delegate.flush();
            }
        }

        @Override
        public synchronized void close() {
            if (delegate != null) {
                delegate.close();
                delegate = null;
                currentDay = null;
            }
        }
    }

    private static final class PlainFormatter extends Formatter {
        @Override
        public String format(LogRecord record) {
            StringBuilder builder = new StringBuilder();
            builder.append(LocalDateTime.now().format(TIME))
                    .append(" [").append(record.getLevel().getName()).append("] ")
                    .append(record.getMessage())
                    .append(System.lineSeparator());
            Throwable thrown = record.getThrown();
            if (thrown != null) {
                builder.append(thrown).append(System.lineSeparator());
                for (StackTraceElement element : thrown.getStackTrace()) {
                    builder.append("    at ").append(element).append(System.lineSeparator());
                }
            }
            return builder.toString();
        }
    }
}

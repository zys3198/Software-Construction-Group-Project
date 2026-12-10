package com.campus.lowcarbon.config;

import com.campus.lowcarbon.util.AppHome;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * 全局配置单例：默认值 -> 应用目录下 config.properties 覆盖。
 */
public final class ConfigManager {

    private static final ConfigManager INSTANCE = new ConfigManager();

    private final Path appHome;
    private final Properties properties = new Properties();

    private ConfigManager() {
        this.appHome = AppHome.resolve();
        properties.setProperty("app.version", "1.0.0");
        properties.setProperty("db.path", "data/lowcarbon.db");
        properties.setProperty("log.dir", "logs");
        properties.setProperty("log.level", "INFO");
        properties.setProperty("image.dir", "data/images");
        properties.setProperty("admin.default.username", "admin");
        properties.setProperty("admin.default.password", "Admin123456");
        properties.setProperty("credit.min", "0");
        properties.setProperty("credit.max", "100");
        properties.setProperty("credit.recent.window", "10");
        properties.setProperty("credit.threshold.excellent", "4.5");
        properties.setProperty("credit.threshold.good", "4.0");
        properties.setProperty("credit.threshold.fair", "3.0");
        properties.setProperty("credit.threshold.poor", "2.0");
        properties.setProperty("credit.delta.excellent", "5");
        properties.setProperty("credit.delta.good", "2");
        properties.setProperty("credit.delta.fair", "0");
        properties.setProperty("credit.delta.poor", "-3");
        properties.setProperty("credit.delta.bad", "-5");
        properties.setProperty("ui.font", "Microsoft YaHei");
        loadExternalConfig();
    }

    public static ConfigManager getInstance() {
        return INSTANCE;
    }

    private void loadExternalConfig() {
        Path file = appHome.resolve("config.properties");
        if (!Files.isRegularFile(file)) {
            return;
        }
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            properties.load(reader);
        } catch (IOException e) {
            throw new IllegalStateException("读取配置文件失败：" + file, e);
        }
    }

    public Path appHome() {
        return appHome;
    }

    public Path configFile() {
        return appHome.resolve("config.properties");
    }

    public String get(String key) {
        return properties.getProperty(key);
    }

    public String get(String key, String defaultValue) {
        return properties.getProperty(key, defaultValue);
    }

    public int getInt(String key, int defaultValue) {
        String value = properties.getProperty(key);
        return value == null ? defaultValue : Integer.parseInt(value.trim());
    }

    public double getDouble(String key, double defaultValue) {
        String value = properties.getProperty(key);
        return value == null ? defaultValue : Double.parseDouble(value.trim());
    }

    public Path dbPath() {
        return resolve(properties.getProperty("db.path"));
    }

    public Path logDir() {
        return resolve(properties.getProperty("log.dir"));
    }

    public Path imageDir() {
        return resolve(properties.getProperty("image.dir"));
    }

    public String adminUsername() {
        return properties.getProperty("admin.default.username");
    }

    public String adminPassword() {
        return properties.getProperty("admin.default.password");
    }

    private Path resolve(String value) {
        Path path = Path.of(value);
        return path.isAbsolute() ? path.normalize() : appHome.resolve(path).normalize();
    }
}

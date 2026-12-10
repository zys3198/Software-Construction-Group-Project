package com.campus.lowcarbon.util;

import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * 解析应用数据根目录。
 * 双击 Jar 运行时取 Jar 所在目录；IDE 运行时取当前工作目录。
 * 可用 -Dlowcarbon.home=... 覆盖。
 */
public final class AppHome {

    private AppHome() {
    }

    public static Path resolve() {
        String override = System.getProperty("lowcarbon.home");
        if (override != null && !override.isBlank()) {
            return Paths.get(override).toAbsolutePath().normalize();
        }
        try {
            Path location = Paths.get(AppHome.class.getProtectionDomain()
                    .getCodeSource().getLocation().toURI());
            if (java.nio.file.Files.isRegularFile(location)) {
                Path parent = location.getParent();
                if (parent != null) {
                    return parent.toAbsolutePath().normalize();
                }
            }
        } catch (Exception ignored) {
            // 取不到代码位置时退回工作目录
        }
        return Paths.get("").toAbsolutePath().normalize();
    }
}

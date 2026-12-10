package com.campus.lowcarbon.util;

import com.campus.lowcarbon.exception.AppException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

public final class FileUtil {

    private static final long MAX_IMAGE_SIZE = 2L * 1024 * 1024;
    private static final Set<String> IMAGE_EXTENSIONS =
            Set.of("jpg", "jpeg", "png", "gif", "bmp");

    private FileUtil() {
    }

    /**
     * 把用户选择的图片复制到应用图片目录，返回可存库的相对文件名。
     */
    public static String copyImage(Path source, Path imageDir) {
        if (source == null || !Files.isRegularFile(source)) {
            throw new AppException("选择的图片不存在");
        }
        try {
            long size = Files.size(source);
            if (size > MAX_IMAGE_SIZE) {
                throw new AppException("图片不能超过 2MB");
            }
            Path fileName = source.getFileName();
            String name = fileName == null ? "" : fileName.toString();
            int dot = name.lastIndexOf('.');
            String extension = dot < 0 ? "" : name.substring(dot + 1).toLowerCase(Locale.ROOT);
            if (!IMAGE_EXTENSIONS.contains(extension)) {
                throw new AppException("仅支持 jpg、jpeg、png、gif、bmp 格式的图片");
            }
            Files.createDirectories(imageDir);
            String targetName = UUID.randomUUID().toString().replace("-", "")
                    + "." + extension;
            Files.copy(source, imageDir.resolve(targetName), StandardCopyOption.REPLACE_EXISTING);
            return targetName;
        } catch (IOException e) {
            throw new AppException("保存图片失败：" + e.getMessage(), e);
        }
    }

    public static Path resolveImage(Path imageDir, String relativePath) {
        if (relativePath == null || relativePath.isBlank()) {
            return null;
        }
        Path base = imageDir.toAbsolutePath().normalize();
        Path path = base.resolve(relativePath).normalize();
        if (!path.startsWith(base)) {
            return null;
        }
        return Files.isRegularFile(path) ? path : null;
    }

    public static void copyFile(Path source, Path target) {
        try {
            Path parent = target.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new AppException("复制文件失败：" + e.getMessage(), e);
        }
    }
}

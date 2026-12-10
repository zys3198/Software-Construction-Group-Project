package com.campus.lowcarbon.util;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class FileUtilTest {

    @TempDir
    Path tempDir;

    @Test
    void resolveImageStaysInsideImageDirectory() throws Exception {
        Path images = tempDir.resolve("images");
        Files.createDirectories(images);
        Path inside = images.resolve("photo.png");
        Files.writeString(inside, "x");
        Path outside = tempDir.resolve("outside.png");
        Files.writeString(outside, "x");

        assertNull(FileUtil.resolveImage(images, null));
        assertNull(FileUtil.resolveImage(images, " "));
        assertEquals(inside.toAbsolutePath().normalize(),
                FileUtil.resolveImage(images, "photo.png"));
        assertNull(FileUtil.resolveImage(images, "../outside.png"));
        assertNull(FileUtil.resolveImage(images, outside.toString()));
        assertNull(FileUtil.resolveImage(images, "missing.png"));
    }
}

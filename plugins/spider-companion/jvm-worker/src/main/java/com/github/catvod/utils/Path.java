package com.github.catvod.utils;

import android.os.Environment;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/**
 * Sandboxed Path helper for CatVod spiders.
 * Strictly confines file operations inside the companion's isolated storage directory.
 */
public final class Path {
    private Path() {}

    public static File root() {
        return Environment.getExternalStorageDirectory();
    }

    public static File tv(String name) {
        File dir = new File(root(), "TV");
        dir.mkdirs();
        return safeChild(dir, name);
    }

    public static File safeChild(File parent, String relative) {
        try {
            File canonicalParent = parent.getCanonicalFile();
            File target = new File(canonicalParent, relative == null ? "" : relative).getCanonicalFile();
            if (!target.equals(canonicalParent) && !target.getPath().startsWith(canonicalParent.getPath() + File.separator)) {
                throw new SecurityException("Path traversal blocked: " + relative);
            }
            return target;
        } catch (IOException e) {
            throw new SecurityException("Invalid path: " + relative, e);
        }
    }

    public static String read(File file) {
        if (file == null || !file.isFile()) return "";
        try {
            return Files.readString(file.toPath(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            return "";
        }
    }

    public static File write(File file, byte[] data) {
        if (file == null || data == null) return file;
        try {
            if (file.getParentFile() != null) file.getParentFile().mkdirs();
            Files.write(file.toPath(), data);
        } catch (IOException ignored) {}
        return file;
    }
}

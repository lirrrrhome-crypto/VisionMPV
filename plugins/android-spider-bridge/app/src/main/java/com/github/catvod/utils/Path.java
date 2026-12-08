package com.github.catvod.utils;

import android.content.Context;
import com.github.catvod.Init;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

/** Sandboxed file helper strictly confined inside the plugin's private filesDir. */
public final class Path {
    private Path() {}

    public static File root() {
        Context ctx = Init.get();
        File base = ctx != null ? new File(ctx.getFilesDir(), "spider_storage") : new File(System.getProperty("java.io.tmpdir"), "vision_bridge");
        base.mkdirs();
        return base;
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
        try (FileInputStream in = new FileInputStream(file);
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) >= 0) out.write(buf, 0, n);
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            return "";
        }
    }

    public static File write(File file, byte[] data) {
        if (file == null || data == null) return file;
        try {
            if (file.getParentFile() != null) file.getParentFile().mkdirs();
            try (FileOutputStream out = new FileOutputStream(file)) {
                out.write(data);
            }
        } catch (IOException ignored) {}
        return file;
    }
}

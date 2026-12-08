package com.visionmpv.companion;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Preflight inspector for TVBox spider JAR files.
 * Detects whether a JAR contains Dalvik DEX bytecode, standard JVM classes,
 * or Android native .so libraries / armored shell markers that cannot run on
 * a pure desktop JVM without Android ART.
 */
public final class JarInspector {
    public record Report(
            String format,
            int dexCount,
            int classCount,
            boolean hasNativeSo,
            List<String> nativeLibs,
            boolean likelyArmored,
            boolean compatible,
            String warning,
            List<String> discoveredSpiders
    ) {
        public Map<String, Object> toMap() {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("format", format);
            m.put("dexCount", dexCount);
            m.put("classCount", classCount);
            m.put("hasNativeSo", hasNativeSo);
            m.put("nativeLibs", nativeLibs);
            m.put("likelyArmored", likelyArmored);
            m.put("compatible", compatible);
            m.put("warning", warning);
            m.put("discoveredSpiders", discoveredSpiders);
            return m;
        }
    }

    private JarInspector() {}

    public static Report inspect(File jarFile) throws IOException {
        if (jarFile == null || !jarFile.isFile()) {
            throw new IOException("JAR file does not exist: " + jarFile);
        }
        int dexCount = 0;
        int classCount = 0;
        List<String> nativeLibs = new ArrayList<>();
        List<String> spiders = new ArrayList<>();
        boolean armoredMarker = false;

        try (ZipFile zip = new ZipFile(jarFile)) {
            Enumeration<? extends ZipEntry> entries = zip.entries();
            while (entries.hasMoreElements()) {
                ZipEntry e = entries.nextElement();
                if (e.isDirectory()) continue;
                String name = e.getName();
                String lower = name.toLowerCase(Locale.ROOT);

                if (lower.endsWith(".dex") && !lower.contains("/")) {
                    dexCount++;
                } else if (lower.endsWith(".class")) {
                    classCount++;
                    if (name.startsWith("com/github/catvod/spider/") && !name.contains("$")) {
                        String simple = name.substring("com/github/catvod/spider/".length(), name.length() - ".class".length());
                        if (!simple.equals("Init") && !simple.equals("Proxy") && !simple.contains("/")) {
                            spiders.add("csp_" + simple);
                        }
                    }
                } else if (lower.endsWith(".so")) {
                    nativeLibs.add(name);
                }

                if (lower.contains("libguard") || lower.contains("shell.so")
                        || lower.contains("libdex") || lower.contains("libjiagu")
                        || lower.contains("libfish")) {
                    armoredMarker = true;
                }
            }
        }

        boolean hasNativeSo = !nativeLibs.isEmpty();
        String format;
        if (dexCount > 0 && classCount > 0) format = "hybrid";
        else if (dexCount > 0) format = "dex";
        else if (classCount > 0) format = "jvm";
        else format = "unknown";

        boolean compatible = (dexCount > 0 || classCount > 0) && !hasNativeSo && !armoredMarker;
        String warning = "";
        if (format.equals("unknown")) {
            warning = "压缩包中未检测到 classes.dex 或 .class 字节码，无法作为 Spider JAR 加载。";
        } else if (hasNativeSo || armoredMarker) {
            warning = "检测到安卓原生 .so 加固库（" + String.join(", ", nativeLibs)
                    + "）。PC 端纯 DEX 伴随引擎不做逆向脱壳与 ARM 模拟，该闭源硬壳源建议改用 Android 独立插件（开启局域网共享）或更换公开 .js/.py 源。";
        }

        return new Report(format, dexCount, classCount, hasNativeSo, nativeLibs, armoredMarker, compatible, warning, spiders);
    }
}

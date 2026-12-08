package com.visionmpv.companion;

import com.googlecode.d2j.dex.Dex2jar;
import com.googlecode.d2j.reader.BaseDexFileReader;
import com.googlecode.d2j.reader.MultiDexFileReader;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Converts Android Dalvik DEX spider JARs into standard JVM .jar files at runtime
 * using Apache-2.0 dex2jar, caching the converted output by SHA-256 on disk.
 */
public final class DexConverter {
    private final File cacheDir;
    private final Map<String, Object> locks = new ConcurrentHashMap<>();

    public DexConverter(File cacheDir) {
        this.cacheDir = cacheDir;
        this.cacheDir.mkdirs();
    }

    public File ensureJvmJar(File sourceJar, JarInspector.Report report) throws IOException {
        if ("jvm".equals(report.format())) {
            return sourceJar;
        }
        if (!"dex".equals(report.format()) && !"hybrid".equals(report.format())) {
            throw new IOException("Unsupported JAR format: " + report.format());
        }

        String hash = sha256File(sourceJar);
        File cached = new File(cacheDir, hash + ".jvm.jar");
        if (cached.isFile() && cached.length() > 0) {
            return cached;
        }

        Object lock = locks.computeIfAbsent(hash, k -> new Object());
        synchronized (lock) {
            if (cached.isFile() && cached.length() > 0) {
                return cached;
            }
            Path tmp = new File(cacheDir, hash + ".converting.jar").toPath();
            Files.deleteIfExists(tmp);
            try {
                byte[] bytes = Files.readAllBytes(sourceJar.toPath());
                BaseDexFileReader reader = MultiDexFileReader.open(bytes);
                Dex2jar.from(reader)
                        .computeFrames(true)
                        .skipExceptions(true)
                        .topoLogicalSort(true)
                        .reUseReg(false)
                        .withExceptionHandler(new com.googlecode.d2j.dex.DexExceptionHandler() {
                            @Override
                            public void handleFileException(Exception e) {
                                System.err.println("[dex2jar] file exception: " + e.getMessage());
                            }

                            @Override
                            public void handleMethodTranslateException(
                                    com.googlecode.d2j.Method method,
                                    com.googlecode.d2j.node.DexMethodNode methodNode,
                                    org.objectweb.asm.MethodVisitor mv,
                                    Exception e
                            ) {
                                System.err.println("[dex2jar] method skipped " + method + ": " + e.getMessage());
                            }
                        })
                        .to(tmp);
                Files.move(tmp, cached.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                return cached;
            } catch (Exception e) {
                Files.deleteIfExists(tmp);
                throw new IOException("dex2jar 转换失败（可能包含反编译混淆或硬加固壳）: " + e.getMessage(), e);
            }
        }
    }

    public static String sha256File(File file) throws IOException {
        try (FileInputStream in = new FileInputStream(file)) {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] buf = new byte[65536];
            int n;
            while ((n = in.read(buf)) > 0) {
                md.update(buf, 0, n);
            }
            byte[] digest = md.digest();
            StringBuilder sb = new StringBuilder(digest.length * 2);
            for (byte b : digest) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (IOException e) {
            throw e;
        } catch (Exception e) {
            throw new IOException(e);
        }
    }
}

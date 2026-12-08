package com.visionmpv.companion;

import android.app.Application;
import android.content.Context;
import com.github.catvod.Init;
import com.github.catvod.crawler.Spider;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Method;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Loads converted pure-DEX/JVM spider JARs in isolated URLClassLoaders and
 * dispatches CatVod Spider contract calls with bounded timeouts.
 */
public final class SpiderHost implements AutoCloseable {
    private static final long DEFAULT_TIMEOUT_MS = 15_000L;

    private final Application appContext;
    private final DexConverter converter;
    private final Map<String, LoadedJar> jars = new ConcurrentHashMap<>();
    private final Map<String, Spider> spiders = new ConcurrentHashMap<>();
    private final ExecutorService executor = Executors.newCachedThreadPool(r -> {
        Thread t = new Thread(r, "vision-spider-exec");
        t.setDaemon(true);
        return t;
    });

    private record LoadedJar(File sourceJar, File jvmJar, URLClassLoader classLoader, JarInspector.Report report) {}

    public SpiderHost(File dataDir) {
        File ctxDir = new File(dataDir, "android_context");
        ctxDir.mkdirs();
        android.os.Environment.setSandboxRoot(new File(dataDir, "android_storage"));
        this.appContext = new Application(new Context(ctxDir));
        Init.set(this.appContext);
        this.converter = new DexConverter(new File(dataDir, "dex_cache"));
    }

    public JarInspector.Report inspectJar(File jarFile) throws IOException {
        JarInspector.Report rawReport = JarInspector.inspect(jarFile);
        if (!rawReport.compatible()) {
            return rawReport;
        }
        File jvmJar = converter.ensureJvmJar(jarFile, rawReport);
        JarInspector.Report converted = JarInspector.inspect(jvmJar);
        return new JarInspector.Report(
                rawReport.format(),
                rawReport.dexCount(),
                converted.classCount(),
                rawReport.hasNativeSo(),
                rawReport.nativeLibs(),
                rawReport.likelyArmored(),
                true,
                rawReport.warning(),
                converted.discoveredSpiders()
        );
    }

    private LoadedJar getOrLoadJar(File sourceJar) throws Exception {
        String key = sourceJar.getCanonicalPath();
        LoadedJar existing = jars.get(key);
        if (existing != null) return existing;

        synchronized (this) {
            existing = jars.get(key);
            if (existing != null) return existing;

            JarInspector.Report report = JarInspector.inspect(sourceJar);
            if (!report.compatible()) {
                throw new IllegalStateException(report.warning().isEmpty() ? "Incompatible JAR" : report.warning());
            }
            File jvmJar = converter.ensureJvmJar(sourceJar, report);
            JarInspector.Report convertedReport = JarInspector.inspect(jvmJar);
            URLClassLoader cl = new SpiderClassLoader(
                    new URL[]{jvmJar.toURI().toURL()},
                    SpiderHost.class.getClassLoader()
            );
            invokeOptionalGlobalInit(cl);
            LoadedJar loaded = new LoadedJar(sourceJar, jvmJar, cl, convertedReport);
            jars.put(key, loaded);
            return loaded;
        }
    }

    private void invokeOptionalGlobalInit(ClassLoader cl) {
        try {
            Class<?> initClass = cl.loadClass("com.github.catvod.spider.Init");
            try {
                Method m = initClass.getMethod("init", Context.class);
                m.invoke(null, appContext);
            } catch (NoSuchMethodException ignored) {
                // Optional
            }
        } catch (ClassNotFoundException ignored) {
            // Many valid spider JARs have no global Init class
        } catch (Throwable e) {
            System.err.println("[SpiderHost] optional Init.init warning: " + e.getMessage());
        }
    }

    private Spider getOrCreateSpider(String siteKey, String api, String ext, File jarFile) throws Exception {
        String cacheKey = jarFile.getCanonicalPath() + "::" + siteKey + "::" + api + "::" + (ext == null ? "" : ext);
        Spider existing = spiders.get(cacheKey);
        if (existing != null) return existing;

        synchronized (this) {
            existing = spiders.get(cacheKey);
            if (existing != null) return existing;

            LoadedJar loaded = getOrLoadJar(jarFile);
            String className = api.startsWith("csp_")
                    ? "com.github.catvod.spider." + api.substring(4)
                    : api;
            Class<?> clz = loaded.classLoader().loadClass(className);
            Object instance = clz.getDeclaredConstructor().newInstance();
            if (!(instance instanceof Spider spider)) {
                throw new IllegalStateException("Class does not extend com.github.catvod.crawler.Spider: " + className);
            }
            spider.siteKey = siteKey;
            spider.init(appContext, ext == null ? "" : ext);
            spiders.put(cacheKey, spider);
            return spider;
        }
    }

    public Object invoke(
            String siteKey,
            String api,
            String ext,
            File jarFile,
            String method,
            Map<String, Object> args,
            long timeoutMs
    ) throws Exception {
        long limit = timeoutMs > 0 ? timeoutMs : DEFAULT_TIMEOUT_MS;
        return runWithTimeout(() -> {
            Spider spider = getOrCreateSpider(siteKey, api, ext, jarFile);
            return switch (method) {
                case "home" -> {
                    boolean filter = Boolean.TRUE.equals(args.get("filter"));
                    String home = spider.homeContent(filter);
                    String homeVideo = "";
                    try {
                        homeVideo = spider.homeVideoContent();
                    } catch (Throwable ignored) {}
                    Map<String, Object> res = new LinkedHashMap<>();
                    res.put("home", home == null ? "" : home);
                    res.put("homeVideo", homeVideo == null ? "" : homeVideo);
                    yield res;
                }
                case "category" -> {
                    String tid = str(args.get("tid"));
                    String pg = strOrDefault(args.get("pg"), "1");
                    boolean filter = Boolean.TRUE.equals(args.get("filter"));
                    HashMap<String, String> extend = toStringHashMap(args.get("extend"));
                    yield spider.categoryContent(tid, pg, filter, extend);
                }
                case "detail" -> {
                    List<String> ids = toStringList(args.get("ids"));
                    yield spider.detailContent(ids);
                }
                case "search" -> {
                    String key = str(args.get("key"));
                    boolean quick = Boolean.TRUE.equals(args.get("quick"));
                    String pg = strOrDefault(args.get("pg"), "1");
                    yield spider.searchContent(key, quick, pg);
                }
                case "player" -> {
                    String flag = str(args.get("flag"));
                    String id = str(args.get("id"));
                    List<String> vipFlags = toStringList(args.get("vipFlags"));
                    yield spider.playerContent(flag, id, vipFlags);
                }
                case "proxy" -> {
                    Map<String, String> params = toStringHashMap(args.get("params"));
                    Object[] arr = spider.proxy(params);
                    if (arr == null || arr.length < 3) yield null;
                    Map<String, Object> out = new LinkedHashMap<>();
                    out.put("status", arr[0] instanceof Number n ? n.intValue() : 200);
                    out.put("contentType", String.valueOf(arr[1]));
                    if (arr[2] instanceof java.io.InputStream is) {
                        out.put("bodyBase64", java.util.Base64.getEncoder().encodeToString(is.readAllBytes()));
                    } else if (arr[2] instanceof byte[] bytes) {
                        out.put("bodyBase64", java.util.Base64.getEncoder().encodeToString(bytes));
                    } else {
                        out.put("bodyText", String.valueOf(arr[2]));
                    }
                    yield out;
                }
                default -> throw new IllegalArgumentException("Unsupported spider method: " + method);
            };
        }, limit);
    }

    private <T> T runWithTimeout(Callable<T> task, long timeoutMs) throws Exception {
        Future<T> future = executor.submit(task);
        try {
            return future.get(timeoutMs, TimeUnit.MILLISECONDS);
        } catch (TimeoutException e) {
            future.cancel(true);
            throw new IOException("Spider call timed out after " + timeoutMs + "ms");
        } catch (java.util.concurrent.ExecutionException e) {
            Throwable cause = e.getCause();
            if (cause instanceof Exception ex) throw ex;
            throw new IOException(String.valueOf(cause), cause);
        }
    }

    private static String str(Object v) { return v == null ? "" : String.valueOf(v); }
    private static String strOrDefault(Object v, String def) {
        String s = str(v);
        return s.isEmpty() ? def : s;
    }

    private static HashMap<String, String> toStringHashMap(Object raw) {
        HashMap<String, String> map = new HashMap<>();
        if (raw instanceof Map<?, ?> m) {
            for (Map.Entry<?, ?> e : m.entrySet()) {
                if (e.getKey() != null && e.getValue() != null) {
                    map.put(String.valueOf(e.getKey()), String.valueOf(e.getValue()));
                }
            }
        }
        return map;
    }

    private static List<String> toStringList(Object raw) {
        if (raw instanceof List<?> list) {
            return list.stream().filter(x -> x != null).map(String::valueOf).toList();
        }
        if (raw instanceof String s && !s.isEmpty()) {
            return List.of(s.split(","));
        }
        return List.of();
    }

    @Override
    public synchronized void close() {
        for (Spider s : spiders.values()) {
            try { s.destroy(); } catch (Throwable ignored) {}
        }
        spiders.clear();
        for (LoadedJar lj : jars.values()) {
            try { lj.classLoader().close(); } catch (Throwable ignored) {}
        }
        jars.clear();
        executor.shutdownNow();
    }

    /**
     * Child-first for spider classes inside the JAR; parent-first for JDK, Android stubs,
     * and the host CatVod Spider contract so every spider binds cleanly to our base classes.
     */
    private static final class SpiderClassLoader extends URLClassLoader {
        SpiderClassLoader(URL[] urls, ClassLoader parent) {
            super(urls, parent);
        }

        @Override
        protected synchronized Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
            Class<?> c = findLoadedClass(name);
            if (c != null) {
                if (resolve) resolveClass(c);
                return c;
            }
            if (isParentFirst(name)) {
                return super.loadClass(name, resolve);
            }
            try {
                c = findClass(name);
                if (resolve) resolveClass(c);
                return c;
            } catch (ClassNotFoundException ignored) {
                return super.loadClass(name, resolve);
            }
        }

        private static boolean isParentFirst(String name) {
            return name.startsWith("java.")
                    || name.startsWith("javax.")
                    || name.startsWith("jdk.")
                    || name.startsWith("sun.")
                    || name.startsWith("android.")
                    || name.startsWith("org.json.")
                    || name.startsWith("org.jsoup.")
                    || name.startsWith("com.google.gson.")
                    || name.startsWith("okhttp3.")
                    || name.startsWith("okio.")
                    || name.startsWith("com.github.catvod.crawler.")
                    || name.equals("com.github.catvod.Init")
                    || name.equals("com.github.catvod.Proxy")
                    || name.startsWith("com.visionmpv.");
        }
    }
}

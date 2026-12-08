package android.content;

import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.res.AssetManager;
import android.content.res.Resources;

import java.io.File;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class Context {
    public static final int MODE_PRIVATE = 0;

    private final File rootDir;
    private final File filesDir;
    private final File cacheDir;
    private final File prefsDir;
    private final File dbDir;
    private final AssetManager assetManager;
    private final Resources resources;
    private final PackageManager packageManager = new PackageManager();
    private final Map<String, SharedPreferences> prefsCache = new ConcurrentHashMap<>();

    public Context(File rootDir) {
        this.rootDir = rootDir != null ? rootDir : new File(System.getProperty("java.io.tmpdir"), "vision_companion_ctx");
        this.filesDir = new File(this.rootDir, "files");
        this.cacheDir = new File(this.rootDir, "cache");
        this.prefsDir = new File(this.rootDir, "prefs");
        this.dbDir = new File(this.rootDir, "databases");
        File assetsDir = new File(this.rootDir, "assets");
        this.filesDir.mkdirs();
        this.cacheDir.mkdirs();
        this.prefsDir.mkdirs();
        this.dbDir.mkdirs();
        assetsDir.mkdirs();
        this.assetManager = new AssetManager(assetsDir);
        this.resources = new Resources(this.assetManager);
    }

    public Context getApplicationContext() { return this; }
    public String getPackageName() { return "com.visionmpv.companion"; }
    public File getFilesDir() { filesDir.mkdirs(); return filesDir; }
    public File getCacheDir() { cacheDir.mkdirs(); return cacheDir; }
    public File getExternalCacheDir() { return getCacheDir(); }
    public File getExternalFilesDir(String type) {
        File d = (type == null || type.isEmpty()) ? filesDir : new File(filesDir, type);
        d.mkdirs();
        return d;
    }
    public File getDatabasePath(String name) {
        dbDir.mkdirs();
        String safe = name == null ? "default.db" : name.replaceAll("[^A-Za-z0-9._-]", "_");
        return new File(dbDir, safe);
    }
    public AssetManager getAssets() { return assetManager; }
    public Resources getResources() { return resources; }
    public PackageManager getPackageManager() { return packageManager; }
    public ApplicationInfo getApplicationInfo() {
        ApplicationInfo info = new ApplicationInfo();
        info.dataDir = rootDir.getAbsolutePath();
        return info;
    }

    public SharedPreferences getSharedPreferences(String name, int mode) {
        String safe = (name == null || name.isEmpty() ? "default" : name).replaceAll("[^A-Za-z0-9._-]", "_");
        return prefsCache.computeIfAbsent(safe, k -> new FileSharedPreferences(new File(prefsDir, k + ".json")));
    }

    public Object getSystemService(String name) { return null; }
    public String getString(int resId) { return ""; }
}

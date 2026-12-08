package android.content;

import java.io.File;

public class ContextWrapper extends Context {
    private Context base;

    public ContextWrapper(Context base) {
        super(base != null ? base.getFilesDir().getParentFile() : null);
        this.base = base;
    }

    public Context getBaseContext() { return base != null ? base : this; }
    protected void attachBaseContext(Context base) { this.base = base; }
    @Override public Context getApplicationContext() { return base != null ? base.getApplicationContext() : this; }
    @Override public File getFilesDir() { return base != null ? base.getFilesDir() : super.getFilesDir(); }
    @Override public File getCacheDir() { return base != null ? base.getCacheDir() : super.getCacheDir(); }
    @Override public SharedPreferences getSharedPreferences(String name, int mode) {
        return base != null ? base.getSharedPreferences(name, mode) : super.getSharedPreferences(name, mode);
    }
}

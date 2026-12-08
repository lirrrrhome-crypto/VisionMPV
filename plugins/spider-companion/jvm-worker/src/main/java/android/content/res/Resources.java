package android.content.res;

import android.util.DisplayMetrics;

public class Resources {
    private final AssetManager assets;
    private final DisplayMetrics metrics = new DisplayMetrics();

    public Resources(AssetManager assets) {
        this.assets = assets;
    }

    public AssetManager getAssets() { return assets; }
    public DisplayMetrics getDisplayMetrics() { return metrics; }
    public String getString(int id) { return ""; }
}

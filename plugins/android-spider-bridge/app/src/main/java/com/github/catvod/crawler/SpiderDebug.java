package com.github.catvod.crawler;

import android.util.Log;

public final class SpiderDebug {
    private SpiderDebug() {}
    public static void log(String msg) { if (msg != null) Log.d("SpiderDebug", msg); }
    public static void log(Throwable e) { if (e != null) Log.w("SpiderDebug", e); }
    public static void log(String tag, String msg) { Log.d("SpiderDebug/" + tag, String.valueOf(msg)); }
}

package com.github.catvod.crawler;

public final class SpiderDebug {
    private SpiderDebug() {}

    public static void log(String msg) {
        if (msg != null) System.err.println("[SpiderDebug] " + msg);
    }

    public static void log(Throwable e) {
        if (e != null) {
            System.err.println("[SpiderDebug] " + e);
            e.printStackTrace(System.err);
        }
    }

    public static void log(String tag, String msg) {
        System.err.println("[SpiderDebug/" + tag + "] " + msg);
    }
}

package com.github.catvod.utils;

import android.content.Context;
import android.content.SharedPreferences;
import com.github.catvod.Init;

public final class Prefers {
    private Prefers() {}

    private static SharedPreferences prefs() {
        Context ctx = Init.get();
        if (ctx == null) throw new IllegalStateException("Init context not initialized");
        return ctx.getSharedPreferences("catvod_prefers", Context.MODE_PRIVATE);
    }

    public static String getString(String key, String def) {
        return prefs().getString(key, def);
    }

    public static String getString(String key) {
        return getString(key, "");
    }

    public static void put(String key, String value) {
        prefs().edit().putString(key, value).apply();
    }

    public static void put(String key, int value) {
        prefs().edit().putInt(key, value).apply();
    }

    public static void put(String key, boolean value) {
        prefs().edit().putBoolean(key, value).apply();
    }

    public static int getInt(String key, int def) {
        return prefs().getInt(key, def);
    }

    public static boolean getBoolean(String key, boolean def) {
        return prefs().getBoolean(key, def);
    }
}

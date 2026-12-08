package com.github.catvod;

import android.app.Application;
import android.content.Context;

public final class Init {
    private static volatile Application app;
    private static volatile Context ctx;

    private Init() {}

    public static void set(Context context) {
        if (context == null) return;
        ctx = context.getApplicationContext();
        if (ctx instanceof Application a) {
            app = a;
        }
    }

    public static Application context() { return app; }
    public static Context get() { return ctx != null ? ctx : app; }
}

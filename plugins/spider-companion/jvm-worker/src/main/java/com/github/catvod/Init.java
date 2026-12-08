package com.github.catvod;

import android.app.Application;
import android.content.Context;

public final class Init {
    private static volatile Application app;
    private static volatile Context ctx;

    private Init() {}

    public static void set(Context context) {
        ctx = context;
        if (context instanceof Application a) {
            app = a;
        } else if (context != null) {
            app = new Application(context);
        }
    }

    public static Application context() {
        return app;
    }

    public static Context get() {
        return ctx != null ? ctx : app;
    }
}

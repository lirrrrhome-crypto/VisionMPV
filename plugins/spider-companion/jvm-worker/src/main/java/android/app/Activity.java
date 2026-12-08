package android.app;

import android.content.Context;
import android.content.ContextWrapper;

public class Activity extends ContextWrapper {
    public Activity() { super(null); }
    public Activity(Context base) { super(base); }
    public void runOnUiThread(Runnable action) {
        if (action != null) action.run();
    }
    public boolean isFinishing() { return false; }
    public boolean isDestroyed() { return false; }
}

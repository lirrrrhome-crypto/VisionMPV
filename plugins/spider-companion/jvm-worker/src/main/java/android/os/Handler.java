package android.os;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class Handler {
    private static final ScheduledExecutorService EXEC = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "vision-android-handler");
        t.setDaemon(true);
        return t;
    });

    private final Looper looper;

    public Handler() { this(Looper.getMainLooper()); }
    public Handler(Looper looper) { this.looper = looper == null ? Looper.getMainLooper() : looper; }

    public Looper getLooper() { return looper; }

    public boolean post(Runnable r) {
        if (r == null) return false;
        EXEC.execute(r);
        return true;
    }

    public boolean postDelayed(Runnable r, long delayMillis) {
        if (r == null) return false;
        EXEC.schedule(r, Math.max(0, delayMillis), TimeUnit.MILLISECONDS);
        return true;
    }

    public void handleMessage(Message msg) {}

    public boolean sendMessage(Message msg) {
        if (msg == null) return false;
        EXEC.execute(() -> handleMessage(msg));
        return true;
    }

    public boolean sendEmptyMessage(int what) {
        Message m = Message.obtain();
        m.what = what;
        return sendMessage(m);
    }

    public void removeCallbacksAndMessages(Object token) {}
}

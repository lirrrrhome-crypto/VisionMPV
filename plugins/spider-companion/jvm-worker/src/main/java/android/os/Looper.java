package android.os;

public final class Looper {
    private static final Looper MAIN = new Looper();
    private static final ThreadLocal<Looper> LOCAL = new ThreadLocal<>();

    public static Looper getMainLooper() { return MAIN; }
    public static Looper myLooper() {
        Looper l = LOCAL.get();
        return l != null ? l : MAIN;
    }
    public static void prepare() { LOCAL.set(new Looper()); }
    public static void loop() {}
    public void quit() {}
    public void quitSafely() {}
}

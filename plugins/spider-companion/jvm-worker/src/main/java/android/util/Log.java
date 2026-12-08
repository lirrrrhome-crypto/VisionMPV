package android.util;

import java.io.PrintWriter;
import java.io.StringWriter;

public final class Log {
    public static final int VERBOSE = 2;
    public static final int DEBUG = 3;
    public static final int INFO = 4;
    public static final int WARN = 5;
    public static final int ERROR = 6;
    public static final int ASSERT = 7;

    private Log() {}

    private static int emit(String level, String tag, String msg, Throwable tr) {
        StringBuilder sb = new StringBuilder();
        sb.append("[android.Log/").append(level).append("] ");
        if (tag != null) sb.append(tag).append(": ");
        if (msg != null) sb.append(msg);
        if (tr != null) {
            sb.append('\n').append(getStackTraceString(tr));
        }
        System.err.println(sb);
        return sb.length();
    }

    public static int v(String tag, String msg) { return emit("V", tag, msg, null); }
    public static int v(String tag, String msg, Throwable tr) { return emit("V", tag, msg, tr); }
    public static int d(String tag, String msg) { return emit("D", tag, msg, null); }
    public static int d(String tag, String msg, Throwable tr) { return emit("D", tag, msg, tr); }
    public static int i(String tag, String msg) { return emit("I", tag, msg, null); }
    public static int i(String tag, String msg, Throwable tr) { return emit("I", tag, msg, tr); }
    public static int w(String tag, String msg) { return emit("W", tag, msg, null); }
    public static int w(String tag, String msg, Throwable tr) { return emit("W", tag, msg, tr); }
    public static int w(String tag, Throwable tr) { return emit("W", tag, "", tr); }
    public static int e(String tag, String msg) { return emit("E", tag, msg, null); }
    public static int e(String tag, String msg, Throwable tr) { return emit("E", tag, msg, tr); }
    public static int wtf(String tag, String msg) { return emit("WTF", tag, msg, null); }
    public static int wtf(String tag, Throwable tr) { return emit("WTF", tag, "", tr); }
    public static int wtf(String tag, String msg, Throwable tr) { return emit("WTF", tag, msg, tr); }

    public static String getStackTraceString(Throwable tr) {
        if (tr == null) return "";
        StringWriter sw = new StringWriter();
        tr.printStackTrace(new PrintWriter(sw));
        return sw.toString();
    }
}

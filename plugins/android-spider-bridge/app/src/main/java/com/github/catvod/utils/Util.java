package com.github.catvod.utils;

import android.util.Base64;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

public final class Util {
    public static final String CHROME =
            "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36";

    private Util() {}

    public static String base64(String s) {
        if (s == null) return "";
        return Base64.encodeToString(s.getBytes(StandardCharsets.UTF_8), Base64.NO_WRAP);
    }

    public static byte[] hex2byte(String hex) {
        if (hex == null) return new byte[0];
        String s = hex.trim();
        int len = s.length();
        byte[] data = new byte[len / 2];
        for (int i = 0; i + 1 < len; i += 2) {
            data[i / 2] = (byte) ((Character.digit(s.charAt(i), 16) << 4) + Character.digit(s.charAt(i + 1), 16));
        }
        return data;
    }

    public static boolean isVideoFormat(String url) {
        if (url == null) return false;
        String lower = url.toLowerCase(Locale.ROOT);
        return lower.contains(".m3u8") || lower.contains(".mp4") || lower.contains(".mkv")
                || lower.contains(".flv") || lower.contains(".webm") || lower.contains(".mpd");
    }

    public static String substring(String text) { return text == null ? "" : text.trim(); }
}

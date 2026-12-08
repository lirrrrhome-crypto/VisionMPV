package android.util;

import java.nio.charset.StandardCharsets;

public final class Base64 {
    public static final int DEFAULT = 0;
    public static final int NO_PADDING = 1;
    public static final int NO_WRAP = 2;
    public static final int CRLF = 4;
    public static final int URL_SAFE = 8;
    public static final int NO_CLOSE = 16;

    private Base64() {}

    public static byte[] decode(String str, int flags) {
        if (str == null) return new byte[0];
        return decode(str.getBytes(StandardCharsets.UTF_8), flags);
    }

    public static byte[] decode(byte[] input, int flags) {
        if (input == null || input.length == 0) return new byte[0];
        String cleaned = new String(input, StandardCharsets.ISO_8859_1)
                .replaceAll("\\s+", "");
        if ((flags & URL_SAFE) != 0) {
            return java.util.Base64.getUrlDecoder().decode(cleaned);
        }
        // Tolerate URL-safe chars when callers mix flags
        String normalized = cleaned.replace('-', '+').replace('_', '/');
        int mod = normalized.length() % 4;
        if (mod > 0) {
            normalized = normalized + "====".substring(mod);
        }
        return java.util.Base64.getDecoder().decode(normalized);
    }

    public static byte[] encode(byte[] input, int flags) {
        if (input == null) return new byte[0];
        java.util.Base64.Encoder encoder = (flags & URL_SAFE) != 0
                ? java.util.Base64.getUrlEncoder()
                : ((flags & NO_WRAP) == 0 && (flags & CRLF) != 0
                    ? java.util.Base64.getMimeEncoder(76, new byte[]{'\r', '\n'})
                    : java.util.Base64.getEncoder());
        if ((flags & NO_PADDING) != 0) {
            encoder = encoder.withoutPadding();
        }
        return encoder.encode(input);
    }

    public static String encodeToString(byte[] input, int flags) {
        return new String(encode(input, flags), StandardCharsets.US_ASCII);
    }
}

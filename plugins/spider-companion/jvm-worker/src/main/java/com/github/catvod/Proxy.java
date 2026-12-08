package com.github.catvod;

public final class Proxy {
    private static volatile String baseUrl = "http://127.0.0.1:17900/proxy";

    private Proxy() {}

    public static void setBaseUrl(String url) {
        if (url != null && !url.isBlank()) baseUrl = url;
    }

    public static String getUrl() {
        return baseUrl;
    }

    public static String getUrl(boolean local) {
        return baseUrl;
    }
}

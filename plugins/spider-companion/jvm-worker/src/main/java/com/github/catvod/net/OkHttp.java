package com.github.catvod.net;

import com.visionmpv.companion.SafeHttp;
import okhttp3.Dns;
import okhttp3.FormBody;
import okhttp3.Headers;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.ResponseBody;

import java.io.IOException;
import java.util.Map;

/**
 * Clean-room OkHttp helper compatible with CatVod Spider jars.
 * Every outbound request routes through SafeHttp (SSRF-hardened DNS).
 */
public final class OkHttp {
    private static final MediaType JSON_TYPE = MediaType.parse("application/json; charset=utf-8");

    private OkHttp() {}

    public static OkHttpClient client() {
        return SafeHttp.client();
    }

    public static Dns dns() {
        return SafeHttp.safeDns();
    }

    public static String string(String url) {
        return string(url, null);
    }

    public static String string(String url, Map<String, String> headers) {
        return get(url, null, headers).getBody();
    }

    public static String string(String url, Map<String, String> params, Map<String, String> headers) {
        return get(url, params, headers).getBody();
    }

    public static byte[] bytes(String url, Map<String, String> headers) {
        Request.Builder rb = new Request.Builder().url(url).get();
        applyHeaders(rb, headers);
        try (Response resp = client().newCall(rb.build()).execute()) {
            ResponseBody body = resp.body();
            return body != null ? body.bytes() : new byte[0];
        } catch (IOException e) {
            return new byte[0];
        }
    }

    public static OkResult get(String url, Map<String, String> params, Map<String, String> headers) {
        String finalUrl = appendParams(url, params);
        Request.Builder rb = new Request.Builder().url(finalUrl).get();
        applyHeaders(rb, headers);
        return execute(rb.build());
    }

    public static String post(String url, Map<String, String> params) {
        return post(url, params, null).getBody();
    }

    public static OkResult post(String url, Map<String, String> params, Map<String, String> headers) {
        FormBody.Builder fb = new FormBody.Builder();
        if (params != null) {
            for (Map.Entry<String, String> e : params.entrySet()) {
                if (e.getKey() != null && e.getValue() != null) {
                    fb.add(e.getKey(), e.getValue());
                }
            }
        }
        Request.Builder rb = new Request.Builder().url(url).post(fb.build());
        applyHeaders(rb, headers);
        return execute(rb.build());
    }

    public static String post(String url, String json) {
        return post(url, json, null).getBody();
    }

    public static OkResult post(String url, String json, Map<String, String> headers) {
        RequestBody body = RequestBody.create(json == null ? "" : json, JSON_TYPE);
        Request.Builder rb = new Request.Builder().url(url).post(body);
        applyHeaders(rb, headers);
        return execute(rb.build());
    }

    private static OkResult execute(Request req) {
        try (Response resp = client().newCall(req).execute()) {
            ResponseBody body = resp.body();
            String text = body != null ? body.string() : "";
            return new OkResult(resp.code(), text, resp.headers().toMultimap());
        } catch (IOException e) {
            return new OkResult(0, "", null);
        }
    }

    private static void applyHeaders(Request.Builder rb, Map<String, String> headers) {
        if (headers == null || headers.isEmpty()) return;
        Headers.Builder hb = new Headers.Builder();
        for (Map.Entry<String, String> e : headers.entrySet()) {
            if (e.getKey() != null && e.getValue() != null) {
                hb.add(e.getKey(), e.getValue());
            }
        }
        rb.headers(hb.build());
    }

    private static String appendParams(String url, Map<String, String> params) {
        if (params == null || params.isEmpty()) return url;
        okhttp3.HttpUrl parsed = okhttp3.HttpUrl.parse(url);
        if (parsed == null) return url;
        okhttp3.HttpUrl.Builder b = parsed.newBuilder();
        for (Map.Entry<String, String> e : params.entrySet()) {
            if (e.getKey() != null && e.getValue() != null) {
                b.addQueryParameter(e.getKey(), e.getValue());
            }
        }
        return b.build().toString();
    }
}

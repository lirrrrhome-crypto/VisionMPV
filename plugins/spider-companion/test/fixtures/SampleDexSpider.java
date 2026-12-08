package com.github.catvod.spider;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;
import android.text.TextUtils;
import android.util.Base64;
import com.github.catvod.crawler.Spider;
import com.github.catvod.utils.Crypto;

import org.json.JSONArray;
import org.json.JSONObject;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Real TVBox Spider fixture compiled into Android Dalvik classes.dex -> .jar
 * to prove end-to-end dex2jar + Clean-room Android Stubs + CatVod SDK execution.
 */
public class SampleDex extends Spider {
    private String extendVal = "";

    @Override
    public void init(Context context, String extend) {
        System.out.println("noisy stdout from DEX spider init: " + extend);
        this.extendVal = TextUtils.isEmpty(extend) ? "dex-default" : extend;
        SharedPreferences sp = context.getSharedPreferences("sample_dex_prefs", Context.MODE_PRIVATE);
        sp.edit().putString("last_ext", this.extendVal).apply();
        this.extendVal = sp.getString("last_ext", this.extendVal);
    }

    @Override
    public String homeContent(boolean filter) throws Exception {
        JSONObject root = new JSONObject();
        JSONArray classes = new JSONArray();
        classes.put(new JSONObject().put("type_id", "dex_1").put("type_name", "DEX电影"));
        classes.put(new JSONObject().put("type_id", "dex_2").put("type_name", "DEX剧集"));
        root.put("class", classes);

        String b64 = Base64.encodeToString(extendVal.getBytes(StandardCharsets.UTF_8), Base64.NO_WRAP);
        String md5 = Crypto.md5(extendVal).substring(0, 6);
        JSONArray list = new JSONArray();
        list.put(new JSONObject()
                .put("vod_id", "dex_100")
                .put("vod_name", "DEX测试片:" + b64)
                .put("vod_pic", "https://example.org/dex.jpg")
                .put("vod_remarks", "md5=" + md5));
        root.put("list", list);
        return root.toString();
    }

    @Override
    public String categoryContent(String tid, String pg, boolean filter, HashMap<String, String> extend) throws Exception {
        Uri built = Uri.parse("https://example.org/list")
                .buildUpon()
                .appendQueryParameter("tid", tid)
                .appendQueryParameter("pg", pg)
                .build();
        JSONObject root = new JSONObject();
        root.put("page", Integer.parseInt(pg));
        root.put("list", new JSONArray().put(new JSONObject()
                .put("vod_id", "dex_" + tid + "_" + pg)
                .put("vod_name", "DEX分类:" + built.getQueryParameter("tid") + "#p" + built.getQueryParameter("pg"))
                .put("vod_pic", "")
                .put("vod_remarks", "DEX")));
        return root.toString();
    }

    @Override
    public String detailContent(List<String> ids) throws Exception {
        String id = (ids != null && !ids.isEmpty()) ? ids.get(0) : "none";
        JSONObject vod = new JSONObject()
                .put("vod_id", id)
                .put("vod_name", "DEX详情:" + id)
                .put("vod_play_from", "DEX主线")
                .put("vod_play_url", "正片$dex_stream_" + id);
        return new JSONObject().put("list", new JSONArray().put(vod)).toString();
    }

    @Override
    public String searchContent(String key, boolean quick, String pg) throws Exception {
        JSONObject vod = new JSONObject()
                .put("vod_id", "dex_s_" + key)
                .put("vod_name", "DEX搜索:" + key)
                .put("vod_pic", "")
                .put("vod_remarks", "p" + pg);
        return new JSONObject().put("page", Integer.parseInt(pg)).put("list", new JSONArray().put(vod)).toString();
    }

    @Override
    public String playerContent(String flag, String id, List<String> vipFlags) throws Exception {
        return new JSONObject()
                .put("parse", 0)
                .put("url", "https://cdn.example.org/dex/" + flag + "/" + id + ".m3u8")
                .toString();
    }

    @Override
    public Object[] proxy(Map<String, String> params) {
        String echo = params != null ? params.getOrDefault("echo", "ok") : "ok";
        return new Object[]{200, "text/plain; charset=utf-8", "dex-proxy:" + echo};
    }
}

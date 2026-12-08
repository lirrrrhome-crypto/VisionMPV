package com.github.catvod.utils;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

public final class Json {
    private Json() {}

    public static JsonElement parse(String json) {
        return JsonParser.parseString(json == null ? "{}" : json);
    }

    public static boolean valid(String text) {
        if (text == null || text.isBlank()) return false;
        try {
            JsonParser.parseString(text);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public static String safeString(JsonObject obj, String key) {
        if (obj == null || !obj.has(key) || obj.get(key).isJsonNull()) return "";
        return obj.get(key).getAsString();
    }
}

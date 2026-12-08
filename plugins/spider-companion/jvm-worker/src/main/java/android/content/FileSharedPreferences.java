package android.content;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

final class FileSharedPreferences implements SharedPreferences {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Type MAP_TYPE = new TypeToken<Map<String, Object>>() {}.getType();

    private final File file;
    private final Map<String, Object> data = new ConcurrentHashMap<>();

    FileSharedPreferences(File file) {
        this.file = file;
        load();
    }

    private synchronized void load() {
        if (!file.isFile()) return;
        try {
            String text = Files.readString(file.toPath(), StandardCharsets.UTF_8);
            Map<String, Object> loaded = GSON.fromJson(text, MAP_TYPE);
            if (loaded != null) {
                data.clear();
                data.putAll(loaded);
            }
        } catch (Exception ignored) {}
    }

    private synchronized boolean save() {
        try {
            File parent = file.getParentFile();
            if (parent != null) parent.mkdirs();
            Files.writeString(file.toPath(), GSON.toJson(data), StandardCharsets.UTF_8);
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    @Override public Map<String, ?> getAll() { return new HashMap<>(data); }

    @Override
    public String getString(String key, String defValue) {
        Object v = data.get(key);
        return v instanceof String s ? s : defValue;
    }

    @Override
    public Set<String> getStringSet(String key, Set<String> defValues) {
        Object v = data.get(key);
        if (v instanceof List<?> list) {
            Set<String> out = new LinkedHashSet<>();
            for (Object item : list) {
                if (item != null) out.add(String.valueOf(item));
            }
            return out;
        }
        return defValues;
    }

    @Override
    public int getInt(String key, int defValue) {
        Object v = data.get(key);
        return v instanceof Number n ? n.intValue() : defValue;
    }

    @Override
    public long getLong(String key, long defValue) {
        Object v = data.get(key);
        return v instanceof Number n ? n.longValue() : defValue;
    }

    @Override
    public float getFloat(String key, float defValue) {
        Object v = data.get(key);
        return v instanceof Number n ? n.floatValue() : defValue;
    }

    @Override
    public boolean getBoolean(String key, boolean defValue) {
        Object v = data.get(key);
        return v instanceof Boolean b ? b : defValue;
    }

    @Override public boolean contains(String key) { return data.containsKey(key); }

    @Override
    public Editor edit() {
        return new EditorImpl();
    }

    private final class EditorImpl implements Editor {
        private final Map<String, Object> pending = new HashMap<>();
        private final Set<String> removals = new LinkedHashSet<>();
        private boolean clearAll = false;

        @Override public Editor putString(String key, String value) {
            if (value == null) removals.add(key); else pending.put(key, value);
            return this;
        }
        @Override public Editor putStringSet(String key, Set<String> values) {
            if (values == null) removals.add(key); else pending.put(key, List.copyOf(values));
            return this;
        }
        @Override public Editor putInt(String key, int value) { pending.put(key, value); return this; }
        @Override public Editor putLong(String key, long value) { pending.put(key, value); return this; }
        @Override public Editor putFloat(String key, float value) { pending.put(key, value); return this; }
        @Override public Editor putBoolean(String key, boolean value) { pending.put(key, value); return this; }
        @Override public Editor remove(String key) { removals.add(key); pending.remove(key); return this; }
        @Override public Editor clear() { clearAll = true; pending.clear(); removals.clear(); return this; }

        @Override
        public boolean commit() {
            synchronized (FileSharedPreferences.this) {
                if (clearAll) data.clear();
                for (String k : removals) data.remove(k);
                data.putAll(pending);
                return save();
            }
        }

        @Override
        public void apply() {
            commit();
        }
    }
}

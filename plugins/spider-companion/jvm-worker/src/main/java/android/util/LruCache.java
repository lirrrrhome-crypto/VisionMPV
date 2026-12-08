package android.util;

import java.util.LinkedHashMap;
import java.util.Map;

public class LruCache<K, V> {
    private final LinkedHashMap<K, V> map;
    private final int maxSize;

    public LruCache(int maxSize) {
        if (maxSize <= 0) throw new IllegalArgumentException("maxSize <= 0");
        this.maxSize = maxSize;
        this.map = new LinkedHashMap<>(0, 0.75f, true);
    }

    public synchronized V get(K key) {
        if (key == null) throw new NullPointerException("key == null");
        return map.get(key);
    }

    public synchronized V put(K key, V value) {
        if (key == null || value == null) throw new NullPointerException("key == null || value == null");
        V previous = map.put(key, value);
        trimToSize(maxSize);
        return previous;
    }

    public synchronized V remove(K key) {
        if (key == null) throw new NullPointerException("key == null");
        return map.remove(key);
    }

    public synchronized void evictAll() {
        map.clear();
    }

    public synchronized int size() {
        return map.size();
    }

    public synchronized int maxSize() {
        return maxSize;
    }

    public synchronized Map<K, V> snapshot() {
        return new LinkedHashMap<>(map);
    }

    private void trimToSize(int limit) {
        while (map.size() > limit) {
            Map.Entry<K, V> eldest = map.entrySet().iterator().next();
            map.remove(eldest.getKey());
            entryRemoved(true, eldest.getKey(), eldest.getValue(), null);
        }
    }

    protected void entryRemoved(boolean evicted, K key, V oldValue, V newValue) {}
}

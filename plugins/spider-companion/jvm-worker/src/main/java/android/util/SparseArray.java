package android.util;

import java.util.TreeMap;

public class SparseArray<E> implements Cloneable {
    private final TreeMap<Integer, E> data = new TreeMap<>();

    public SparseArray() {}
    public SparseArray(int initialCapacity) {}

    public E get(int key) { return data.get(key); }
    public E get(int key, E valueIfKeyNotFound) { return data.getOrDefault(key, valueIfKeyNotFound); }
    public void put(int key, E value) { data.put(key, value); }
    public void append(int key, E value) { data.put(key, value); }
    public void delete(int key) { data.remove(key); }
    public void remove(int key) { data.remove(key); }
    public void clear() { data.clear(); }
    public int size() { return data.size(); }

    public int keyAt(int index) {
        int i = 0;
        for (Integer k : data.keySet()) {
            if (i++ == index) return k;
        }
        throw new IndexOutOfBoundsException("Index: " + index);
    }

    public E valueAt(int index) {
        return data.get(keyAt(index));
    }
}

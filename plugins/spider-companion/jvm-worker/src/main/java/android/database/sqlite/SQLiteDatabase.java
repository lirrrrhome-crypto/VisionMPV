package android.database.sqlite;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.SQLException;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class SQLiteDatabase implements AutoCloseable {
    public static final int CONFLICT_REPLACE = 5;

    private final Connection conn;
    private boolean closed = false;

    private SQLiteDatabase(Connection conn) {
        this.conn = conn;
    }

    public static SQLiteDatabase openOrCreateDatabase(File file, Object factory) {
        return openOrCreateDatabase(file.getAbsolutePath(), factory);
    }

    public static SQLiteDatabase openOrCreateDatabase(String path, Object factory) {
        try {
            File f = new File(path);
            if (f.getParentFile() != null) f.getParentFile().mkdirs();
            Connection c = DriverManager.getConnection("jdbc:sqlite:" + f.getAbsolutePath());
            return new SQLiteDatabase(c);
        } catch (Exception e) {
            throw new SQLException("Failed to open SQLite database: " + path, e);
        }
    }

    public void execSQL(String sql) {
        execSQL(sql, null);
    }

    public void execSQL(String sql, Object[] bindArgs) {
        try {
            if (bindArgs == null || bindArgs.length == 0) {
                try (Statement st = conn.createStatement()) {
                    st.execute(sql);
                }
            } else {
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    for (int i = 0; i < bindArgs.length; i++) ps.setObject(i + 1, bindArgs[i]);
                    ps.execute();
                }
            }
        } catch (Exception e) {
            throw new SQLException("execSQL failed: " + e.getMessage(), e);
        }
    }

    public long insert(String table, String nullColumnHack, ContentValues values) {
        return insertWithOnConflict(table, nullColumnHack, values, 0);
    }

    public long replace(String table, String nullColumnHack, ContentValues values) {
        return insertWithOnConflict(table, nullColumnHack, values, CONFLICT_REPLACE);
    }

    public long insertWithOnConflict(String table, String nullColumnHack, ContentValues values, int conflictAlgorithm) {
        if (values == null || values.size() == 0) return -1;
        StringBuilder cols = new StringBuilder();
        StringBuilder qs = new StringBuilder();
        List<Object> args = new ArrayList<>();
        for (Map.Entry<String, Object> e : values.valueSet()) {
            if (!args.isEmpty()) { cols.append(','); qs.append(','); }
            cols.append(e.getKey());
            qs.append('?');
            args.add(e.getValue());
        }
        String verb = conflictAlgorithm == CONFLICT_REPLACE ? "INSERT OR REPLACE INTO " : "INSERT INTO ";
        String sql = verb + table + " (" + cols + ") VALUES (" + qs + ")";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            for (int i = 0; i < args.size(); i++) ps.setObject(i + 1, args.get(i));
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                return rs.next() ? rs.getLong(1) : 1L;
            }
        } catch (Exception e) {
            throw new SQLException("insert failed: " + e.getMessage(), e);
        }
    }

    public int delete(String table, String whereClause, String[] whereArgs) {
        String sql = "DELETE FROM " + table + (whereClause != null && !whereClause.isEmpty() ? " WHERE " + whereClause : "");
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            if (whereArgs != null) {
                for (int i = 0; i < whereArgs.length; i++) ps.setString(i + 1, whereArgs[i]);
            }
            return ps.executeUpdate();
        } catch (Exception e) {
            throw new SQLException("delete failed: " + e.getMessage(), e);
        }
    }

    public Cursor rawQuery(String sql, String[] selectionArgs) {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            if (selectionArgs != null) {
                for (int i = 0; i < selectionArgs.length; i++) ps.setString(i + 1, selectionArgs[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return new MemoryCursor(rs);
            }
        } catch (Exception e) {
            throw new SQLException("rawQuery failed: " + e.getMessage(), e);
        }
    }

    public boolean isOpen() {
        try { return !closed && !conn.isClosed(); } catch (Exception e) { return false; }
    }

    @Override
    public void close() {
        closed = true;
        try { conn.close(); } catch (Exception ignored) {}
    }

    private static final class MemoryCursor implements Cursor {
        private final String[] columns;
        private final List<Object[]> rows = new ArrayList<>();
        private int pos = -1;
        private boolean closed = false;

        MemoryCursor(ResultSet rs) throws Exception {
            ResultSetMetaData md = rs.getMetaData();
            int n = md.getColumnCount();
            this.columns = new String[n];
            for (int i = 0; i < n; i++) columns[i] = md.getColumnLabel(i + 1);
            while (rs.next()) {
                Object[] row = new Object[n];
                for (int i = 0; i < n; i++) row[i] = rs.getObject(i + 1);
                rows.add(row);
            }
        }

        @Override public int getCount() { return rows.size(); }
        @Override public int getPosition() { return pos; }
        @Override public boolean moveToFirst() { if (rows.isEmpty()) return false; pos = 0; return true; }
        @Override public boolean moveToNext() { if (pos + 1 >= rows.size()) return false; pos++; return true; }
        @Override public boolean moveToPosition(int p) { if (p < 0 || p >= rows.size()) return false; pos = p; return true; }
        @Override public int getColumnIndex(String name) {
            for (int i = 0; i < columns.length; i++) if (columns[i].equalsIgnoreCase(name)) return i;
            return -1;
        }
        @Override public int getColumnIndexOrThrow(String name) {
            int idx = getColumnIndex(name);
            if (idx < 0) throw new IllegalArgumentException("Column not found: " + name);
            return idx;
        }
        @Override public String getColumnName(int i) { return columns[i]; }
        @Override public String[] getColumnNames() { return columns.clone(); }
        @Override public int getColumnCount() { return columns.length; }
        @Override public String getString(int i) { Object v = rows.get(pos)[i]; return v == null ? null : String.valueOf(v); }
        @Override public int getInt(int i) { Object v = rows.get(pos)[i]; return v instanceof Number n ? n.intValue() : (v == null ? 0 : Integer.parseInt(String.valueOf(v))); }
        @Override public long getLong(int i) { Object v = rows.get(pos)[i]; return v instanceof Number n ? n.longValue() : (v == null ? 0L : Long.parseLong(String.valueOf(v))); }
        @Override public double getDouble(int i) { Object v = rows.get(pos)[i]; return v instanceof Number n ? n.doubleValue() : (v == null ? 0.0 : Double.parseDouble(String.valueOf(v))); }
        @Override public byte[] getBlob(int i) { Object v = rows.get(pos)[i]; return v instanceof byte[] b ? b : null; }
        @Override public boolean isNull(int i) { return rows.get(pos)[i] == null; }
        @Override public boolean isClosed() { return closed; }
        @Override public void close() { closed = true; }
    }
}

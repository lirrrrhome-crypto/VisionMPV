package android.database.sqlite;

import android.content.Context;
import java.io.File;

public abstract class SQLiteOpenHelper implements AutoCloseable {
    private final Context context;
    private final String name;
    private final int version;
    private SQLiteDatabase db;

    public SQLiteOpenHelper(Context context, String name, Object factory, int version) {
        this.context = context;
        this.name = name;
        this.version = version;
    }

    public abstract void onCreate(SQLiteDatabase db);
    public abstract void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion);

    public synchronized SQLiteDatabase getWritableDatabase() {
        if (db != null && db.isOpen()) return db;
        File dbFile = context != null ? context.getDatabasePath(name) : new File(System.getProperty("java.io.tmpdir"), name);
        boolean existed = dbFile.isFile() && dbFile.length() > 0;
        db = SQLiteDatabase.openOrCreateDatabase(dbFile, null);
        if (!existed) {
            onCreate(db);
        }
        return db;
    }

    public synchronized SQLiteDatabase getReadableDatabase() {
        return getWritableDatabase();
    }

    @Override
    public synchronized void close() {
        if (db != null) {
            db.close();
            db = null;
        }
    }
}

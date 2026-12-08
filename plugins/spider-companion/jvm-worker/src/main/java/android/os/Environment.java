package android.os;

import java.io.File;

/**
 * Sandboxed Android Environment stub: all storage paths stay strictly inside
 * the companion's isolated data directory, never exposing host home folders.
 */
public class Environment {
    public static final String MEDIA_MOUNTED = "mounted";
    public static final String DIRECTORY_DOWNLOADS = "Download";
    public static final String DIRECTORY_DOCUMENTS = "Documents";

    private static volatile File sandboxRoot = new File(
            System.getProperty("vision.companion.dataDir", System.getProperty("java.io.tmpdir")),
            "android_storage"
    );

    public static void setSandboxRoot(File root) {
        if (root != null) {
            sandboxRoot = root;
            sandboxRoot.mkdirs();
        }
    }

    public static File getExternalStorageDirectory() {
        sandboxRoot.mkdirs();
        return sandboxRoot;
    }

    public static File getExternalStoragePublicDirectory(String type) {
        File dir = (type == null || type.isEmpty()) ? sandboxRoot : new File(sandboxRoot, type);
        dir.mkdirs();
        return dir;
    }

    public static String getExternalStorageState() {
        return MEDIA_MOUNTED;
    }
}

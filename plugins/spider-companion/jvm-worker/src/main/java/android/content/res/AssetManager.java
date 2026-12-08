package android.content.res;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;

public class AssetManager {
    private final File assetsRoot;

    public AssetManager(File assetsRoot) {
        this.assetsRoot = assetsRoot;
    }

    public InputStream open(String fileName) throws IOException {
        if (fileName == null || fileName.contains("..")) {
            throw new FileNotFoundException("Invalid asset path: " + fileName);
        }
        File target = new File(assetsRoot, fileName).getCanonicalFile();
        if (!target.getPath().startsWith(assetsRoot.getCanonicalPath()) || !target.isFile()) {
            throw new FileNotFoundException("Asset not found: " + fileName);
        }
        return new FileInputStream(target);
    }

    public String[] list(String path) throws IOException {
        File dir = (path == null || path.isEmpty()) ? assetsRoot : new File(assetsRoot, path);
        String[] names = dir.list();
        return names != null ? names : new String[0];
    }
}

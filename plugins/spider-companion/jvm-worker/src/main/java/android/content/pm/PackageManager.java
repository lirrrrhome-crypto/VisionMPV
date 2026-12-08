package android.content.pm;

public class PackageManager {
    public static final int GET_META_DATA = 128;

    public static class NameNotFoundException extends Exception {
        public NameNotFoundException(String msg) { super(msg); }
    }

    public PackageInfo getPackageInfo(String packageName, int flags) throws NameNotFoundException {
        PackageInfo info = new PackageInfo();
        info.packageName = packageName != null ? packageName : "com.visionmpv.companion";
        return info;
    }

    public ApplicationInfo getApplicationInfo(String packageName, int flags) throws NameNotFoundException {
        ApplicationInfo info = new ApplicationInfo();
        info.packageName = packageName != null ? packageName : "com.visionmpv.companion";
        return info;
    }
}

package ramLabs.namespace.common.util;

public class AndroidUtils {
    private static int getAPIVersionNumber() {
        return android.os.Build.VERSION.SDK_INT;
    }

    public static boolean mustCheckPermissions() {
        return AndroidUtils.getAPIVersionNumber() >= 23;
    }
}

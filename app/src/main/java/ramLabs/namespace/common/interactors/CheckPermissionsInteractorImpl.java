package ramLabs.namespace.common.interactors;

import android.Manifest;

import com.karumi.dexter.Dexter;
import com.karumi.dexter.MultiplePermissionsReport;
import com.karumi.dexter.PermissionToken;
import com.karumi.dexter.listener.PermissionRequest;
import com.karumi.dexter.listener.multi.MultiplePermissionsListener;
import com.karumi.dexter.listener.single.PermissionListener;

import java.util.List;

import ramLabs.namespace.common.util.AndroidUtils;
import ramLabs.namespace.common.util.Log;

public class CheckPermissionsInteractorImpl implements CheckPermissionsInteractor {

    public class Permission {
        public static final String readExternalStorage = Manifest.permission.READ_EXTERNAL_STORAGE;
        public static final String readPhoneNumber = Manifest.permission.READ_PHONE_STATE;
        public static final String readContactList = Manifest.permission.READ_CONTACTS;
        public static final String readAccount = Manifest.permission.GET_ACCOUNTS;
        public static final String readLocation = Manifest.permission.ACCESS_FINE_LOCATION;
        public static final String camera = Manifest.permission.CAMERA;
        public static final String writeStorage = Manifest.permission.WRITE_EXTERNAL_STORAGE;
        public static final String readStorage = Manifest.permission.READ_EXTERNAL_STORAGE;
    }

    @Override
    public boolean hasPendingPermissionRequests() {
        return AndroidUtils.mustCheckPermissions() && Dexter.isRequestOngoing();
    }

    @Override
    public void checkPermission(String permission, PermissionListener callback) {
        try {
            if (AndroidUtils.mustCheckPermissions()) {
                Dexter.checkPermissionOnSameThread(callback, permission);
            } else {
                callback.onPermissionGranted(null);
            }
        } catch (Exception ex) {
            Log.e("checkPermission error: permission -> " + permission, ex);
        }
    }

    @Override
    public void checkAppPermissions(final IPermissionListener callback) {
        try {
            if (AndroidUtils.mustCheckPermissions()) {

                Dexter.checkPermissionsOnSameThread(new MultiplePermissionsListener() {
                    @Override
                    public void onPermissionsChecked(MultiplePermissionsReport report) {
                        if (report.areAllPermissionsGranted())
                            callback.onPermissionGranted();
                        else
                            callback.onPermissionDenied(report.isAnyPermissionPermanentlyDenied());
                    }

                    @Override
                    public void onPermissionRationaleShouldBeShown(List<PermissionRequest> permissions, PermissionToken token) {
                        token.continuePermissionRequest();
                    }

                }, Permission.camera, Permission.readLocation, Permission.writeStorage);
            } else {
                callback.onPermissionGranted();
            }
        } catch (Exception ex) {
            Log.e("checkAppPermissions error:", ex);
        }
    }
}

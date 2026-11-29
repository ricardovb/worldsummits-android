package ramLabs.namespace.common.interactors;

import com.karumi.dexter.PermissionToken;
import com.karumi.dexter.listener.PermissionRequest;
import com.karumi.dexter.listener.single.PermissionListener;

public interface CheckPermissionsInteractor {

    interface IPermissionListener {
        void onPermissionGranted();
        void onPermissionDenied(boolean isAnyPermissionPermanentlyDenied);
        void onPermissionRationaleShouldBeShown(PermissionRequest permission, PermissionToken token);
    }

    boolean hasPendingPermissionRequests();

    void checkPermission(String permission, PermissionListener callback);

    void checkAppPermissions(IPermissionListener callback);
}

package ramLabs.namespace.common.engines;

import android.location.Location;
import android.os.AsyncTask;
import android.os.Handler;

public class LocationEngine {

    public final static int LOCATION_SUCCESS = 0;
    public final static int LOCATION_CANCELLED = -1;

    public static Location Location;
    public static boolean CoordinateType = true; // True = Degrees, False = Decimal
    public static boolean IsGpsLocation = false;

    private static GetAltitudeTask getAltitudeTask;

    public static void ClearLocation() {
        if (getAltitudeTask != null) {
            getAltitudeTask.cancel(true);
            getAltitudeTask = null;
            System.gc();
        }

        Location = null;
    }

    public static void CommitLocation(Location location, boolean getAltitude, final Handler locationCommitedHandler) {
        if (location != null) {
            try {

                if (getAltitude || !location.hasAltitude()) {

                    //Log.i(TAG, "commitLocation new location commited.. , acc: "
                    //		+ location.getAccuracy() + " , getAltitude: "
                    //		+ getAltitude);

                    // SetViewMessage(getString(R.string.app_main_location_set));
                    getAltitudeTask = new GetAltitudeTask(location, new GetAltitudeTask.IGetAltitudeTask() {
                        @Override
                        public void onTaskFinished(Location location) {
                            if (location != null) {
                                Location = location;
                                locationCommitedHandler.sendEmptyMessage(LOCATION_SUCCESS);
                            } else {
                                locationCommitedHandler.sendEmptyMessage(LOCATION_CANCELLED);
                            }
                        }
                    });
                    getAltitudeTask.executeOnExecutor(AsyncTask.THREAD_POOL_EXECUTOR);
                } else {
                    Location = location;
                    locationCommitedHandler.sendEmptyMessage(LOCATION_SUCCESS);
                }

            } catch (Exception ex) {
                //Log.e(TAG, "Error on commitLocation,  " + ex.getMessage());
            }
        } //else
        //Log.i(TAG, "commitLocation: location is null");
    }
}

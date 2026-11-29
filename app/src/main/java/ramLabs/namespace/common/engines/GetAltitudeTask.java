package ramLabs.namespace.common.engines;

import android.location.Location;
import android.os.AsyncTask;
import android.os.Handler;

import ramLabs.namespace.common.util.GoogleUtils;

public class GetAltitudeTask extends AsyncTask<Void, Void, Location> {

    public interface IGetAltitudeTask {
        void onTaskFinished (Location location);
    }

    private final Location _location;
    private Handler _mHandler;

    private IGetAltitudeTask callback;

    public static Location LastSettedLocation;

    public GetAltitudeTask(Location location, Handler mHandler) {
        super();
        _location = location;
        _mHandler = mHandler;
        callback = null;
    }

    public GetAltitudeTask(Location location, IGetAltitudeTask callback) {
        super();
        _location = location;
        _mHandler = null;
        this.callback = callback;
    }

    @Override
    protected Location doInBackground(Void... params) {
        try {
            Thread.currentThread().setName("GetAltitudeTask");

            try {

                final double altitude = GoogleUtils.getElevationFromGoogleMaps(
                        _location.getLongitude(),
                        _location.getLatitude());

                //Log.i(TAG,"commitLocation2 altitude getted.. , altitude: "+ altitude);

                if (!Double.isNaN(altitude) && (altitude > 0)) {
                    //BUGGY CODE BarometerEngine.SetPreciseAltitude
//					        	if (BarometerEngine.IsReady())
//					        		BarometerEngine.SetPreciseAltitude((int)altitude);

                    _location.setAltitude(altitude);
                    //Log.i(TAG,"CommitLocationTask2 altitude setted.. , altitude: "+ altitude);
                }

            } catch (Exception ex) {
                //Log.e(TAG, "Error on CommitLocationTask2.getAltitude,  "+ ex.getMessage());
            }
        } catch (Exception ex) {
            //Log.e(TAG, "Error on CommitLocationTask2.doInBackground, err: "+ ex.getMessage());
        }

        return _location;
    }

    @Override
    protected void onPostExecute(Location location) {
        try {
            if ((!location.hasAltitude()) || (location.getAltitude() < 1)) {
                sendErrorResult();
                return;
            }

            System.gc();
            //Log.i(TAG, "CommitLocationTask2.onPostExecute, altitude: "+ (int) location.getAltitude());

            if (_mHandler != null) {
                _mHandler.sendEmptyMessage(0);
                LastSettedLocation = location;
            } else {
                LastSettedLocation = null;
            }

            if (callback != null) {
                callback.onTaskFinished(location);
            }

        } catch (Exception ex) {
            //Log.e(TAG, "Error on CommitLocationTask2.onPostExecute, err: "+ ex.getMessage());
            sendErrorResult();
        }

        _mHandler = null;
        callback = null;
    }

    private void sendErrorResult() {
        if (_mHandler != null) {
            _mHandler.sendEmptyMessage(-1);
        }

        if (callback != null) {
            callback.onTaskFinished(null);
        }
    }
}
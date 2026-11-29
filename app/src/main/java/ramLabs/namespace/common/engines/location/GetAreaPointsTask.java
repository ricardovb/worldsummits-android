package ramLabs.namespace.common.engines.location;

import android.location.Location;
import android.os.AsyncTask;
import android.os.Handler;

public class GetAreaPointsTask extends AsyncTask<Void, Void, Boolean> {

    final Location _location;
    final double _distanceOfView;

    Handler _areaPointsHandler;

    public GetAreaPointsTask(Location location, double distanceOfView, Handler areaPointsHandler) {
        super();
        _location = location;
        _distanceOfView = distanceOfView;
        _areaPointsHandler = areaPointsHandler;
    }

    @Override
    protected Boolean doInBackground(Void... params) {
        Thread.currentThread().setName("GetAreaPointsTask");
        PointOfInterestMgr.GetInstance().GetAreaPois(_location, _distanceOfView, _areaPointsHandler);
        return true;
    }

    @Override
    protected void onPostExecute(Boolean result) {
        try {
            if (this.isCancelled() || result == null) {
//	    			Log.i(Metrics.LOG_TAG, "GetAreaPointsTask.onPostExecute, CANELLED... ");
                return;
            }

//	    		Log.i(Metrics.LOG_TAG, "GetAreaPointsTask.onPostExecute, EXECUTED... ");
            if (_areaPointsHandler != null) {
                _areaPointsHandler.sendEmptyMessage(PointOfInterestMgr.AREAPOIS_UPDATE_COMPLETE);
            }
            System.gc();
        } catch (Exception ex) {
//	    		Log.e(Metrics.LOG_TAG, "Error on GetAreaPointsTask.onPostExecute, err: " + ex.getMessage());
        }
    }

    @Override
    protected void onProgressUpdate(Void... values) {
        if (!isCancelled()) {
            if (_areaPointsHandler != null) {
                _areaPointsHandler.sendEmptyMessage(PointOfInterestMgr.AREAPOIS_UPDATE_IN_PROGRESS);
            }
        }
    }
}


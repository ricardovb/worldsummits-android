package ramLabs.namespace.common.engines.routes;

import android.os.AsyncTask;

import java.util.List;

import ramLabs.namespace.common.entities.Route;
import ramLabs.namespace.common.util.Log;

public class SectorsSaverTask extends AsyncTask<Void, Void, Boolean> {

    public interface ISectorsSaverCallback {
        void onSectorsSaved(List<Route> sectors);
        void onError(String msg);
    }

    private final List<Route> _sectorsToSave;
    private final RoutesRepository _sectorsRepo;
    private final ISectorsSaverCallback _callback;

    public SectorsSaverTask(List<Route> sectorsToSave, RoutesRepository sectorsRepo, ISectorsSaverCallback callback) {
        super();
        _sectorsToSave = sectorsToSave;
        _sectorsRepo = sectorsRepo;
        _callback = callback;
    }

    @Override
    protected Boolean doInBackground(Void... params) {

        Thread.currentThread().setName("SectorsSaverTask");

        try {
            for(Route sector : _sectorsToSave){
                _sectorsRepo.SaveRoute(sector);
            }

            return true;
        }
        catch (Exception ex) {
            Log.e("Error on SectorsSaverTask.doInBackground, err: ", ex);
            return false;
        }
    }

    @Override
    protected void onPostExecute(Boolean result) {
        try {
            if (!result) {
                _callback.onError("No sectors saved.");
                return;
            }

            _callback.onSectorsSaved(_sectorsToSave);

        } catch (Exception ex) {
            //Log.e(Consts.LOG_TAG, "Error on SectorsSaverTask.onPostExecute, err: "+ ex.getMessage());
            _callback.onError(ex.getMessage());
        }
    }
}
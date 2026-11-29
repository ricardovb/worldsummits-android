package ramLabs.namespace.common.engines.routes;

import android.os.AsyncTask;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

import ramLabs.namespace.common.entities.Route;
import ramLabs.namespace.common.util.Log;

public class RouteParserTask extends AsyncTask<Void, Void, Boolean> {

    public interface IRouteParserCallback {
        void onRoutesParsed(List<Route> routes);
        void onError(String msg);
    }

    private final String _jsonData;
    private List<Route> _parsedRoutes;
    private final IRouteParserCallback _callback;

    public RouteParserTask(String jsonData, IRouteParserCallback callback) {
        super();
        _jsonData = jsonData;
        _callback = callback;
    }

    @Override
    protected Boolean doInBackground(Void... params) {

        try {

            JSONObject jObj = new JSONObject(_jsonData);

            JSONArray dataArr = jObj.getJSONArray("data");
            if (dataArr != null)
            {
                _parsedRoutes = new ArrayList<>();

                for (int i = 0; i < dataArr.length(); i++)
                {
                    JSONObject jRoute = dataArr.getJSONObject(i);
                    Route route = Route.Import(jRoute);
                    _parsedRoutes.add(route);
                }

                return true;
            }

        } catch (JSONException e) {
            Log.e("WSServiceAPI.GetAreaRoutes.onDataReceived JSONException error: " + e.getMessage());
        } catch (Exception e) {
            Log.e("WSServiceAPI.GetAreaRoutes.onDataReceived Exception error: " + e.getMessage());
        }

        return false;
    }

    @Override
    protected void onPostExecute(Boolean result) {
        try {
            if (!result) {
                _callback.onError("No routes parsed.");
                return;
            }

            _callback.onRoutesParsed(_parsedRoutes);

        } catch (Exception ex) {
            //Log.e(Consts.LOG_TAG, "Error on SectorsSaverTask.onPostExecute, err: "+ ex.getMessage());
            _callback.onError(ex.getMessage());
        }
    }
}
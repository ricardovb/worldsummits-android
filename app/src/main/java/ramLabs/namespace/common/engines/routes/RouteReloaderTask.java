package ramLabs.namespace.common.engines.routes;

import android.os.AsyncTask;

import java.io.File;
import java.util.HashMap;

import ramLabs.namespace.common.entities.Route;
import ramLabs.namespace.common.util.FileTools;
import ramLabs.namespace.common.util.Log;

public class RouteReloaderTask extends AsyncTask<Boolean, Boolean, Boolean>
{
    public interface IRouteReloaderCallback {
        void onRoutesLoaded(HashMap<String, Route> routesMap);
        void onError(String msg);
        void onCancelled();
    }

    private final String _routesDirPath;
    private final IRouteReloaderCallback _callback;
    private HashMap<String, Route> _routes;
    private boolean errorOcurred = false;

    public RouteReloaderTask(String routesDirPath, IRouteReloaderCallback callback){
        super();

        _routesDirPath = routesDirPath;
        _callback = callback;
    }

    @Override
    protected Boolean doInBackground(Boolean... params) {
        try {

            Thread.currentThread().setName("RouteReloaderTask");

            _routes = new HashMap<>();

            final File directory = new File(_routesDirPath);

            if (!directory.exists()) {
                if (!directory.mkdirs())
                {
                    Log.e("RouteReloaderTask: Cant create directory: " + _routesDirPath);
                    errorOcurred = true;
                    return true;
                }
            }

            String jsonRoute;
            Route route;

            for (File file : directory.listFiles()) {
                try {
                    if (file.isFile()) {
                        if (file.getAbsolutePath().endsWith(".wsr")) {
                            jsonRoute = FileTools.readTextFile(file.getAbsolutePath());

                            if (!jsonRoute.isEmpty()) {
                                route = Route.Import(jsonRoute);
                                if (route != null) {
                                    _routes.put(route.Id, route);
                                    Log.i("Loaded route: " + route.Id);
                                }
                            }
                        }
                    }
                } catch (Exception ex) {
                    Log.e("Load route Error: ", ex);
                    errorOcurred = true;
                }

                System.gc();
            }

        } catch (Exception ex) {
            Log.e("Error on RouteReloaderTask.doInBackground,  ", ex);
            errorOcurred = true;
        }

        return true;
    }

    protected void onPostExecute(Boolean result) {
        try {

            if (!result || isCancelled()) {
                _callback.onCancelled();
                return;
            }

            if (errorOcurred)
            {
                _callback.onError("Error loading routes. Check app permissions.");
            }
            else
            {
                _callback.onRoutesLoaded(_routes);
            }

            Log.i("RouteReloaderTask: ROUTES RELOADED...");

        } catch (Exception ex) {
            Log.e("Error on RouteReloaderTask.onPostExecute(),  ", ex);
        }
    }
}

package ramLabs.namespace.common.engines;

import android.os.AsyncTask;

import org.json.JSONArray;

import java.util.HashMap;
import java.util.List;

import ramLabs.namespace.common.engines.routes.RouteParserTask;
import ramLabs.namespace.common.entities.Route;
import ramLabs.namespace.common.util.Log;

class WSServiceAPI {

    final static int PAGE_SIZE = 50;

    public interface IGetAreaRoutesCallback {
        void onAreaRoutesReceived(List<Route> areaRoutes);
        void onError(String msg);
    }

    static void GetAreaRoutes(double latNE, double lngNE, double latSW, double lngSW,
                              boolean routesInsteadSectors, List<String> fetchedRouteIds,
                              boolean withWaypoints, IGetAreaRoutesCallback callback)
    {
        Log.i("WSServiceAPI.GetAreaRoutes...");

        JSONArray fetchedRouteIdsArr = new JSONArray(fetchedRouteIds);

        HashMap<String, String> propMap = new HashMap<>();
        propMap.put("latNE", ((Double)latNE).toString());
        propMap.put("lngNE", ((Double)lngNE).toString());
        propMap.put("latSW", ((Double)latSW).toString());
        propMap.put("lngSW", ((Double)lngSW).toString());
        propMap.put("routesInsteadSectors", (routesInsteadSectors)?"TRUE":"FALSE");
        propMap.put("sfetchedRouteIds", fetchedRouteIdsArr.toString());
        propMap.put("withWaypoints", (withWaypoints)?"TRUE":"FALSE");

        WsServiceBaseTask wsServiceTask = new WsServiceBaseTask("GetAreaRoutes", propMap, new WsServiceBaseTask.IWsServiceCallback() {

            @Override
            public void onDataReceived(String jsonData) {
                try {

                    RouteParserTask routeParserTask = new RouteParserTask(jsonData, new RouteParserTask.IRouteParserCallback() {

                        @Override
                        public void onRoutesParsed(List<Route> routes) {
                            Log.i("WSServiceAPI.GetAreaRoutes, RECEIVED: " + routes.size());
                            callback.onAreaRoutesReceived(routes);
                        }

                        @Override
                        public void onError(String msg) {
                            callback.onError(msg);
                        }

                    });

                    routeParserTask.executeOnExecutor(AsyncTask.THREAD_POOL_EXECUTOR);

                } catch (Exception e) {
                    callback.onError("WSServiceAPI.GetAreaRoutes.onDataReceived Exception error: " + e.getMessage());
                }
            }

            @Override
            public void onError(String msg) {
                callback.onError(msg);
            }
        });

        wsServiceTask.executeOnExecutor(AsyncTask.THREAD_POOL_EXECUTOR);
    }
}
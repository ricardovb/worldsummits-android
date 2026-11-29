package ramLabs.namespace.common.routeLoaders;

import android.location.Location;
import android.os.AsyncTask;
import android.os.Handler;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import ramLabs.namespace.common.engines.location.PointOfInterestMgr;
import ramLabs.namespace.common.entities.PointOfInterest;
import ramLabs.namespace.common.entities.Route;
import ramLabs.namespace.common.entities.WayPoint;
import ramLabs.namespace.common.util.LocationTools;
import ramLabs.namespace.common.util.Log;
import ramLabs.namespace.common.util.Metrics;

/*
 * Class to implement single task on background thread without having to
 * manage the threads directly. Launch with
 * "new RouteLoader().execute(new URL(urlString)". Must be launched from the
 * UI thread and may only be invoked once. Adapted from example in Ch. 10 of
 * Android Wireless Application Development. Use this to do data load from
 * network on separate thread from main user interface to prevent locking
 * main UI if there is network delay.
 */

public abstract class RouteLoader extends AsyncTask<String, String, String> {

    boolean Imported;
    public static String ErrorMsg = "";
    boolean SetMilis;
    private Handler handler;

    double _latPoiDistance = 0.0;
    final List<PointOfInterest> LatestPoints = new ArrayList<>();
    Location lastLocation = null;

    @Override
    protected abstract String doInBackground(String... params);

    Route GetNewRoute(String routeName, String routeDesc, List<WayPoint> wayPoints) {
        Route route = new Route(routeName, wayPoints);

        float prevDesn = Math.abs(route.DesnivelPos) + Math.abs(route.DesnivelNeg);
        float smooth = 1.0f;
        while (smooth > Metrics.SmoothRouteAltitudesPercent * 0.7f) {
            route.SmoothAltitudes(0, wayPoints.size() - 1, true);
            route.RecalculateStats(true);
            float newDesn = Math.abs(route.DesnivelPos) + Math.abs(route.DesnivelNeg);

            smooth = 1.0f - (newDesn / prevDesn);
        }

        if (routeDesc.equals(""))
            routeDesc = GetRouteDesc(wayPoints);

        route.Description = routeDesc;
        route.IsActive = false;
        route.SetRouteAsNotUploaded();

        return route;
    }

    List<WayPoint> AddWaypoint(List<WayPoint> wayPoints, double latitude, double longitude, int altitude, Date date) {
        WayPoint wayPoint = new WayPoint(latitude, longitude, altitude, wayPoints.size());

        if (SetMilis) {
            if (date != null)
                wayPoint.Milis = date.getTime();
            else
                return wayPoints;
        }

        lastLocation = new Location("");
        lastLocation.setLatitude(latitude);
        lastLocation.setLongitude(longitude);
        lastLocation.setAltitude(altitude);

        PointOfInterest poi = PointOfInterestMgr.GetInstance().GetOverPoint(lastLocation, 0.05f);
        if (poi != null) {
            ClearLatestAscendedPoints(wayPoint);

            if (!LatestPoints.contains(poi)) {
                wayPoint.PointInfo = poi;
                LatestPoints.add(poi);
                _latPoiDistance = LocationTools.Distance(wayPoint.latitude, wayPoint.longitude, poi.latitude, poi.longitude, 'K');
            } else {
                WayPoint latestWayPoint = null;
                for (WayPoint iwayPoint : wayPoints) {
                    if (iwayPoint.PointInfo != null) {
                        if (iwayPoint.PointInfo.Id.equals(poi.Id))
                            latestWayPoint = iwayPoint;
                    }
                }

                if (latestWayPoint != null) {
                    if ((wayPoints.size() + 1 - latestWayPoint.Index) < 15) {
                        double newPoiDistance = LocationTools.Distance(wayPoint.latitude, wayPoint.longitude, poi.latitude, poi.longitude, 'K');

                        if (newPoiDistance < _latPoiDistance) {
                            latestWayPoint.PointInfo = null;
                            wayPoint.PointInfo = poi;
                            _latPoiDistance = newPoiDistance;
                        }
                    }
                }
            }

        }

        if (SetMilis && (wayPoints.size() > 0)) {
            wayPoints.get(wayPoints.size() - 1).LastRestMilis = 0;

            final double distance = LocationTools.Distance(wayPoint.latitude,
                    wayPoint.longitude,
                    wayPoints.get(wayPoints.size() - 1).latitude,
                    wayPoints.get(wayPoints.size() - 1).longitude, 'K');

            final int desnivel = Math.abs(wayPoint.altitude - wayPoints.get(wayPoints.size() - 1).altitude);

            if ((distance < Metrics.MinWayPointDistance * 2f) && (desnivel < Metrics.MinWayPointDistance * 2f)) {
                if (wayPoint.Milis - wayPoints.get(wayPoints.size() - 1).Milis > Metrics.MinRestTime) {
                    wayPoints.get(wayPoints.size() - 1).LastRestMilis = wayPoint.Milis - wayPoints.get(wayPoints.size() - 1).Milis;

                    if (wayPoint.PointInfo == null)
                        return wayPoints;
                }
            }
        }

        wayPoints.add(wayPoint);

        if ((wayPoints.size() % 20) == 0)
            ClearLatestAscendedPoints(wayPoint);

        return wayPoints;
    }

    private String GetRouteDesc(List<WayPoint> wayPoints) {
        String desc = "";
        String restText;

        for (WayPoint wp : wayPoints) {
            if (wp.PointInfo != null) {
                if (!SetMilis)
                    desc += " - " + wp.PointInfo.GetName() + "\r\n";
                else {
                    restText = "";
                    if (wp.LastRestMilis > 0)
                        restText = " ( " + Metrics.GetTimeStampText(wp.LastRestMilis, false) + " )";

                    desc += new SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(wp.Milis) + " - " + wp.PointInfo.GetName() + restText + "\r\n";
                }
            }
        }

        return desc;
    }


    private void ClearLatestAscendedPoints(WayPoint waypoint) {
        List<PointOfInterest> latestPointsToRemove = new ArrayList<>();
        for (PointOfInterest lpoi : LatestPoints) {
            if (LocationTools.Distance(waypoint.latitude, waypoint.longitude, lpoi.latitude, lpoi.longitude, 'K') > 0.3)
                latestPointsToRemove.add(lpoi);
        }
        for (PointOfInterest lpoi : latestPointsToRemove) {
            LatestPoints.remove(lpoi);
        }
    }

    @Override
    protected void onCancelled() {
        Log.i("Route import Cancelled");
        if (handler != null)
            handler.sendEmptyMessage(-1);
    }

    // Now that route data are loaded, execute the method to overlay the
    // route on the map
    @Override
    protected void onPostExecute(String result) {
        Log.i("Route import complete");
        if (handler != null) {
            if (Imported)
                handler.sendEmptyMessage(1);
            else
                handler.sendEmptyMessage(-1);
        }
    }

    @Override
    protected void onPreExecute() {
        Log.i("Ready to import..");
    }

    @Override
    protected void onProgressUpdate(String... values) {
        super.onProgressUpdate(values);
    }

    public static boolean CanImportFile(String path) {
        return path.toLowerCase().endsWith(".gpx") || path.toLowerCase().endsWith(".plt") || path.toLowerCase().endsWith(".trk") || path.toLowerCase().endsWith(".kml"); // || path.toLowerCase().endsWith(".wpt");
    }

    public static void LoadRouteAtPath(String path, boolean loadMilis, Handler handler) {
        try {
            Log.i("LoadRouteAtPath: " + path);

            RouteLoader loader = null;

            if (path.toLowerCase().endsWith(".gpx")) {
                loader = new GpxRouteLoader();
            } else if (path.toLowerCase().endsWith(".plt")) {
                loader = new PltRouteLoader();
            } else if (path.toLowerCase().endsWith(".wpt")) {
                loader = new WptRouteLoader();
            } else if (path.toLowerCase().endsWith(".trk")) {
                loader = new TrkRouteLoader();
            } else if (path.toLowerCase().endsWith(".kml")) {
                loader = new KmlRouteLoader();
            }

            if (loader != null) {
                loader.SetMilis = loadMilis;
                loader.handler = handler;
                loader.executeOnExecutor(AsyncTask.THREAD_POOL_EXECUTOR, path);
                Log.i("LoadRouteAtPath execute called...");
            }

        } catch (Exception e) {
            Log.e("LoadRouteAtPath error: ", e);
        }
    }

}


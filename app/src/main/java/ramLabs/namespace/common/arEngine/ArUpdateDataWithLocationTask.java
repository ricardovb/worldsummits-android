package ramLabs.namespace.common.arEngine;

import android.graphics.Color;
import android.location.Location;
import android.os.AsyncTask;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;

import ramLabs.namespace.common.arEngine.entities.ArPointOfInterest;
import ramLabs.namespace.common.arEngine.entities.ArRoute;
import ramLabs.namespace.common.arEngine.entities.ArWayPoint;
import ramLabs.namespace.common.engines.RouteRecorder;
import ramLabs.namespace.common.entities.PointOfInterest;
import ramLabs.namespace.common.entities.Route;
import ramLabs.namespace.common.entities.WayPoint;
import ramLabs.namespace.common.util.LocationTools;
import ramLabs.namespace.common.util.Log;
import ramLabs.namespace.common.util.Metrics;
import worldsummits.ramLabs.namespace.Consts;

class ArUpdateDataWithLocationTask extends AsyncTask<Void, Void, Boolean> {

    private static final float SummitDensity =  8f;//15.5f;

    private final Location location;
    private final double distanceOfView;

    private List<ArPointOfInterest> VisiblePoints;
    private HashMap<String, ArRoute> VisibleRoutes;

    private ArPointOfInterest overPoint;

    private final boolean onlyWaypoints;
    private boolean selectedPoiIdFound;
    private final String selectedPoiId;

    public ArUpdateDataWithLocationTask(Location location, double distanceOfView, boolean onlyWaypoints) {
        super();
        this.location = location;
        this.distanceOfView = distanceOfView;

        this.onlyWaypoints = onlyWaypoints;
        selectedPoiIdFound = false;
        selectedPoiId = ArEngine.SelectedPointId;
    }

    @Override
    protected Boolean doInBackground(Void... params) {

        Thread.currentThread().setName("ArUpdateDataWithLocationTask");


        android.util.Log.i(Consts.LOG_TAG, "ArUpdateDataWithLocationTask.doInBackground... onlyWaypoints: " + onlyWaypoints);

        VisiblePoints = new ArrayList<>();
        VisibleRoutes = new HashMap<>();

        try {
            ArRoute arRoute;

            if (RouteRecorder.GetInstance().GetWalkedRoute() != null) {
                arRoute = PrepareRouteWayPoints(RouteRecorder.GetInstance().GetWalkedRoute());

                if (isCancelled())
                    return null;

                if ((arRoute != null) && (arRoute.wayPoints.size() > 1)) {
                    arRoute.setOverWpByIdx(RouteRecorder.GetInstance().GetWalkedRoute().GetLastWaypoint().Index);
                    arRoute.isRollbackRoute = true;
                    VisibleRoutes.put(RouteRecorder.GetInstance().GetWalkedRoute().Id, arRoute);
                }
            }

            for (Route route : ArEngine.AreaRoutesRepository.getItems(location)) {

                android.util.Log.i(Consts.LOG_TAG, "ArUpdateDataWithLocationTask.doInBackground... routeId: " + route.Id);

                arRoute = PrepareRouteWayPoints(route);

                if (isCancelled())
                    return null;

                if ((arRoute != null) && (arRoute.wayPoints.size() > 1)) {
                    VisibleRoutes.put(route.Id, arRoute);
                }
            }

        } catch (Exception ex) {
            android.util.Log.e(Consts.LOG_TAG, "Error loading routes..", ex);
        }

        if (!onlyWaypoints) {
            try {
                android.util.Log.i(Consts.LOG_TAG, "Loading summits.... doInBackground.CanUseAreaPois: ");

                AddPois();

                if (!isCancelled() && ArEngine.VisiblePoints.size() > 0) {
                    final List<ArPointOfInterest> poisToClean = new ArrayList<>(ArEngine.VisiblePoints);
                    poisToClean.removeAll(VisiblePoints);

                    for (ArPointOfInterest poiToClean : poisToClean) {
                        poiToClean.Clean();
                    }
                }

            } catch (Exception ex) {
                android.util.Log.e(Consts.LOG_TAG, "Error loading pois..", ex);
            }
        }

        return true;
    }

    @Override
    protected void onPostExecute(Boolean result) {
        try {
            if (this.isCancelled() || result == null) {
                android.util.Log.i(Consts.LOG_TAG, "ArUpdateDataWithLocationTask.onPostExecute, CANCELLED... ");
                return;
            }

            setResults(true);

            System.gc();

            android.util.Log.i(Consts.LOG_TAG, "ArUpdateDataWithLocationTask.onPostExecute ");

        } catch (Exception ex) {
            android.util.Log.e(Consts.LOG_TAG, "Error on ArUpdateDataWithLocationTask.onPostExecute, err: " + ex.getMessage());
        }
    }

    @Override
    protected void onProgressUpdate(Void... values) {
        if (!isCancelled()) {
            if (ArEngine.VisiblePoints.size() < VisiblePoints.size()
                        || ArEngine.VisibleRoutes.size() < VisibleRoutes.size()) {
                setResults(false);
            }

            if (ArEngine.UpdatedHandler != null) {
                ArEngine.UpdatedHandler.sendEmptyMessage(ArEngine.LOCATION_UPDATE_IN_PROGRESS);
            }
        }
    }

    private void setResults(boolean isCompleted) {

        if (!onlyWaypoints) {
            ArEngine.VisiblePoints = VisiblePoints;
            ArEngine.overPoint = overPoint;
            ArEngine.LoadFinished = true;
        }

        ArEngine.VisibleRoutes = VisibleRoutes;

        if (isCompleted && ArEngine.UpdatedHandler != null) {
            ArEngine.UpdatedHandler.sendEmptyMessage(ArEngine.LOCATION_UPDATE_COMPLETE);
        }

    }

    private void AddPois() {
        try {
            double altDif;
            double B;
            double distance;
            int alt;

            //VISIBLE POIS ANALISYS
            android.util.Log.i(Consts.LOG_TAG, "PointOfInterestMgr.AddPois()......");

            for (PointOfInterest point : ArEngine.AreaPoisRepository.getItems(location)) {

                if (isCancelled())
                    return;

                distance = LocationTools.Distance(location.getLatitude(), location.getLongitude(), point.latitude, point.longitude, 'K');

                if (distance < distanceOfView) {
                    ArPointOfInterest arPoint = new ArPointOfInterest(point.Id, point.Name, point.latitude, point.longitude, point.altitude, point.Type, point.Ascended);

                    arPoint.distance = distance;
                    arPoint.Size = -1;

                    alt = arPoint.altitude;
                    if (arPoint.distance < Metrics.HorizontDistance)
                        alt += (int) -Math.pow(((arPoint.distance - Metrics.HorizontDistance) * 6), 2.0) * 3;

                    altDif = (double) alt - location.getAltitude();

                    B = Math.sqrt((altDif * altDif) + ((distance * 1000) * (distance * 1000)));

                    arPoint.heading = (float) (Math.asin(altDif / B) * 180.0 / Math.PI);
                    arPoint.bearing = (float) LocationTools.CalculateBearing(location, arPoint.latitude, arPoint.longitude);

                    if (AddToVisiblePoints(arPoint)) {
                        publishProgress();
                    }
                }
            }


            //POIS SORTING
            Collections.sort(VisiblePoints, new Comparator<ArPointOfInterest>() {
                @Override
                public int compare(ArPointOfInterest lhs, ArPointOfInterest rhs) {
                    return lhs.compareTo(rhs);
                }
            });


            android.util.Log.i(Consts.LOG_TAG, "PointOfInterestMgr.AddPois()...END");

        } catch (Exception ex) {
            Log.e("Error on ArUpdateDataWithLocationTask.AddPois, err: ", ex);
        }
    }

    private boolean AddToVisiblePoints(ArPointOfInterest point) {
        android.util.Log.i(Consts.LOG_TAG, "PointOfInterestMgr.AddToVisiblePoints. Point: " + point.Name);

        if (this.isCancelled())
            return false;

        if (VisiblePoints.contains(point))
            return false;

        if ((point.Type == 0) && (point.distance < Metrics.MinOverPointDistance)) {
            if (location.hasAccuracy()) {
                if ((point.distance * 1000) < location.getAccuracy()) {
                    location.setAltitude(point.altitude);//Changed: 3.0
                    overPoint = point;
                    return false;
                }
            } else {
                location.setAltitude(point.altitude);//Changed: 3.0
                overPoint = point;
                return false;
            }
        }

        final List<ArPointOfInterest> hiddedPoints = new ArrayList<>();
        final double filterVal = ((0.65) * (SummitDensity / 2));

        for (ArPointOfInterest tmpPoint : VisiblePoints) {

            if (((tmpPoint.heading + SummitDensity) > point.heading)
                    && (tmpPoint.distance < point.distance)) {
                if (Math.abs(tmpPoint.bearing - point.bearing) < ((tmpPoint.heading - point.heading) * filterVal)) {
                    android.util.Log.i(Consts.LOG_TAG, "Summit not vsible: " + point.Name + " hidden by: " + tmpPoint.Name);
                    return false;
                }
            }

            if ((tmpPoint.heading < (point.heading + SummitDensity))
                    && (tmpPoint.distance > point.distance)) {
                if (Math.abs(tmpPoint.bearing - point.bearing) < ((point.heading - tmpPoint.heading) * filterVal)) {
                    android.util.Log.i(Consts.LOG_TAG, "Summit hidded: " + tmpPoint.Name + " is back of: " + point.Name);
                    hiddedPoints.add(tmpPoint);
                }
            }
        }

        if (!selectedPoiIdFound) {
            selectedPoiIdFound = point.Id.equals(selectedPoiId);
        }

        VisiblePoints.add(point);

        //Remove hided points of interest
        for (ArPointOfInterest tmpPoint : hiddedPoints) {
            tmpPoint.Clean();
            VisiblePoints.remove(tmpPoint);
        }

        android.util.Log.i(Consts.LOG_TAG, "PointOfInterestMgr.AddToVisiblePoints. Added Point: " + point.Name + " , count: " + VisiblePoints.size());

        return true;
    }

    private ArRoute PrepareRouteWayPoints(Route route) {
        try {

            ArRoute arRoute = new ArRoute(route.Id, route.Name, Color.GREEN);

            if (route.Waypoints.size() > 1) {
                double distance;
                double altDif;
                double altDifCorrection = 0;
                double B;
                double disM;

                boolean previousWasToFar = false;
                int overWpIndex = -1;

                WayPoint wayPoint = route.GetNearestWaypoint(location);
                distance = LocationTools.Distance(location.getLatitude(), location.getLongitude(), wayPoint.latitude, wayPoint.longitude, 'K');
                if (distance < Metrics.MinOverPointDistance) {
                    overWpIndex = wayPoint.Index;
                    altDifCorrection = location.getAltitude() - (wayPoint.altitude + 1); // + 1 m of person's head altitude
                } else if (distance > Metrics.MAX_WAYPOINT_DISTANCE_OF_VIEW) {
                    //Log.i(Consts.LOG_TAG, "PrepareRouteWayPoints: ROUTE TOO FAR: " + route.Name);
                    return null;
                }

                double prevAltitude = ((route.Waypoints.get(0).altitude + route.Waypoints.get(1).altitude) / 2) + altDifCorrection;
                double alt;

                //CALCULATE IF IS ON VISION
                for (WayPoint tmpWp : route.Waypoints) {
                    if (isCancelled()) {
                        return null;
                    }

                    distance = LocationTools.Distance(location.getLatitude(), location.getLongitude(), tmpWp.latitude, tmpWp.longitude, 'K');
                    if (distance < Metrics.MAX_WAYPOINT_DISTANCE_OF_VIEW) {
                        ArWayPoint visibleWp = new ArWayPoint(tmpWp);
                        visibleWp.distance = distance;
                        visibleWp.GetSize();

                        alt = ((tmpWp.altitude + altDifCorrection) + prevAltitude) / 2;

//                            if (visibleWp.distance < Metrics.HorizontDistance)
//                                alt += (int) -Math.pow(((visibleWp.distance - Metrics.HorizontDistance) * 6), 2.0) * 3;

                        if (visibleWp.distance < Metrics.HorizontDistance)
                            alt += -(LocationTools.getDistanceScaleRatio(visibleWp.distance) * 2.0);

                        altDif = alt - location.getAltitude();
                        disM = distance * 1000;
                        B = Math.sqrt((altDif * altDif) + (disM * disM));

                        visibleWp.heading = (float) (Math.asin(altDif / B) * 180.0 / Math.PI);
                        visibleWp.bearing = (float) LocationTools.CalculateBearing(location, tmpWp.latitude, tmpWp.longitude);

                        arRoute.wayPoints.add(visibleWp);

                        prevAltitude = alt;
                        previousWasToFar = false;

                        if (visibleWp.Index == overWpIndex) {
                            arRoute.overWp = visibleWp;
                        }

                    } else if (previousWasToFar) {
                        if (arRoute.wayPoints.size() > 1) {
                            //Log.i(Consts.LOG_TAG, "PrepareRouteWayPoints: PREV WP TOO FAR: " + route.Name);
                            publishProgress();
                            return arRoute;
                        }
                    } else {
                        previousWasToFar = true;
                    }
                    //}
                }

                //Log.i(Consts.LOG_TAG, "PrepareRouteWayPoints: " + arRoute.getWayPoints().size());
            }

            publishProgress();
            return arRoute;

        } catch (Exception ex) {
            Log.e("Error on ArUpdateDataWithLocationTask.PrepareRouteWayPoints, err: ", ex);
        }

        return null;
    }
}


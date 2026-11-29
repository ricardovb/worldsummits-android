package ramLabs.namespace.common.arEngine.orientation;

import android.os.AsyncTask;
import android.os.Handler;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

import ramLabs.namespace.common.arEngine.ArEngine;
import ramLabs.namespace.common.arEngine.entities.ArPointOfInterest;
import ramLabs.namespace.common.arEngine.entities.ArRoute;
import ramLabs.namespace.common.arEngine.entities.ArWayPoint;
import ramLabs.namespace.common.util.Metrics;

class UpdateOrientationTask extends AsyncTask<Void, Void, Boolean> {

    private final Orientation _orientation;
    private final Handler _updatedHandler;

    private List<ArPointOfInterest> targetedPoints;
    private HashMap<String, ArRoute> targetedRoutes;
    private ArPointOfInterest onScopePoint = null;
    private ArPointOfInterest selectedPoint = null;
    private int floor;

    public UpdateOrientationTask(Orientation orientation, Handler updatedHandler) {
        super();
        _orientation = orientation;
        _updatedHandler = updatedHandler;
    }

    @Override
    protected Boolean doInBackground(Void... params) {
        Thread.currentThread().setName("UpdateOrientationTask");

        try {
            final float hCameraAngle = Metrics.HCameraAngle / (Metrics.ZoomRatio * 2);
            final float vCameraAngle = Metrics.VCameraAngle / Metrics.ZoomRatio;

            float bearingExtra = (_orientation.Bearing + hCameraAngle) % 360.0f;
            if (bearingExtra > hCameraAngle)
                bearingExtra = 0;

            final float bearing360 = (_orientation.Bearing + 360);

            floor = Metrics.CenterY - (int) ((_orientation.Heading / vCameraAngle) * Metrics.Height);

            targetedPoints = new ArrayList<>();
            targetedRoutes = new HashMap<>();

            double minLookDistance = 50 * Metrics.Density;
            double lookDist;
            boolean summitAdded;

            final boolean somePointSelected = !ArEngine.SelectedPointId.isEmpty();
            double distOfViewRatio = Metrics.DistanceOfView * Metrics.ZoomRatio;

            float visibility;

            //Log.i(Consts.LOG_TAG, Calendar.getInstance().getTimeInMillis() + " - " + "UpdateOrientation doInBackground pois start..");
            //CALCULATE IF IS ON VISION

            for (ArPointOfInterest point : ArEngine.VisiblePoints) {
                summitAdded = false;

                boolean isSelectedSummit = false;
                if (somePointSelected) {
                    isSelectedSummit = point.Id.equals(ArEngine.SelectedPointId);
                }

                point.drawX = -1;
                point.alpha = 0;

                visibility = ArPointOfInterest.GetVisibilityForPoiType(point.Type);
                if (point.Ascended) {
                    visibility *= 2.5f;
                }

                if (isSelectedSummit || (point.distance/distOfViewRatio < visibility)) {

                    if (point.bearing > _orientation.Bearing) {
                        if ((bearing360 - point.bearing) < 180) {
                            if ((bearing360 - point.bearing) < hCameraAngle) {
                                point.drawX = ((Metrics.CenterX - ((bearing360 - point.bearing) / hCameraAngle) * Metrics.CenterX)) + point.GetSize() / 2;

                                if ((point.drawX > 0) && (point.drawX <= Metrics.Width)) {
                                    targetedPoints.add(point);
                                    summitAdded = true;
                                }
                            } else if (isSelectedSummit) {
                                point.drawX = ((Metrics.CenterX - ((bearing360 - point.bearing) / hCameraAngle) * Metrics.CenterX)) + point.GetSize() / 2;
                            }
                        } else {
                            if ((point.bearing - _orientation.Bearing) < hCameraAngle) {
                                point.drawX = ((((point.bearing - _orientation.Bearing) / hCameraAngle) * Metrics.CenterX) + Metrics.CenterX) + point.GetSize() / 2;

                                if ((point.drawX > 0) && (point.drawX <= Metrics.Width)) {
                                    targetedPoints.add(point);
                                    summitAdded = true;
                                }
                            } else if (isSelectedSummit) {
                                point.drawX = ((((point.bearing - _orientation.Bearing) / hCameraAngle) * Metrics.CenterX) + Metrics.CenterX) + point.GetSize() / 2;
                            }
                        }
                    } else {
                        if ((_orientation.Bearing - point.bearing) < hCameraAngle) {
                            point.drawX = (Metrics.CenterX - (((_orientation.Bearing - point.bearing) / hCameraAngle) * Metrics.CenterX)) + point.GetSize() / 2;

                            if ((point.drawX > 0) && (point.drawX <= Metrics.Width)) {
                                targetedPoints.add(point);
                                summitAdded = true;
                            }
                        } else if (bearingExtra > point.bearing) {
                            point.drawX = ((((point.bearing - (bearingExtra - hCameraAngle)) / hCameraAngle) * Metrics.CenterX) + Metrics.CenterX) + point.GetSize() / 2;

                            if ((point.drawX > 0) && (point.drawX <= Metrics.Width)) {
                                targetedPoints.add(point);
                                summitAdded = true;
                            }
                        } else if (isSelectedSummit) {
                            if ((_orientation.Bearing - point.bearing) > 180) {
                                point.drawX = (Metrics.CenterX + (((360 - (_orientation.Bearing - point.bearing)) / hCameraAngle) * Metrics.CenterX)) + point.GetSize() / 2;
                            } else {
                                point.drawX = (Metrics.CenterX - (((_orientation.Bearing - point.bearing) / hCameraAngle) * Metrics.CenterX)) + point.GetSize() / 2;
                            }
                        }
                    }

                    if (isSelectedSummit || summitAdded) {
                        point.drawY = (floor - ((point.heading / vCameraAngle) * Metrics.Height));
                        point.prepareBitmaps();

                        point.alpha = (int)(255 * (1f - (point.distance / (distOfViewRatio * visibility * 2f))));
                        if (point.alpha < 120) { point.alpha = 120; }

                        if (isSelectedSummit) {
                            selectedPoint = point;
                            targetedPoints.remove(point);
                        } else {
                            lookDist = Math.sqrt(((point.drawX - Metrics.CenterX) * (point.drawX - Metrics.CenterX)) + ((point.drawY - Metrics.CenterY) * (point.drawY - Metrics.CenterY)));
                            if (lookDist < minLookDistance) {
                                onScopePoint = point;
                                minLookDistance = lookDist;
                            }
                        }
                    }
                }
            }

            if (ArEngine.VisibleRoutes != null) {
                if (minLookDistance > 15 * Metrics.Density)
                    minLookDistance = 15 * Metrics.Density;

                //CALCULATE IF IS ON VISION

                ArRoute route;
                String onScopeRouteId = "";
                ArWayPoint onScopeWayPoint = null;
                int overWpIdx;

                distOfViewRatio = Metrics.HorizontDistance * Metrics.ZoomRatio;

                for (String routeId : ArEngine.VisibleRoutes.keySet()) {

                    route = ArEngine.VisibleRoutes.get(routeId).clone();
                    overWpIdx = (route.overWp != null) ? route.overWp.Index : -1;

                    for (ArWayPoint wayPoint : ArEngine.VisibleRoutes.get(routeId).wayPoints) {

                        if (wayPoint.Index == overWpIdx) {

                            wayPoint.drawY = Metrics.Height * 1.5f;
                            wayPoint.drawX = Metrics.CenterX;
                            route.wayPoints.add(wayPoint);

                        } else {

                            if  (wayPoint.distance/distOfViewRatio < 0.5) {

                                wayPoint.drawY = (ArEngine.Floor - ((wayPoint.heading / vCameraAngle) * Metrics.Height));

                                wayPoint.alpha = (int) (255 * (1f - (wayPoint.distance / distOfViewRatio)));
                                if (wayPoint.alpha < 25) {
                                    wayPoint.alpha = 25;
                                }

                                if (wayPoint.bearing > _orientation.Bearing) //tmpbear= 345, wabear= 354, bearing360= 705, 351
                                {
                                    if ((bearing360 - wayPoint.bearing) < 180) {
                                        wayPoint.drawX = ((Metrics.CenterX - ((bearing360 - wayPoint.bearing) / hCameraAngle) * Metrics.CenterX));
                                        route.wayPoints.add(wayPoint);
                                    } else {
                                        wayPoint.drawX = ((((wayPoint.bearing - _orientation.Bearing) / hCameraAngle) * Metrics.CenterX) + Metrics.CenterX);
                                        route.wayPoints.add(wayPoint);
                                    }
                                } else {
                                    if ((_orientation.Bearing - wayPoint.bearing) < 180) {
                                        wayPoint.drawX = (Metrics.CenterX - (((_orientation.Bearing - wayPoint.bearing) / hCameraAngle) * Metrics.CenterX));
                                        route.wayPoints.add(wayPoint);
                                    } else {
                                        wayPoint.drawX = Metrics.CenterX + (((360 - (_orientation.Bearing - wayPoint.bearing)) / hCameraAngle) * Metrics.CenterX);
                                        route.wayPoints.add(wayPoint);
                                    }
                                }

                                lookDist = Math.sqrt(((wayPoint.drawX - Metrics.CenterX) * (wayPoint.drawX - Metrics.CenterX)) + ((wayPoint.drawY - Metrics.CenterY) * (wayPoint.drawY - Metrics.CenterY)));
                                if (lookDist < minLookDistance) {
                                    onScopeRouteId = routeId;
                                    onScopeWayPoint = wayPoint;
                                    minLookDistance = lookDist;
                                    onScopePoint = null;
                                }
                            }

                        }
                    }

                    if (route.wayPoints.size() > 1) {
                        targetedRoutes.put(routeId, route);
                        //Log.i(Consts.LOG_TAG, "VisibleRoute: " + routeId + " count: " + wayPoints.size());
                    }
                }

                if (!onScopeRouteId.isEmpty() && targetedRoutes.containsKey(onScopeRouteId) && (onScopeWayPoint != null)) {
                    targetedRoutes.get(onScopeRouteId).onScopeWayPoint = onScopeWayPoint;
                } else if (onScopePoint != null) {
                    targetedPoints.remove(onScopePoint);
                }
            }
        } catch (Exception ex) {
            //Log.e(TAG, "UpdateOrientationTask doInBackground error: " + ex.getMessage());
        }

        //Log.i(Consts.LOG_TAG, Calendar.getInstance().getTimeInMillis() + " - " + "UpdateOrientation doInBackground FINISHED..");
        return true;
    }

    @Override
    protected void onPostExecute(Boolean result) {
        try {
            //Log.i(Consts.LOG_TAG, Calendar.getInstance().getTimeInMillis() + " - " + "UpdateOrientationTask onPostExecute...");

            OrientationEngine.WorkInProgress = false;

            if (isCancelled()) {
                return;
            }

            ArEngine.TargetedPoints = targetedPoints;
            ArEngine.TargetedRoutes = targetedRoutes;
            ArEngine.OnScopePoint = onScopePoint;
            ArEngine.SelectedPoint = selectedPoint;
            ArEngine.Floor = floor;

            //Log.i(Consts.LOG_TAG, Calendar.getInstance().getTimeInMillis() + " - " + "UpdateOrientationTask pre sendEmptyMessage...");

            if (_updatedHandler != null) {
                _updatedHandler.sendEmptyMessage(0);
            }

            //Log.i(Consts.LOG_TAG, Calendar.getInstance().getTimeInMillis() + " - " + "UpdateOrientationTask executed... " + result.TargetedRoutes.size() + " tarjeted waypoints.");
        } catch (Exception ex) {
            //Log.e(TAG, "UpdateOrientationTask onPostExecute error: " + ex.getMessage());
        }
    }
}

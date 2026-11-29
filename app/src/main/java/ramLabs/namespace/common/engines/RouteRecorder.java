package ramLabs.namespace.common.engines;

import android.content.SharedPreferences;
import android.location.Location;
import android.os.Handler;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;

import ramLabs.namespace.common.engines.location.PointOfInterestMgr;
import ramLabs.namespace.common.entities.PointOfInterest;
import ramLabs.namespace.common.entities.Route;
import ramLabs.namespace.common.entities.WayPoint;
import ramLabs.namespace.common.util.LocationTools;
import ramLabs.namespace.common.util.Log;
import ramLabs.namespace.common.util.Metrics;
import worldsummits.ramLabs.namespace.R;
import worldsummits.ramLabs.namespace.WSApplication;

public class RouteRecorder {

    private static RouteRecorder _instance;

    private Route _walkedRoute;

    public Location LastLocation;
    private boolean HasCoverage = false;
    private boolean _isRecording = false;
    //	private boolean _isRecovering = false;
    private boolean _isReadyForRecording = false;
    private boolean _isReadyForLocating = false;
    private boolean _isCountingElapsedTime = false;
    private final int MaxElapsedSeconds = 120; //Max Second for waiting to precise accuracy before showing no location avaliable
    private int ElapsedSeconds = 0; //Seconds waited for precise acurracy
    public int CurrentAcurracy = -1;
    private final List<PointOfInterest> LatestPoints = new ArrayList<>();
    private final HashMap<String, Integer> _followingSectorIds = new HashMap<>(); // Key: SectorRouteId, Value: Waypoint index
    private double _latPoiDistance = 0.0;
    private WayPoint nextWaypoint = null;
    private long LastSaveMilis = 0;

    private Handler wsApiHandler = new Handler();

    private RouteRecorder() {
    }

    public static RouteRecorder GetInstance() {
        if (_instance == null)
            _instance = new RouteRecorder();

        return _instance;
    }

    public void ConnectHandler(Handler handler) {
        wsApiHandler = handler;
    }

    public Route GetWalkedRoute() {
        return _walkedRoute;
    }

    private void SetRecordingIdSetting(String routeId) {
        try {
            SharedPreferences.Editor editor = WSApplication.AppSharedPrefs.edit();

            if (routeId != null)
                editor.putString("RecordingRouteId", routeId);
            else
                editor.remove("RecordingRouteId");

            editor.apply();
        } catch (Exception ex) {
            Log.e("RouteRecorder.SaveOnLocal Error: " + ex.getMessage());
        }
    }

    public PointOfInterest StartRecording(Route routeToContinue) {
        _walkedRoute = routeToContinue;
        _isRecording = true;
//		_isRecovering = false;
        SetRecordingIdSetting(null);

        if (LastLocation != null) {
            if (routeToContinue != null) {
                if (Calendar.getInstance().getTimeInMillis() - routeToContinue.EndMilis > Metrics.MinRestTime) {
                    _walkedRoute.AddRestTime(null, Calendar.getInstance().getTimeInMillis());
                }

                RemoveLastDescLine("");
            }

            PointOfInterest overPoi = AddWaypointToWalkedRoute(LastLocation, HasCoverage, Calendar.getInstance().getTimeInMillis());

            SetRecordingIdSetting(_walkedRoute.Id);

            return overPoi;
        }

        return null;
    }

//	public void Recover()
//	{
//		Route abortedRoute = RouteManager.getInstance().GetRoute(StoredRecordingRouteId ());
//
//		if (abortedRoute != null)
//		{
//			StartRecording (abortedRoute);
//		}
//		else
//		{
//			SetRecordingIdSetting (null);
//			_isRecovering = false;
//		}
//	}

    public int SetPoiOnRouteDescription(WayPoint waypoint) {
        if (waypoint.PointInfo != null) {
            String restText = "";
            if (waypoint.LastRestMilis > 0)
                restText = " ( " + Metrics.GetTimeStampText(waypoint.LastRestMilis, false) + " )";

            if (_walkedRoute.LastDescriptionIdx <= waypoint.Index)
                return AppendToRouteDesc(Metrics.GetTimeStampText(waypoint.Milis - _walkedRoute.StartMilis, true) + " - " + waypoint.PointInfo.GetName() + restText, _walkedRoute.LastDescriptionIdx == waypoint.Index, waypoint.Index);
        }

        return -1;
    }

    public int AppendToRouteDesc(String text, boolean replaceLastLine, int index) {
        try {
            if (_walkedRoute != null) {
                if (!_walkedRoute.Description.equals("")) {
                    if (_walkedRoute.Description.contains(text))
                        return _walkedRoute.LastDescriptionIdx * -1;

                    if (!_walkedRoute.Description.endsWith("\n"))
                        _walkedRoute.Description += "\n";
                }

                if (replaceLastLine)
                    RemoveLastDescLine(text.substring(0, 2));

                _walkedRoute.Description += text + "\n";

                if (index > -2)
                    return EditRouteDesc(_walkedRoute.Name, _walkedRoute.Description, _walkedRoute.Dificulty, index, false);
            }

        } catch (Exception ex) {
            Log.e("AppendToRouteDesc Error: " + ex.getMessage());
        }

        return 0;
    }

    private void RemoveLastDescLine(String searchStr) {
        try {
            if (!_walkedRoute.Description.equals("")) {
                if (_walkedRoute.Description.endsWith("\n"))
                    _walkedRoute.Description = _walkedRoute.Description.substring(0, _walkedRoute.Description.lastIndexOf("\n"));

                if (!searchStr.equals("")) {
                    if (_walkedRoute.Description.substring(_walkedRoute.Description.lastIndexOf("\n"), _walkedRoute.Description.length() - 1).startsWith(searchStr))
                        _walkedRoute.Description = _walkedRoute.Description.substring(0, _walkedRoute.Description.lastIndexOf("\n")) + "\n";
                    else
                        _walkedRoute.Description += "\n";
                } else if (_walkedRoute.Description.contains("\n"))
                    _walkedRoute.Description = _walkedRoute.Description.substring(0, _walkedRoute.Description.lastIndexOf("\n")) + "\n";
            }
        } catch (Exception ex) {
            Log.e("RemoveLastDescLine Error: " + ex.getMessage());
        }
    }

    public int EditRouteDesc(String name, String desc, int dificulty, int index, boolean saveAfterEdit) {
        if (_walkedRoute != null) {
            if (_walkedRoute.Waypoints.size() > 0) {
                _walkedRoute.Name = name;
                _walkedRoute.Description = desc;
                _walkedRoute.Dificulty = dificulty;

                if (index > -1)
                    _walkedRoute.LastDescriptionIdx = index;

                if ((_walkedRoute.Waypoints.size() > 1) && saveAfterEdit) {
                    RouteManager.GetInstance().SaveRoute(_walkedRoute);
                    LastSaveMilis = Calendar.getInstance().getTimeInMillis();
                }

                return _walkedRoute.LastDescriptionIdx;
            }
        }

        return 0;
    }

    public void CommitRouteChanges() {
        RouteManager.GetInstance().SaveRoute(_walkedRoute);
        LastSaveMilis = Calendar.getInstance().getTimeInMillis();
    }

    public boolean StopRecording() {
//		_isRecovering = false;
        _isRecording = false;
        SetRecordingIdSetting(null);

        if (_walkedRoute != null) {
            if (_walkedRoute.Waypoints.size() > 1) {
                WayPoint lastWp = _walkedRoute.Waypoints.get(_walkedRoute.Waypoints.size() - 1);

                if (lastWp.PointInfo != null) {
                    SetPoiOnRouteDescription(lastWp);
                } else if (lastWp.LastRestMilis > 0) {
                    if ((_walkedRoute.LastDescriptionIdx <= lastWp.Index) || (lastWp.Index == 0))
                        AppendToRouteDesc(Metrics.GetTimeStampText(lastWp.Milis - _walkedRoute.StartMilis, true) + " - " + WSApplication.AppContext.getString(R.string.tracker_rest) + " " + Metrics.GetTimeStampText(lastWp.LastRestMilis, false), false, -2);
                }

                AppendToRouteDesc(Metrics.GetTimeStampText(_walkedRoute.EndMilis - _walkedRoute.StartMilis, true) + " - " + WSApplication.AppContext.getString(R.string.tracker_enddate), false, -2);

                _walkedRoute.Finalize();

                RouteManager.GetInstance().SaveRoute(_walkedRoute);
                LastSaveMilis = Calendar.getInstance().getTimeInMillis();

                return true;
            }
        }

        return false;
    }

    public boolean IsRecording() {
        return _isRecording;
    }

    public boolean IsUserResting() {
        return _walkedRoute != null && _walkedRoute.IsOnRest;
    }

//	public boolean IsRecovering ()
//	{
//		return _isRecovering;
//	}

//	public boolean MustRecover ()
//	{
//		return ((!_isRecording || _isRecovering) && (StoredRecordingRouteId () != null));
//	}

//    public void StartRecover() {
////		_isRecovering = true;
//        SetLocatingEnabled();
//        _isReadyForRecording = true;
//    }

//	private String StoredRecordingRouteId ()
//	{
//		if (WSApplication.AppSharedPrefs.contains("RecordingRouteId"))
//			return WSApplication.AppSharedPrefs.getString("RecordingRouteId", null);
//		
//		return null;
//	}

    public boolean IsReadyForRecording() {
        return _isReadyForRecording;
    }

    public void SetRecordingDisabled() {
        _isReadyForRecording = false;
        _isReadyForLocating = false;
        Log.i("RouteRecorder: Locating Disabled ....");
    }

    public void SetLocatingEnabled() {
        _isReadyForLocating = true;
        Log.i("RouteRecorder: Locating Enabled ....");
    }

    public boolean IsReadyForLocating() {
        return _isReadyForLocating;
    }

    public void NotifyNewAccuracy(Location newLocation) {
        if ((newLocation.hasAccuracy()) && (!_isRecording)) {
            CurrentAcurracy = (int) newLocation.getAccuracy();

            LastLocation = newLocation;

            if (CurrentAcurracy < 1000)
                PointOfInterestMgr.GetInstance().GetAreaPois(newLocation, Metrics.AreaDistanceOfView, null);

            wsApiHandler.sendEmptyMessage(2);
        }
    }

    public int GetRestingTime()//Changed 3.1
    {
        int restTime = MaxElapsedSeconds - ElapsedSeconds;
        if (restTime < 0)
            restTime = 0;

        return restTime;
    }

    public void ResetElapsedSeconds()//Changed 3.1
    {
        ElapsedSeconds = 0;
        CurrentAcurracy = -1;
        _isCountingElapsedTime = true;
        LatestPoints.clear();
    }

    public void NotifyTimeElapsed()//Changed 3.1
    {
        if (_isCountingElapsedTime && !_isReadyForRecording && IsReadyForLocating()) {
            ElapsedSeconds++;
            if (ElapsedSeconds == MaxElapsedSeconds)
                wsApiHandler.sendEmptyMessage(-5); //Show wait time expired, no location
            else
                wsApiHandler.sendEmptyMessage(3);
        }
    }

    public void NotifyListeners(int what)//Changed 3.1
    {
        if (what < 0)
            _isCountingElapsedTime = false;

        wsApiHandler.sendEmptyMessage(what);
    }

    private static boolean isOnAddProcess = false;

    public PointOfInterest AddWaypointToWalkedRoute(Location newLocation, boolean hasCoverage, long milis) {
        PointOfInterest ascendedPoi = null;

        if (isOnAddProcess) {
            Log.i("Location discarted WS API is ON ADD PROCCESS!!!");
            return null;
        }

        try {
            isOnAddProcess = true;

            if (newLocation.getAltitude() < 1) {
                Log.d("Location discarted getAltitude: " + newLocation.getAltitude());

                isOnAddProcess = false;
                return null;
            }

            if (!_isRecording) {
                LastLocation = newLocation;
                HasCoverage = hasCoverage;
                _isReadyForRecording = true;
                CurrentAcurracy = (int) newLocation.getAccuracy();//Changed 3.1

                PointOfInterestMgr.GetInstance().GetAreaPois(newLocation, Metrics.AreaDistanceOfView, null);

                wsApiHandler.sendEmptyMessage(1);

                isOnAddProcess = false;
                return null;
            }

            //Log.d("AddWaypointToWalkedRoute ....");

            if (_walkedRoute == null) {
                _walkedRoute = Route.GetNewWalkedRoute();
                Log.i("WALKED ROUTE CREATED .... Id: " + _walkedRoute.Id);

                if (CurrentAcurracy == -1)
                    CurrentAcurracy = (int) newLocation.getAccuracy(); //Changed 3.1
            }

            if (_walkedRoute.ContainsWaypoints()) {
                //CHECK IF IS TO NEAR LOCATION, DISCARD OR SET REST TIME
                WayPoint lastWp = _walkedRoute.GetLastWaypoint();

                double minDistance = Metrics.MinOverPointDistance;
                if (!_walkedRoute.IsOnRest)
                    minDistance = Metrics.CropValue(((double) (CurrentAcurracy + newLocation.getAccuracy()) / 4000), Metrics.MinWayPointDistance, Metrics.MinOverPointDistance);

                if (LocationTools.Distance(newLocation.getLatitude(),
                        newLocation.getLongitude(),
                        lastWp.latitude,
                        lastWp.longitude, 'K') < minDistance) {
                    final double desnivel = (int) Math.abs(newLocation.getAltitude() - _walkedRoute.Altitude) / 1000.0;

                    if (desnivel < minDistance * 2f) {
                        if (milis - lastWp.Milis > Metrics.MinRestTime) {
                            Log.i("Rest mode ON, restTime sec: " + (milis - _walkedRoute.Waypoints.get(_walkedRoute.Waypoints.size() - 1).Milis) / 1000 + " Lidx: " + lastWp.Index);
                            _walkedRoute.AddRestTime(newLocation, milis);
                        }
                        else
                        {
                            // Discarded location
                            Log.i("Location discarded distance: TOO NEAR, desnivel: " + desnivel + ", vs: " + minDistance + " Lidx: " + lastWp.Index);
                        }

                        if ((LastSaveMilis + Metrics.MinRestTime) < Calendar.getInstance().getTimeInMillis()) {
                            RouteManager.GetInstance().SaveRoute(_walkedRoute);
                            LastSaveMilis = Calendar.getInstance().getTimeInMillis();
                        }

                        wsApiHandler.sendEmptyMessage(0);

                        isOnAddProcess = false;
                        return null;
                    }
                }

                lastWp.IsOver = false;
            }

            //LOCATION IS VALID, LETS TRY ADD IT TO ROUTE
            WayPoint waypoint = new WayPoint(newLocation.getLatitude(),
                    newLocation.getLongitude(),
                    (int) newLocation.getAltitude(),
                    _walkedRoute.Waypoints.size());

            if (milis <= 0)
                milis = Calendar.getInstance().getTimeInMillis();

            waypoint.Milis = milis;
            waypoint.IsOver = true;
            waypoint.HasCoverage = hasCoverage;
            waypoint.Accuracy = (int) newLocation.getAccuracy();

            boolean doChecks = true;

            PointOfInterest poi = PointOfInterestMgr.GetInstance().GetOverPoint(newLocation, (double) ((float) CurrentAcurracy + newLocation.getAccuracy()) / 1000.0f);
            if (poi != null) {
                ClearLatestAscendedPoints(waypoint);

                if (!LatestPoints.contains(poi)) {
//					waypoint.latitude = poi.latitude;
//					waypoint.Longitude = poi.Longitude;
                    waypoint.SolveAltitudeError(poi.altitude - waypoint.altitude);
                    waypoint.PointInfo = poi;
                    LatestPoints.add(poi);
                    ascendedPoi = poi;
                    _latPoiDistance = LocationTools.Distance(waypoint.latitude, waypoint.longitude, poi.latitude, poi.longitude, 'K');
                    doChecks = false;
                } else {
                    WayPoint latestWayPoint = null;
                    int i = _walkedRoute.Waypoints.size() - 1;
                    while ((i > -1) && (latestWayPoint == null)) {
                        WayPoint iwayPoint = _walkedRoute.Waypoints.get(i);

                        if (iwayPoint.PointInfo != null) {
                            if (iwayPoint.PointInfo.Id.equals(poi.Id))
                                latestWayPoint = iwayPoint;
                        }

                        i--;
                    }

                    if (latestWayPoint != null) {
                        if ((_walkedRoute.Waypoints.size() + 1 - latestWayPoint.Index) < 15) {
                            double newPoiDistance = LocationTools.Distance(waypoint.latitude, waypoint.longitude, poi.latitude, poi.longitude, 'K');

                            if (newPoiDistance < _latPoiDistance) {
                                latestWayPoint.PointInfo = null;
                                waypoint.PointInfo = poi;
                                waypoint.SolveAltitudeError(poi.altitude - waypoint.altitude);

                                _latPoiDistance = newPoiDistance;
                                doChecks = false;
                            }
                        }
                    }
                }
            }

            if (_walkedRoute.AddWaypoint(waypoint, doChecks)) {
                //Log.i("Location ADDED!!!");

                if (_walkedRoute.EndMilis == milis) {
                    newLocation.setLatitude(_walkedRoute.Waypoints.get(_walkedRoute.Waypoints.size() - 1).latitude);
                    newLocation.setLongitude(_walkedRoute.Waypoints.get(_walkedRoute.Waypoints.size() - 1).longitude);
                    newLocation.setAltitude(_walkedRoute.Waypoints.get(_walkedRoute.Waypoints.size() - 1).altitude);

                    LastLocation = newLocation;

                    HasCoverage = hasCoverage;
                    CurrentAcurracy = (int) LastLocation.getAccuracy();
                    
                    updateFollowingSectors();
                }

                if (((_walkedRoute.Waypoints.size() % 10) == 0) || (ascendedPoi != null)) {
                    ClearLatestAscendedPoints(waypoint);//Changed 3.1

                    //Store route
                    if ((LastSaveMilis + Metrics.MinSaveRoutePeriod) < Calendar.getInstance().getTimeInMillis()) {
                        RouteManager.GetInstance().SaveRoute(_walkedRoute);
                        LastSaveMilis = Calendar.getInstance().getTimeInMillis();
                    }
                }

                //BUGGY CODE BarometerEngine.SetPreciseAltitude
//	        	if (BarometerEngine.IsReady() && (_walkedRoute.Waypoints.size() > 1))
//	        	{
//	        		if (_walkedRoute.Waypoints.get(_walkedRoute.Waypoints.size() - 2).PointInfo != null)
//	        			BarometerEngine.SetPreciseAltitude(_walkedRoute.Waypoints.get(_walkedRoute.Waypoints.size() - 2).PointInfo.Altitude);
//	        	}

                wsApiHandler.sendEmptyMessage(0);
            }

            System.gc();

        }
        catch (Exception ex)
        {
            wsApiHandler.sendEmptyMessage(0);
            Log.e("AddWaypointToWalkedRoute Error: ", ex);
        }

        isOnAddProcess = false;
        return ascendedPoi;
    }

    private void updateFollowingSectors() {

        _followingSectorIds.clear();

        if (LastLocation != null) 
        {
            List<Route> locationSectors = SectorManager.GetInstance().getLocationSectors (LastLocation.getLatitude(), LastLocation.getLongitude());

            for (Route sector : locationSectors)
            {
                WayPoint wayPoint = sector.GetNearestWaypoint(LastLocation);
                if (wayPoint != null)
                {
                    if (LocationTools.Distance(wayPoint.latitude, wayPoint.longitude, LastLocation.getLatitude(), LastLocation.getLongitude(), 'K') < 0.04f)
                    {
                        _followingSectorIds.put(sector.Id, wayPoint.Index);
                    }
                }
            }
        }
        
    }

    public HashMap<String, Integer> getFollowingSectorIds() {
        return _followingSectorIds;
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

    public void AddPoiToWalkedRoute(PointOfInterest poi) {
        try {
            if (_walkedRoute != null) {
                if (_walkedRoute.ContainsWaypoints()) {
                    if (!LatestPoints.contains(poi)) {
                        LatestPoints.add(poi);
                        _walkedRoute.GetLastWaypoint().PointInfo = poi;
                        PointOfInterestMgr.GetInstance().AddSuggestedPoi(poi);
                    }
                }
            }
        } catch (Exception ex) {
            Log.e("AddPoiToWalkedRoute Error: ", ex);
        }
    }

    public void ResetRollbackWayPoint() {
        nextWaypoint = null;
    }

    public WayPoint GetRollbackWayPoint() {
        double lookDistance = (_walkedRoute.Velocity / 3600) * 15; //Distancia recorrida en km durante 15 secs
        if (lookDistance < 0.025)
            lookDistance = 0.025;
        if (lookDistance > 0.08)
            lookDistance = 0.08;

        double distance, minDistance = 99999;
        int minIndex = 999999;

        WayPoint tmpNextWaypoint = null;
        WayPoint minDistanceWaypoint = null;

        if (nextWaypoint != null) {
            // Check if im getting away from nextWaypoint
            distance = LocationTools.Distance(LastLocation.getLatitude(), LastLocation.getLongitude(), nextWaypoint.latitude, nextWaypoint.longitude, 'K');
            if ((distance > lookDistance * 1.5f))
                nextWaypoint = null;
        }

        for (WayPoint wayPoint : _walkedRoute.Waypoints) {
            distance = LocationTools.Distance(LastLocation.getLatitude(), LastLocation.getLongitude(), wayPoint.latitude, wayPoint.longitude, 'K');
            if ((distance < lookDistance) && !wayPoint.IsOver) {
                if (wayPoint.Index < minIndex) {
                    tmpNextWaypoint = wayPoint;
                    minIndex = wayPoint.Index;
                }
            }

            if (distance < minDistance) {
                minDistance = distance;
                minDistanceWaypoint = wayPoint;
            }
        }

        if (tmpNextWaypoint == null)
            tmpNextWaypoint = minDistanceWaypoint;

        if (nextWaypoint != null) {
            if ((tmpNextWaypoint != null) && (tmpNextWaypoint.Index < nextWaypoint.Index))
                nextWaypoint = tmpNextWaypoint;
        } else
            nextWaypoint = tmpNextWaypoint;

        return nextWaypoint;
    }
}
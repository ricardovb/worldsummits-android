package ramLabs.namespace.common.entities;

import android.graphics.Color;
import android.graphics.RectF;
import android.location.Location;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;

import ramLabs.namespace.common.util.LocationTools;
import ramLabs.namespace.common.util.Metrics;

//import android.util.Log;
//import worldsummits.ramLabs.namespace.Consts;

public class Route {

    public final String Id;
    public String Name;
    public String Description = "";
    public int Dificulty = 0;
    public int AvgWpPrecision = -1;
    public String RouteAscentId = "";
    public final List<WayPoint> Waypoints;
    public boolean IsActive = false;
    public boolean IsSector = false;
    public boolean Selected = false;
    private boolean Uploaded = true;
    public boolean IsOnRest = false;
    public boolean HasCoverage = false;
    private final boolean BarometerUsed = false;
    public int UploadStep = 0;
    private int WaypointSendedIdx = 0;
    private int WaypointsPending = 0;

    public double TotalDistance = 0;
    public double MinLat = 400;
    public double MaxLat = -400;
    public double MinLng = 400;
    public double MaxLng = -400;
    public long StartMilis = 0;
    public long EndMilis = 0;
    public long TotalRestTime = 0;
    public int LastDescriptionIdx = -1;

    public int Altitude = 0;
    private float avgAltitude = 0;
    public int MaxAltitude = 0;
    public int MinAltitude = 10000;
    public int DesnivelPos = 0;
    public int DesnivelNeg = 0;

    public double Velocity = 0;
    public double MaxVelocity = 0;
    public double AvgVelocity = 0;

    public double AltitudeGain = 0;
    public double MaxAltitudeGain = 0;
    public double AvgAltitudeGain = 0;

    private double AltitudeLoss = 0;
    private double MaxAltitudeLoss = 0;
    private double AvgAltitudeLoss = 0;

    private int AvgsVelCount = 0;
    private int AvgsAltCount = 0;
    private int AvgsAltLossCount = 0;

    private int preciseKnownAltiude = 0;
    private float altitudeError = 0f;
    private int lastPoiIdx = -1;

    public int LocationErrors = 0;
    public int RouteColor = -1;

    private int lastSmoothIdx = 0;

    public int NumImages = -1;
    public List<Photo> Images; //Changed: 3.1

    public HashMap<String, Integer> PoiIdexes; // Map POI Id , WpIdx

    //CONSTRUCTORS
    private Route(CharSequence id, CharSequence name) {
        Id = id.toString();
        Name = name.toString();
        Waypoints = new ArrayList<>();
        Images = new ArrayList<>();
        PoiIdexes = new HashMap<>();

        RouteColor = _routeColors[_colorIdx % _routeColors.length];
        _colorIdx++;
    }

    public Route(CharSequence name, List<WayPoint> wayPoints) { //Changed: 3.1
        Id = java.util.UUID.randomUUID().toString();
        Name = name.toString();
        Waypoints = new ArrayList<>();
        Images = new ArrayList<>();
        PoiIdexes = new HashMap<>();

        for (WayPoint wayPoint : wayPoints) {
            AddWaypoint(wayPoint, false);
        }

        RouteColor = _routeColors[_colorIdx % _routeColors.length];
        _colorIdx++;

        System.gc();
    }

    //GETTERS
    public boolean IsUploaded() //Changed: 3.1
    {
        for (Photo image : Images) {
            if (!image.Uploaded)
                return false;
        }

        return Uploaded;
    }

    public boolean HasDuration() //Changed: 3.2
    {
        return (EndMilis - StartMilis) > 0;
    }

    public boolean containsLocation(double latitude, double longitude) {
        final double latDiff = (MaxLat - MinLat) / 2.0;
        final double lonDiff = (MaxLng - MinLng) / 2.0;
        final RectF sectorArea = LocationTools.getArea(MaxLat + latDiff, MinLng - lonDiff, MinLat - latDiff, MaxLng + lonDiff);
        return LocationTools.AreaContains(sectorArea, latitude, longitude);
    }

    public WayPoint GetNearestWaypoint(Location location) {
        WayPoint nearestWayPoint = null;

        double minDistance = 50000;
        double distance;

        //CALCULATE IF IS ON VISION
        for (WayPoint wayPoint : Waypoints) {
            distance = LocationTools.Distance(location.getLatitude(), location.getLongitude(), wayPoint.latitude, wayPoint.longitude, 'K');
            if (distance < minDistance) {
                minDistance = distance;
                nearestWayPoint = wayPoint;
            }
        }

        return nearestWayPoint;
    }

    public WayPoint GetLastWaypoint() {
        if (Waypoints.size() > 0) {
            return Waypoints.get(Waypoints.size() - 1);
        }

        return null;
    }

    public boolean ContainsWaypoints() {
        return Waypoints.size() > 0;
    }

    public void SetRouteAsUploaded() {
        UploadStep = 4;
        Uploaded = true;
    }

    public void SetRouteAsNotUploaded() {
        UploadStep = 0;
        Uploaded = false;
    }

    private boolean HasSegments() {
        return Waypoints.size() > 2;
    }

    private boolean IsShortRoute() {
        return TotalDistance < Metrics.MinWayPointDistance * 6;
    }

    public boolean StartsWithPoi() {
        return Waypoints.size() > 0 && Waypoints.get(0).PointInfo != null;

    }

    public long GetTotalRestTime(boolean isRecording) {
        if (isRecording) {
            WayPoint lastWp = GetLastWaypoint();

            if (lastWp != null) {
                if (lastWp.LastRestMilis > 0)
                    return (Calendar.getInstance().getTimeInMillis() - lastWp.Milis) + (TotalRestTime - lastWp.LastRestMilis);
            }
        }

        return TotalRestTime;
    }

    public long GetWalkedTime(boolean isRecording) {
        WayPoint lastWp = GetLastWaypoint();

        if (lastWp != null) {
            if (lastWp.LastRestMilis > 0)
                return (lastWp.Milis - StartMilis) - (TotalRestTime - lastWp.LastRestMilis);
        }

        if (isRecording)
            return (Calendar.getInstance().getTimeInMillis() - StartMilis) - TotalRestTime;
        else
            return (EndMilis - StartMilis) - TotalRestTime;
    }

    public long GetEstimation(double followedWpDistance) {
        final double currentSpeed = AvgVelocity * 0.4f + Velocity * 0.6f;
        if (currentSpeed < 0.25)
            return -1;

        if ((followedWpDistance / currentSpeed > 0.0014f) && (followedWpDistance / currentSpeed < 24f))
            return (long) ((followedWpDistance / currentSpeed) * 3600000);
        else
            return -1;
    }


    //SETTERS
    public boolean AddWaypoint(WayPoint wayPoint, boolean doChecks) {
        if (ContainsWaypoints()) {
            if ((wayPoint.Milis > EndMilis) || (EndMilis == 0)) {
                WayPoint lastWp = GetLastWaypoint();

                double distance = LocationTools.Distance(wayPoint.latitude,
                        wayPoint.longitude,
                        lastWp.latitude,
                        lastWp.longitude, 'K');

                if ((wayPoint.PointInfo != null) && (lastWp.PointInfo != null) && (lastWp.PointInfo.Id.equals(wayPoint.PointInfo.Id))) {
                    wayPoint.PointInfo = null;
                }

                //do checks
                if (doChecks) {
                    if ((wayPoint.PointInfo == null) && (wayPoint.AltitudeError == 0)) {
                        final float AvgsRatio = 0.15f;

                        if (altitudeError == 0)
                            avgAltitude = (int) (((float) wayPoint.altitude * AvgsRatio) + (avgAltitude * (1 - AvgsRatio)));
                        else
                            avgAltitude = (int) (((float) wayPoint.altitude * AvgsRatio) + ((avgAltitude - altitudeError) * (1 - AvgsRatio)));

                        wayPoint.altitude = (int) avgAltitude;
                    }
//					else
//						avgAltitude = wayPoint.PointInfo.altitude;
                    else if (wayPoint.AltitudeError != 0) {
                        final float AvgsRatio = 0.35f;
                        avgAltitude = (((float) wayPoint.altitude * AvgsRatio) + ((avgAltitude - altitudeError) * (1 - AvgsRatio)));
                        wayPoint.altitude = (int) avgAltitude;
                        wayPoint.AltitudeError = (int) (wayPoint.AltitudeError + altitudeError) / 2;
                    }

                    wayPoint = GetSolvedAltitude(wayPoint);
                }

                TotalDistance += distance;

                final int desn = wayPoint.altitude - Altitude;
                if (desn > 0)
                    DesnivelPos += desn;
                else
                    DesnivelNeg += desn;
            }
            else
            {
                // Discarded location
                return false;
            }
        }
        else
        {
            StartMilis = wayPoint.Milis;

            if (Name.equals(""))
                Name = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault()).format(StartMilis);

            avgAltitude = wayPoint.altitude;
        }

        SetAltitude(wayPoint.altitude, false);

        if (wayPoint.latitude < MinLat)
            MinLat = wayPoint.latitude;

        if (wayPoint.latitude > MaxLat)
            MaxLat = wayPoint.latitude;

        if (wayPoint.longitude < MinLng)
            MinLng = wayPoint.longitude;

        if (wayPoint.longitude > MaxLng)
            MaxLng = wayPoint.longitude;

        if (wayPoint.LastRestMilis > 0)
            TotalRestTime += wayPoint.LastRestMilis;

        if (wayPoint.HasCoverage)
            HasCoverage = true;

        if ((wayPoint.Milis > EndMilis) || (EndMilis == 0)) {
            Altitude = wayPoint.altitude;
            EndMilis = wayPoint.Milis;

            if (wayPoint.LastRestMilis > Metrics.MinRestTime)
                EndMilis = wayPoint.Milis + wayPoint.LastRestMilis;

            Waypoints.add(wayPoint);

            if (wayPoint.PointInfo != null) {
                PoiIdexes.put(wayPoint.PointInfo.Id, wayPoint.Index);
            }

            if (doChecks) {
                if (HasSegments()) {
                    if (IsShortRoute()) {
                        int sumAlt = 0;
                        float alpha = 0.25f;
                        boolean poiAlt = false;

                        for (WayPoint twayPoint : Waypoints) {
                            if (twayPoint.PointInfo == null)
                                sumAlt += twayPoint.altitude;
                            else {
                                sumAlt = twayPoint.PointInfo.altitude;
                                poiAlt = true;
                                break;
                            }
                        }

                        final int avgAlt = (sumAlt / Waypoints.size());

                        for (WayPoint twayPoint : Waypoints) {
                            if (twayPoint.AltitudeError == 0) {
                                if (!poiAlt) {
                                    if (Math.abs(twayPoint.altitude - avgAlt) > 10f)
                                        twayPoint.altitude = (int) ((twayPoint.altitude * alpha) + (avgAlt * (1 - alpha)));
                                    else
                                        twayPoint.altitude = (sumAlt / Waypoints.size());
                                } else {
                                    if (twayPoint.PointInfo == null)
                                        twayPoint.altitude = (int) ((twayPoint.altitude * alpha) + (sumAlt * (1 - alpha)));
                                }
                            }
                        }

                        ResetAltitudes();
                    }

                    final int n = Waypoints.size() - 1;
                    WayPoint currWp = Waypoints.get(n);
                    WayPoint prevWp = Waypoints.get(n - 1);
                    WayPoint prev2Wp = Waypoints.get(n - 2);

                    double oldPrevDistance = LocationTools.Distance(prev2Wp.latitude, prev2Wp.longitude, prevWp.latitude, prevWp.longitude, 'K');
                    double oldPostDistance = LocationTools.Distance(prevWp.latitude, prevWp.longitude, currWp.latitude, currWp.longitude, 'K');
                    int prevDesn = prevWp.altitude - prev2Wp.altitude;

                    if (((oldPrevDistance + oldPostDistance) > LocationTools.Distance(prev2Wp.latitude, prev2Wp.longitude, currWp.latitude, currWp.longitude, 'K') * 1.25f) || (Math.abs(prevDesn) > 1)) {
                        float smooth = 1f;
                        final float alpha = 0.32f;

                        double newPrevDistance;
                        double newPostDistance;
//						int desn = 0;

                        while (smooth > 0.1f) {
                            prevWp.latitude = prev2Wp.latitude * alpha + prevWp.latitude * (1f - (2 * alpha)) + currWp.latitude * alpha;
                            prevWp.longitude = prev2Wp.longitude * alpha + prevWp.longitude * (1f - (2 * alpha)) + currWp.longitude * alpha;

//							if (prevWp.PointInfo == null)
//								prevWp.altitude = (int)(prev2Wp.altitude * alpha + prevWp.altitude * (1f - (2 * alpha)) + currWp.altitude * alpha);

                            newPrevDistance = LocationTools.Distance(prev2Wp.latitude, prev2Wp.longitude, prevWp.latitude, prevWp.longitude, 'K');
                            newPostDistance = LocationTools.Distance(prevWp.latitude, prevWp.longitude, currWp.latitude, currWp.longitude, 'K');
//							desn = prevWp.altitude - prev2Wp.altitude;

                            TotalDistance += (newPrevDistance - oldPrevDistance) + (newPostDistance - oldPostDistance);

//					  		if (desn > 0)
//					  			DesnivelPos += desn;
//					  		else
//					  			DesnivelNeg += desn;
//					  		
//					  		if (prevDesn > 0)
//					  			DesnivelPos -= prevDesn;
//					  		else
//					  			DesnivelNeg -= prevDesn;

//					  		if ((Math.abs(prevDesn) > 1)&&(Math.abs(desn) > 1))
//					  			smooth = (float)((1.0 - (newPrevDistance / oldPrevDistance)) + (1.0 - (newPostDistance / oldPostDistance))  + (1.0 - (desn / prevDesn))) / 3f;
//					  		else
                            smooth = (float) ((1.0 - (newPrevDistance / oldPrevDistance)) + (1.0 - (newPostDistance / oldPostDistance))) / 2f;

                            oldPrevDistance = LocationTools.Distance(prev2Wp.latitude, prev2Wp.longitude, prevWp.latitude, prevWp.longitude, 'K');
                            oldPostDistance = LocationTools.Distance(prevWp.latitude, prevWp.longitude, currWp.latitude, currWp.longitude, 'K');
//							prevDesn = prevWp.altitude - prev2Wp.altitude;
                        }
                    }

                    if (lastSmoothIdx + Metrics.SmoothWpInterval > wayPoint.Index) {
                        SmoothAltitudes(lastSmoothIdx, wayPoint.Index, false);
                        lastSmoothIdx = wayPoint.Index - 1;
                        RecalculateStats(true);
                        IsOnRest = false;
                        return true;
                    }
                }
            }

            RecalculateStats(false);
        }

        IsOnRest = false;

        return true;
    }

    public void Finalize() {
        if (HasSegments()) {
            WayPoint lastWp = GetLastWaypoint();
            SmoothAltitudes(lastSmoothIdx, lastWp.Index, true);
            RecalculateStats(true);
        }
    }

    private void SetAltitude(int altitude, boolean isLast) {
        if (isLast)
            Altitude = altitude;

        if (altitude > MaxAltitude)
            MaxAltitude = altitude;

        if (altitude < MinAltitude)
            MinAltitude = altitude;
    }

    private void ResetAltitudes() {
        MaxAltitude = 0;
        MinAltitude = 10000;

        DesnivelPos = 0;
        DesnivelNeg = 0;
        int prevAlt = -1;

        for (WayPoint twayPoint : Waypoints) {
            if (twayPoint.altitude > MaxAltitude)
                MaxAltitude = twayPoint.altitude;

            if (twayPoint.altitude < MinAltitude)
                MinAltitude = twayPoint.altitude;

            if (prevAlt > -1) {
                final int desn = twayPoint.altitude - prevAlt;
                if (desn > 0)
                    DesnivelPos += desn;
                else
                    DesnivelNeg += desn;
            }

            prevAlt = twayPoint.altitude;
        }

        MaxAltitudeGain = 0;
        MaxAltitudeLoss = 0;
        Altitude = prevAlt;
        avgAltitude = prevAlt;

        RecalculateStats(true);
    }

    private WayPoint GetSolvedAltitude(WayPoint wp) {
        if (HasSegments()) {
            WayPoint lastWp = GetLastWaypoint();

            if (lastWp.PointInfo != null) {
                if (preciseKnownAltiude != lastWp.PointInfo.altitude) {
                    preciseKnownAltiude = lastWp.PointInfo.altitude;
                    int lastPoiType = lastWp.PointInfo.Type;
                    lastWp.altitude = preciseKnownAltiude;
                    Altitude = preciseKnownAltiude;
                    avgAltitude = Altitude;
                    altitudeError = lastWp.AltitudeError;

                    WayPoint currentWp;
                    int idx = Waypoints.size() - 2;
                    int lastAlt = Altitude;
                    int absPrevDesn = 0;
                    float tmpAltError = altitudeError;

                    while (idx > lastPoiIdx) {
                        currentWp = Waypoints.get(idx);

                        boolean process = true;
                        if (currentWp.PointInfo != null) {
                            if (currentWp.PointInfo.Id.equals(lastWp.PointInfo.Id) && (lastWp.Index - currentWp.Index < 10)) {
                                //If is same poi and is near, remove duplicated ascent
                                currentWp.PointInfo = null;
                            } else {
                                //If is distant poi, stop
                                idx = -1;
                                process = false;
                            }
                        }

                        if (process) {
                            int absDsn = Math.abs(lastAlt - currentWp.altitude);
                            float avgRatio = 0.5f;
                            if (absDsn > absPrevDesn * 0.5f)
                                avgRatio = 0.25f;

                            final int newAlt = (int) (((float) currentWp.altitude * avgRatio) + ((float) lastAlt * (1f - avgRatio)));
                            if (Math.abs(newAlt - currentWp.altitude) > 0) {
                                float ratio = (Math.abs((tmpAltError / (newAlt - currentWp.altitude))) * 0.15f);
                                if (ratio > 0.9f)
                                    ratio = 0.9f;

                                tmpAltError = tmpAltError * (1f - ratio);
                                currentWp.altitude = newAlt;
                                absDsn = Math.abs(lastAlt - currentWp.altitude);
                            }

                            if (absDsn < absPrevDesn * 0.3f) {
                                final float IdxRatio = ((float) (idx - lastPoiIdx) / (float) ((Waypoints.size() - 1) - lastPoiIdx));
                                float cTmpAltError = tmpAltError * IdxRatio;

                                if (currentWp.AltitudeError == 0) {
                                    currentWp.altitude += cTmpAltError;
                                    currentWp.AltitudeError = (int) cTmpAltError;
                                } else {
                                    final float newAltError = ((float) currentWp.AltitudeError * (1f - IdxRatio)) + cTmpAltError;
                                    currentWp.altitude += newAltError - currentWp.AltitudeError;
                                    currentWp.AltitudeError = (int) newAltError;
                                }

                                if ((currentWp.altitude > preciseKnownAltiude) && (lastPoiType == 0) && (LocationTools.Distance(lastWp.PointInfo.latitude,
                                        lastWp.PointInfo.longitude,
                                        currentWp.latitude,
                                        currentWp.longitude, 'K') < Metrics.MinOverPointDistance)) {
                                    currentWp.AltitudeError = preciseKnownAltiude - currentWp.altitude;
                                    currentWp.altitude = preciseKnownAltiude;
                                }
                            }

                            absPrevDesn = absDsn;
                            lastAlt = currentWp.altitude;
                            idx--;
                        }
                    }

                    lastPoiIdx = Waypoints.size() - 1;
                    wp.altitude = (int) (((float) wp.altitude * 0.3f) + ((float) Altitude * 0.7f));
                    ResetAltitudes();
                }
            }

            if (Math.abs(altitudeError) > 1) {
                wp.SolveAltitudeError((int) altitudeError);
                Altitude = wp.altitude;
                avgAltitude = Altitude;
            } else
                altitudeError = 0;
        }

        return wp;
    }

    public void AddRestTime(Location location, long milis) {
        if (ContainsWaypoints() && (milis > 0)) {
            WayPoint lastWp = GetLastWaypoint();

            if (lastWp != null) {
                final long newRestMilis = milis - lastWp.Milis;
                TotalRestTime += -lastWp.LastRestMilis + newRestMilis;
                lastWp.LastRestMilis = newRestMilis;
                lastWp.RestLocationsCount++;

                if (location != null)
                    lastWp.altitude += (int) ((location.getAltitude() - lastWp.altitude) / (double) (lastWp.RestLocationsCount + 1));

                Velocity = 0;
                AltitudeGain = 0;
                EndMilis = milis;
                SetAltitude(lastWp.altitude, true);
                avgAltitude = (avgAltitude + lastWp.altitude) / 2f;
                IsOnRest = true;
            }
        }
    }

    public void RecalculateStats(boolean fullStats) {
        if (ContainsWaypoints()) {
            int idx = Waypoints.size() - 1;
            double distanceSum = 0;
            long milis;
            long milisSum = 0;
            int desn;
            int desnivelPos = 0;
            int desnivelNeg = 0;
            long ascentTime = 0;
            long descentTime = 0;

            WayPoint currentWp = null;
            WayPoint prevWp = null;
            if (idx > 0) {
                currentWp = Waypoints.get(idx);
                prevWp = Waypoints.get(idx - 1);
            }

            while ((currentWp != null) && (prevWp != null) && (idx > 0) && ((((distanceSum < 0.2) && (desnivelPos < 100) && !fullStats) || fullStats))) //Last 200 meters stats
            {
                distanceSum += LocationTools.Distance(prevWp.latitude,
                        prevWp.longitude,
                        currentWp.latitude,
                        currentWp.longitude, 'K');

                milis = currentWp.Milis - (prevWp.Milis + prevWp.LastRestMilis);

                if ((milis < Metrics.MinRestTime) && (prevWp.LastRestMilis > 0))
                    milis = Metrics.MinRestTime;

                desn = currentWp.altitude - prevWp.altitude;
                if (desn > 0) {
                    desnivelPos += desn;
                    ascentTime += milis;
                } else if (desn < 0) {
                    desnivelNeg += desn;
                    descentTime += milis;
                }

                milisSum += milis;
                idx--;

                if (idx > 0) {
                    currentWp = Waypoints.get(idx);
                    prevWp = Waypoints.get(idx - 1);
                }
            }

            Velocity = 0;
            if ((distanceSum > Metrics.MinWayPointDistance) && (milisSum > Metrics.MinStatsMilis)) {
                final double newVel = distanceSum / ((double) (milisSum) / (double) 3600000);

                if (newVel > 0.25f) {
                    Velocity = newVel;

                    if (Velocity > MaxVelocity)
                        MaxVelocity = Velocity;

                    AvgsVelCount++;

                    if (AvgsVelCount > 1)
                        AvgVelocity += (Velocity - AvgVelocity) / (double) AvgsVelCount;
                    else
                        AvgVelocity = Velocity;
                }
            }

            if (AvgVelocity > MaxVelocity)
                AvgVelocity = Velocity;


            AltitudeGain = 0;
            if ((desnivelPos > 0) && (ascentTime > Metrics.MinStatsMilis)) {
                final double altGain = (double) desnivelPos / ((double) (ascentTime) / 3600000.0f);

                if (altGain > 10) {
                    AltitudeGain = altGain;
                    if (AltitudeGain > MaxAltitudeGain)
                        MaxAltitudeGain = AltitudeGain;

                    AvgsAltCount++;
                    if (AvgsAltCount > 1)
                        AvgAltitudeGain += (AltitudeGain - AvgAltitudeGain) / (double) AvgsAltCount;
                    else
                        AvgAltitudeGain = AltitudeGain;
                }
            }

            if (AvgAltitudeGain > MaxAltitudeGain)
                AvgAltitudeGain = AltitudeGain;

            AltitudeLoss = 0;
            if ((desnivelNeg < 0) && (descentTime > Metrics.MinStatsMilis)) {
                final double altLoss = (double) desnivelNeg / ((double) (descentTime) / 3600000.0f);

                if (altLoss < -10) {
                    AltitudeLoss = altLoss;

                    if (AltitudeLoss < MaxAltitudeLoss)
                        MaxAltitudeLoss = AltitudeLoss;

                    AvgsAltLossCount++;
                    if (AvgsAltLossCount > 1)
                        AvgAltitudeLoss += ((double) desnivelNeg / ((double) (descentTime) / 3600000.0f) - AvgAltitudeLoss) / (double) AvgsAltLossCount;
                    else
                        AvgAltitudeLoss = (double) desnivelNeg / ((double) (descentTime) / 3600000.0f);
                }
            }

            if (AvgAltitudeLoss < MaxAltitudeLoss)
                AvgAltitudeLoss = AltitudeGain;
        }
    }

    public void AddPhoto(String path) //Changed: 3.1
    {
        Images.add(new Photo(path, Id, "ROUTE", ""));
    }

    public void SmoothAltitudes(int starIdx, int endIdx, boolean smoothLast) {
        try {
            float alpha = 0.32f;
            float smooth = 1.0f;

            int initDesn = 0;
            int desn = 0;
            int newDesn = 0;
            int prevAlt = 0;
            int iterations = 0;

            while ((smooth > Metrics.SmoothRouteAltitudesPercent) && (iterations < 15)) {
                for (int i = starIdx; i <= endIdx && i < Waypoints.size(); i++) {

                    WayPoint wp = Waypoints.get(i);

                    if (wp.altitude < 0)
                        wp.altitude = 0;

                    if (wp.PointInfo == null) {
                        if (i == 0) {
                            prevAlt = wp.altitude;
                            wp.altitude = (int) (wp.altitude * 0.5f + Waypoints.get(i + 1).altitude * 0.5f);
                        } else {
                            WayPoint prevWp = Waypoints.get(i - 1);

                            if (i < Waypoints.size() - 1) {
                                if (prevAlt == 0)
                                    prevAlt = prevWp.altitude;

                                desn += Math.abs(wp.altitude - prevAlt);
                                prevAlt = wp.altitude;

                                wp.altitude = (int) (prevWp.altitude * alpha + wp.altitude * (1 - 2 * alpha) + Waypoints.get(i + 1).altitude * alpha);

                                newDesn += Math.abs(wp.altitude - prevWp.altitude);
                            } else if (smoothLast) {
                                desn += Math.abs(wp.altitude - prevAlt);
                                wp.altitude = (int) (wp.altitude * 0.5f + prevWp.altitude * 0.5f);
                                newDesn += Math.abs(wp.altitude - prevWp.altitude);
                                i = endIdx + 1;
                            }
                        }
                    } else
                        prevAlt = wp.altitude;
                }

                if (initDesn == 0)
                    initDesn = desn;

                smooth = 1.0f - ((float) newDesn / (float) desn);
                iterations++;
            }
        } catch (Exception ignored) {
        }
    }


    //JSON EXPORT/IMPORT
    public String Export() {
        try {
            JSONObject jObj = new JSONObject();

            jObj.put("Id", Id);
            jObj.put("Name", Name);
            jObj.put("StartMilis", StartMilis);
            jObj.put("Description", Description);
            jObj.put("Dificulty", Dificulty);
            jObj.put("Uploaded", Uploaded);
            jObj.put("UploadStep", UploadStep);
            jObj.put("WaypointSendedIdx", WaypointSendedIdx);
            jObj.put("RouteAscentId", RouteAscentId);

            ArrayList<JSONObject> list = new ArrayList<>();
            for (WayPoint wayPoint : Waypoints) {
                list.add(wayPoint.Export());
            }
            JSONArray jsArray = new JSONArray(list);
            jObj.put("WayPoints", jsArray);

            //Changed: 3.1
            ArrayList<JSONObject> listim = new ArrayList<>();
            for (Photo image : Images) {
                listim.add(image.Export());
            }
            JSONArray jsArrayIm = new JSONArray(listim);
            jObj.put("Images", jsArrayIm);
            //End Changed: 3.1

            return jObj.toString();
        } catch (JSONException ignored) {
        } catch (Exception ignored) {
        }

        return "";
    }

    public String ExportNextWaypoints() {
        try {
            ArrayList<JSONObject> list = new ArrayList<>();
            Iterator<WayPoint> it2 = Waypoints.iterator();
            while (it2.hasNext() && (list.size() < 250)) {
                WayPoint wayPoint = it2.next();
                if (wayPoint.Index >= WaypointSendedIdx)
                    list.add(wayPoint.WsExport());
            }

            JSONArray jsArray = new JSONArray(list);
            WaypointsPending = list.size();

            return jsArray.toString();
        } catch (Exception ignored) {
        }

        return "";
    }

    public boolean WaypointsSended() {
        WaypointSendedIdx += WaypointsPending;

        return WaypointSendedIdx >= Waypoints.size();
    }

    public String GetWSJsonParammeters() {
        return "{ Dificulty : " + Dificulty
                + " , RouteAscentId : '" + RouteAscentId + "'"
                + " , HasCoverage : " + HasCoverage
                + " , TotalRestTime : " + GetTotalRestTime(false)
                + " , WalkedTime : " + GetWalkedTime(false)
                + " , MaxAltitude : " + MaxAltitude
                + " , MinAltitude : " + MinAltitude
                + " , DesnivelPos : " + DesnivelPos
                + " , DesnivelNeg : " + DesnivelNeg
                + " , TotalDistance : '" + String.format(Locale.getDefault(), "%.4f", TotalDistance) + "'"
                + " , MaxVelocity : '" + String.format(Locale.getDefault(), "%.4f", MaxVelocity) + "'"
                + " , AvgVelocity : '" + String.format(Locale.getDefault(), "%.4f", AvgVelocity) + "'"
                + " , MaxAltitudeGain : " + (int) MaxAltitudeGain
                + " , AvgAltitudeGain : " + (int) AvgAltitudeGain
                + " , MaxAltitudeLoss : " + (int) MaxAltitudeLoss
                + " , AvgAltitudeLoss : " + (int) AvgAltitudeLoss
                + " , NumImages : " + Images.size()
                + " , BarometerUsed : " + BarometerUsed
                + " }";
    }


    //ICOMPARABLE METHODS
    public boolean equals(Route route) {
        return this.Id.equals(route.Id);
    }

    public int compareTo(Route o2) {
        if (this.StartMilis < o2.StartMilis) {
            return +1;
        } else if (this.StartMilis == o2.StartMilis) {
            return this.Name.toLowerCase().compareTo(o2.Name.toLowerCase());
        } else
            return -1;
    }


    //STATIC METHODS
    public static double GetGraphMinDistance(Route route) {
        double minDistance = route.TotalDistance;
        if (minDistance < 0.1f)
            minDistance = 0.1f;

        return minDistance;
    }

    public static int GetGraphAltDiference(Route route) {
        int altDiference = route.MaxAltitude - route.MinAltitude;
        if (altDiference < 100)
            altDiference = 100;

        if ((float) altDiference / 1000f < GetGraphMinDistance(route) / 20f)
            altDiference = (int) ((GetGraphMinDistance(route) / 20f) * 1000f);

        return altDiference;
    }

    private static final int[] _routeColors = {Color.rgb(0, 38, 255), Color.rgb(155, 0, 212), Color.rgb(212, 120, 0), Color.rgb(30, 138, 0), Color.rgb(242, 22, 150), Color.rgb(189, 0, 0)};
    private static int _colorIdx = 0;


    //STATIC ROUTE FACTORY METHODS
    public static Route GetNewWalkedRoute() {
        final String id = java.util.UUID.randomUUID().toString();
        Route walkedRoute = new Route(id, "");
        walkedRoute.IsActive = true;
        walkedRoute.SetRouteAsNotUploaded();

        return walkedRoute;
    }

    // To use for loading .WSR files and for parsing Download route to app !!
    public static Route Import(String jsonRoute) {
        JSONObject jObj;
        Route route;

        try {
            jObj = new JSONObject(jsonRoute);

            String id = jObj.getString("Id");
            String name = jObj.getString("Name");

            JSONArray jsWayPoints = jObj.getJSONArray("WayPoints");

            route = new Route(id, name);

            //Log.i(Consts.LOG_TAG, "Route.Import name: " + name + " , WayPoints: " + jsWayPoints.length());

            for (int i = 0; i < jsWayPoints.length(); i++) {
                JSONObject jsWayPoint = jsWayPoints.getJSONObject(i);

                try {
                    WayPoint waypoint = new WayPoint(jsWayPoint.getDouble("latitude"),
                            jsWayPoint.getDouble("longitude"),
                            jsWayPoint.getInt("altitude"),
                            route.Waypoints.size());

                    try {
                        waypoint.Index = jsWayPoint.getInt("index");
                        waypoint.Milis = jsWayPoint.getLong("milis");
                    } catch (Exception e) {
                        waypoint.Milis = 0;
                        //Log.e(TAG, "Route.Import jsWayPoint inner error: " + e.getMessage());
                    }

                    try {
                        if (jsWayPoint.has("pointInfo")) {
                            JSONObject jsonPoi = jsWayPoint.getJSONObject("pointInfo");
                            if (jsonPoi != null) {
                                waypoint.PointInfo = PointOfInterest.Import(jsonPoi);
                            }
                        }
                    } catch (JSONException e) {
                        //Log.e(TAG, "Route.Import jsWayPoint JSONException inner error: " + e.getMessage());
                        waypoint.PointInfo = null;
                    } catch (Exception e) {
                        //Log.e(TAG, "Route.Import jsWayPoint inner error: " + e.getMessage());
                        waypoint.PointInfo = null;
                    }

                    try {
                        waypoint.HasCoverage = jsWayPoint.getBoolean("gar");
                    } catch (Exception e) {
                        waypoint.HasCoverage = false;
                        //Log.e(TAG, "Route.Import jsWayPoint inner 2 error: " + e.getMessage());
                    }

                    try {
                        if (!jsWayPoint.isNull("LastRestMilis"))
                            waypoint.LastRestMilis = jsWayPoint.getLong("LastRestMilis");
                        else
                            waypoint.LastRestMilis = 0;
                    } catch (Exception e) {
                        waypoint.LastRestMilis = 0;
                        //Log.e(TAG, "Route.Import jsWayPoint inner 2 error: " + e.getMessage());
                    }

                    route.AddWaypoint(waypoint, false);
                    //if (!route.AddWaypoint(waypoint, false))
                    //Log.e(TAG, "Route.Import AddWaypoint discarted.");

                } catch (JSONException e) {
                    //Log.e(Consts.LOG_TAG, "Route.Import jsWayPoint JSONException error: " + e.getMessage());
                } catch (Exception e) {
                    //Log.e(Consts.LOG_TAG, "Route.Import jsWayPoint error: " + e.getMessage());
                }

            }

            //Log.i(TAG, "Route.Import Waypoints: " + route.Waypoints.size());

            try {
                //Changed: 3.1
                JSONArray jsImages = jObj.getJSONArray("Images");
                for (int i = 0; i < jsImages.length(); i++) {
                    String image = jsImages.getString(i);
                    if (!image.isEmpty()) {
                        if (image.startsWith("file")) {
                            route.AddPhoto(image);
                        } else {
                            route.Images.add(Photo.Import(image));
                        }
                    }
                }
                //End Changed: 3.1
            } catch (Exception e) {
                //Log.e(Consts.LOG_TAG, "Route.Import Images error: " + e.getMessage());
            }

            route.Uploaded = true;

            try {
                route.StartMilis = jObj.getLong("StartMilis");
                route.Uploaded = jObj.getBoolean("Uploaded");

                route.UploadStep = jObj.getInt("UploadStep");
                route.Description = jObj.getString("Description");
                route.Dificulty = jObj.getInt("Dificulty");
                route.WaypointSendedIdx = jObj.getInt("WaypointSendedIdx");
                route.RouteAscentId = jObj.getString("RouteAscentId");
            } catch (Exception e) {
                //Log.e(TAG, "Route.Import MiniTry error: " + e.getMessage());
            }

        } catch (JSONException e) {
            //Log.e(TAG, "Route.Import JSONException error: " + e.getMessage());
            return null;
        } catch (Exception e) {
            //Log.e(TAG, "Route.Import Exception error: " + e.getMessage());
            return null;
        }

        return route;
    }

    // To use for parsing WSService JRoutes
    public static Route Import(JSONObject jObj) {
        Route route;

        try {

            String id = jObj.getString("Id");
            String name = jObj.getString("Name");

            JSONArray jsWayPoints = jObj.getJSONArray("WayPoints");

            route = new Route(id, name);

            //Log.i(Consts.LOG_TAG, "Route.Import name: " + name + " , WayPoints: " + jsWayPoints.length());

            for (int i = 0; i < jsWayPoints.length(); i++) {
                JSONObject jsWayPoint = jsWayPoints.getJSONObject(i);

                try {
                    WayPoint waypoint = new WayPoint(jsWayPoint.getDouble("Lat"),
                            jsWayPoint.getDouble("Lon"),
                            jsWayPoint.getInt("Alt"),
                            route.Waypoints.size());

                    waypoint.HasCoverage = jsWayPoint.getInt("Cov") > 0;

                    if (jsWayPoint.has("Poi")) {
                        JSONObject jsonPoi = jsWayPoint.getJSONObject("Poi");
                        if (jsonPoi != null) {
                            waypoint.PointInfo = PointOfInterest.ImportFromWsAPI(jsonPoi);
                        }
                    }

                    route.AddWaypoint(waypoint, false);

                } catch (JSONException e) {
                    //Log.e(Consts.LOG_TAG, "Route.Import jsWayPoint JSONException error: " + e.getMessage());
                } catch (Exception e) {
                    //Log.e(Consts.LOG_TAG, "Route.Import jsWayPoint error: " + e.getMessage());
                }

            }

            //Log.i(TAG, "Route.Import Waypoints: " + route.Waypoints.size());

            route.Uploaded = true;
            route.Description = "";
            route.Dificulty = jObj.getInt("Diff");
            route.IsSector = jObj.getBoolean("IsSector");
            route.AvgWpPrecision = jObj.getInt("AvgWpPrec");
            route.NumImages = jObj.getInt("NImg");
            route.RouteColor = (route.IsSector) ? Color.MAGENTA : -1;

        } catch (JSONException e) {
            //Log.e(TAG, "Route.Import JSONException error: " + e.getMessage());
            return null;
        } catch (Exception e) {
            //Log.e(TAG, "Route.Import Exception error: " + e.getMessage());
            return null;
        }

        return route;
    }
}
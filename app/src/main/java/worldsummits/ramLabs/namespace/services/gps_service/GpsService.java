package worldsummits.ramLabs.namespace.services.gps_service;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.location.Location;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Binder;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.SystemClock;
import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;
import androidx.core.app.TaskStackBuilder;

import java.util.Calendar;
import java.util.Date;

import androidx.core.content.ContextCompat;
import ramLabs.namespace.common.engines.RouteManager;
import ramLabs.namespace.common.engines.RouteRecorder;
import ramLabs.namespace.common.entities.PointOfInterest;
import ramLabs.namespace.common.entities.Route;
import ramLabs.namespace.common.entities.WayPoint;
import ramLabs.namespace.common.helpers.InternetConnectionHelper;
import ramLabs.namespace.common.util.ExceptionHandler;
import ramLabs.namespace.common.util.LocationTools;
import ramLabs.namespace.common.util.Log;
import ramLabs.namespace.common.util.Metrics;
import worldsummits.ramLabs.namespace.MainActivity;
import worldsummits.ramLabs.namespace.PointInfoActivity;
import worldsummits.ramLabs.namespace.R;
import worldsummits.ramLabs.namespace.TrackerActivity;

public class GpsService extends Service {

    //protected GetAltitudeHandler altHandler;

    protected final static int myID = 230682;
    protected static GpsService thisService = null;

    protected static final float MINIMUN_ACCURACY = 65.0f;
    protected static final long MAXIMUN_IDLE = 900000;

    private static final int REQUEST_CODE_BASE = 2361000;
    private static int LOCATION_INTERVAL = 1000; //NECESARY FOR KEEP ALIVE GPS

    public static int AccuracyLevel = -1;
    protected static float LOCATION_DISTANCE = 12f;
    public static boolean IsRunning = false;
    private static boolean IsResting = false;
    public static boolean IsConnected = false;
    public static boolean UseLastKnownLocation = true;
    public static boolean CheckAltitudeOnline = false;
    private static boolean IsJustRestarted = false;
    public static boolean IsConnectedSatellitesAvailable = false;
    public static int ConnectedSatellites = 0;

    protected static Location mLastLocation;
    protected static Long mLastMilis = Calendar.getInstance().getTimeInMillis();
    protected LocationListener locationListener;

    protected static RouteManager _routeManager = null;
    protected static RouteRecorder _routeRecorder = null;

    private final IBinder mBinder = new GpsBinder();

    protected Runnable mTimerTask;
    protected Handler mHandler;
    protected LocationManager mLocationManager = null;
    private int ascentId = 0;
    private String _lastNotifiedPoiId = "";

    public class GpsBinder extends Binder {
        public GpsService getService() {
            return GpsService.this;
        }
    }

    @Override
    public IBinder onBind(Intent intent) {
        Log.i("GpsService onBind");
        return mBinder;
    }

    public static void setEngines(RouteManager routeManager, RouteRecorder routeRecorder) {
        _routeManager = routeManager;
        _routeRecorder = routeRecorder;
    }

    public static void setSettings(int accuracyLevel, boolean checkAltitudeOnline) {
        GpsService.CheckAltitudeOnline = checkAltitudeOnline;

        if (AccuracyLevel != accuracyLevel) {
            if (accuracyLevel == 1) {
                LOCATION_INTERVAL = 1000;
                LOCATION_DISTANCE = 12f;
            } else if (accuracyLevel == 2) {
                LOCATION_INTERVAL = 10000;
                LOCATION_DISTANCE = 20f;
            } else {
                LOCATION_INTERVAL = 15000;
                LOCATION_DISTANCE = 35f;
            }

            AccuracyLevel = accuracyLevel;

            if (thisService != null)
                thisService.restart(false);
        }
    }

    public static void forceStop() {
        Log.i("GpsService forceStop()..");

        if (thisService != null)
            thisService.stopSelf();
    }

    protected boolean is_RM_Ready() {
        if ((_routeManager != null) && ((_routeRecorder != null)))
            return _routeRecorder.IsReadyForLocating();

        return false;
    }

    protected boolean is_RM_Recording() {
        if ((_routeManager != null) && ((_routeRecorder != null)))
            return _routeRecorder.IsRecording();

        return false;
    }

    protected void notify_RM_TimeElapsed() {
        if ((_routeManager != null) && ((_routeRecorder != null)))
            _routeRecorder.NotifyTimeElapsed();
    }

    public int onStartCommand(Intent intent, int flags, int startId) {
        try {

            if (!is_RM_Ready())// && !((_routeRecorder != null) && (_routeRecorder.MustRecover())))
            {
                Log.i("GpsService: No ready for locating!!!");
                stopSelf();
                return START_STICKY;
            }

            if (GpsService.IsRunning) {
                Log.i("GpsService: Already running!!!");
                return START_STICKY;
            }

            Log.i("GpsService onStartCommand");

            Thread.setDefaultUncaughtExceptionHandler(new ExceptionHandler(this));

            NotificationCompat.Builder builder = getNotificationBuilder();
            builder.setContentText(getString(R.string.app_main_location_get));
            startForeground(myID, showNotification(builder.build(), myID));

            thisService = this;

            IsConnected = false;

            mLastLocation = null;
            mLastMilis = Calendar.getInstance().getTimeInMillis();
            ascentId = 0;
            _lastNotifiedPoiId = "";
            IsConnectedSatellitesAvailable = false;
            ConnectedSatellites = 0;

            GpsService.IsRunning = true;
            GpsService.IsJustRestarted = false;

            startTimer();
            enableGPS();

            Log.i("GpsService onStartCommand Success!!");

        } catch (Exception ex) {
            Log.e("Error on GpsService onStartCommand,  ", ex);
            GpsService.IsRunning = false;
        }

        return START_STICKY;
    }

    @Override
    public void onCreate() {
        Log.i("GpsService onCreate");
        //enableGPS (true, true);
        //GpsService.WorkInProgress = true;
    }

    @Override
    public void onDestroy() {
        try {
            Log.d("GpsService onDestroy");

            disableGPS();

            GpsService.IsRunning = false;
        } catch (Exception ex) {
            Log.e("Error on GpsService onDestroy,  ", ex);
        }

        super.onDestroy();
    }

    public void stop() {
        try {
            Log.i("GpsService stop");

            if (ascentId > 0) {
                NotificationManager mNotificationManager = (NotificationManager) this
                        .getSystemService(Context.NOTIFICATION_SERVICE);
                mNotificationManager.cancel(myID);
            }

            stopForeground(true);
            disableGPS();

            disableTimer();//ROUTE FOLLOWER HACK

            GpsService.IsRunning = false;

            Log.i("GpsService Stopped...");
        } catch (Exception ex) {
            Log.e("Error on GpsService stop,  ", ex);
        }
    }

    public void restart(boolean alsoRestartTimer) {
        GpsService.IsRunning = true;
        GpsService.IsJustRestarted = true;

        disableGPS();
        if (alsoRestartTimer) {
            disableTimer();
            startTimer();
        }
        enableGPS();

        Log.i("GpsService RESTARTED..");
    }

    private PendingIntent getTrackerIntent() {

        //The intent to launch when the user clicks the expanded notification
        Intent mainIntent = new Intent(this, MainActivity.class);
        Intent trackerIntent = new Intent(this, TrackerActivity.class);

        TaskStackBuilder stackBuilder = TaskStackBuilder.create(this);
        stackBuilder.addNextIntent(mainIntent);
        stackBuilder.addNextIntent(trackerIntent);

        trackerIntent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent pendIntent = stackBuilder.getPendingIntent(REQUEST_CODE_BASE, PendingIntent.FLAG_UPDATE_CURRENT);
        return pendIntent;
    }

    private NotificationCompat.Builder getNotificationBuilder() {

        NotificationCompat.Builder builder;
        String NOTIFICATION_CHANNEL_ID = "tracker.worldsummits.ramLabs.namespace";

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            NotificationChannel chan = new NotificationChannel(NOTIFICATION_CHANNEL_ID, getString(R.string.app_name), NotificationManager.IMPORTANCE_LOW);
            chan.setLightColor(Color.BLUE);
            chan.setLockscreenVisibility(Notification.VISIBILITY_PRIVATE);

            NotificationManager manager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            manager.createNotificationChannel(chan);

            builder = new NotificationCompat.Builder(this, NOTIFICATION_CHANNEL_ID);
            builder.setPriority(NotificationManager.IMPORTANCE_LOW);
            builder.setCategory(Notification.CATEGORY_SERVICE);

        } else {
            builder = new NotificationCompat.Builder(this, NOTIFICATION_CHANNEL_ID);
        }

        builder.setAutoCancel(false);
        builder.setContentTitle(getString(R.string.app_name));
        builder.setSmallIcon(getNotificationIcon());
        builder.setColor(ContextCompat.getColor(getApplicationContext(), R.color.primary));
        builder.setContentIntent(getTrackerIntent());
        builder.setOngoing(true);

        return builder;
    }

    private int getNotificationIcon() {
        boolean useWhiteIcon = (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP);
        return useWhiteIcon ? R.drawable.icon_white : R.drawable.icon;
    }


    private Notification showNotification(Notification notify, int id) {
        // Gets an instance of the NotificationManager service
        NotificationManager mNotifyMgr = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        mNotifyMgr.notify(id, notify);
        return notify;
    }

    public void setRecordingNotification() {
        try {

            if (!IsConnected || IsResting) {


                NotificationCompat.Builder builder = getNotificationBuilder();

                builder.setContentText(getString(R.string.tracker_recording));

                //if (!IsConnected) {
                //    builder.setVibrate(new long[]{1000, 1000});
                //    builder.setLights(Color.RED, 3000, 3000);
                //}

                builder.setSound(Uri.parse("android.resource://" + getPackageName() + "/" + R.raw.timtum));

                showNotification(builder.build(), myID);

                IsConnected = true;
            }

        } catch (Exception ex) {
            Log.e("Error on GpsService setRecordingNotification,  ", ex);
        }

        IsResting = false;
    }

    protected void setRestingNotification() {
        try {
            if (!IsResting) {
                IsResting = true;

                NotificationCompat.Builder builder = getNotificationBuilder();

                builder.setContentText(getString(R.string.tracker_rest).replace(":", "..."));
                //builder.setVibrate(new long[]{2000});
                //builder.setLights(Color.BLUE, 3000, 3000);
                builder.setSound(Uri.parse("android.resource://" + getPackageName() + "/" + R.raw.tuum));

                showNotification(builder.build(), myID);
            }
        } catch (Exception ex) {
            Log.e("Error on GpsService setRecordingNotification,  ", ex);
        }
    }

    public void setAscentNotification(PointOfInterest ascentdedPoi) {
        try {
            if (ascentdedPoi != null) {
                if (!_lastNotifiedPoiId.equals(ascentdedPoi.Id)) {
                    _lastNotifiedPoiId = ascentdedPoi.Id;
                    ascentId++;

                    //The intent to launch when the user clicks the expanded notification
                    Intent mainIntent = new Intent(this, MainActivity.class);
                    Intent ascentIntent = new Intent(this, PointInfoActivity.class);
                    ascentIntent.putExtra("ascentdedPoiId", ascentdedPoi.Id);
                    ascentIntent.putExtra("ascentdedPoiName", ascentdedPoi.Name);
                    //ascentIntent.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);

                    TaskStackBuilder stackBuilder = TaskStackBuilder.create(this);
                    stackBuilder.addNextIntent(mainIntent);
                    stackBuilder.addNextIntent(ascentIntent);

                    PendingIntent pendIntent = stackBuilder.getPendingIntent(REQUEST_CODE_BASE + ascentId, PendingIntent.FLAG_UPDATE_CURRENT);

                    String title = getString(R.string.app_name);
                    String text = getString(R.string.tracker_justarrived) + ascentdedPoi.GetName();
                    if (ascentdedPoi.Type == 0) {
                        title = getString(R.string.confirm_ascent_title);
                        text = getString(R.string.tracker_justascended) + ascentdedPoi.GetName();
                    }

                    NotificationCompat.Builder builder = getNotificationBuilder();
                    builder.setAutoCancel(true);
                    builder.setOngoing(false);
                    builder.setContentTitle(title);
                    builder.setContentText(text);
                    builder.setContentIntent(pendIntent);
                    builder.setVibrate(new long[]{2000});
                    builder.setLights(Color.BLUE, 3000, 3000);
                    builder.setSound(Uri.parse("android.resource://" + getPackageName() + "/" + R.raw.tuum));

                    showNotification(builder.build(), myID + ascentId);
                }
            }
        } catch (Exception ex) {
            Log.e("Error on GpsService setAscentNotification,  ", ex);
        }
    }

    protected void enableGPS() {
        try {
            // GPS

            //ROUTE FOLLOWER HACK
            if (routeToFollow != null){
                return;
            }
            //ROUTE FOLLOWER HACK

            Log.i("enableGPS: Waiting for new location.");

            //BUGGY CODE BarometerEngine
//			BarometerEngine.ResetBarometer();
//			BarometerEngine.getInstance(getApplicationContext()).EnableBarometer();

            locationListener = new LocationListener(LocationManager.GPS_PROVIDER);

            mLocationManager = (LocationManager) getApplicationContext().getSystemService(Context.LOCATION_SERVICE);

            if (mLocationManager != null) {

                if (mLocationManager
                        .isProviderEnabled(LocationManager.GPS_PROVIDER)) {

                    if (ActivityCompat.checkSelfPermission(this, android.Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED
                        && ActivityCompat.checkSelfPermission(this, android.Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED)
                    {
                        if (_routeRecorder != null)
                            _routeRecorder.NotifyListeners(-2);
                        return;
                    }

                    Location location = mLocationManager
                            .getLastKnownLocation(LocationManager.GPS_PROVIDER);

                    if ((location != null) && UseLastKnownLocation) {
                        if (location.hasAccuracy()) {
                            Calendar c = Calendar.getInstance();
                            c.add(Calendar.MINUTE, -5);

                            Date date = new Date(location.getTime());

                            if (date.after(c.getTime())) {
//								Log.i(TAG,"enableGPS: GPS_PROVIDER lastKnownLocation.");
                                updateWithNewLocation(location);
                                //return;
                            }
                        }
                    }

//					Log.i(TAG, "enableGPS: GPS_PROVIDER.");

                    mLocationManager.requestLocationUpdates(
                            LocationManager.GPS_PROVIDER, LOCATION_INTERVAL, LOCATION_DISTANCE,
                            locationListener);
                } else {
                    //Gps Location services disabled
                    if (_routeRecorder != null)
                        _routeRecorder.NotifyListeners(-2);
                    return;
                }

                return;
            }

            Log.i("Enable Gps, no providers found.");
            disableGPS();

            //Location services disabled
            if (_routeRecorder != null)
                _routeRecorder.NotifyListeners(-3);

        } catch (Exception ex) {
            Log.e("Error on enableGPS,  ", ex);
        }
    }

    protected void disableGPS() {
        try {
            // GPS

            //ROUTE FOLLOWER HACK
            if (routeToFollow != null){
                return;
            }
            //ROUTE FOLLOWER HACK

            Log.i("disableGPS: Disconnecting GPS.");

            //BUGGY CODE BarometerEngine
//			BarometerEngine.getInstance(getApplicationContext()).DisableBarometer ();

            IsConnected = false;

            if (mLocationManager != null) {
                if (locationListener != null) {
                    if (ActivityCompat.checkSelfPermission(this, android.Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED
                        && ActivityCompat.checkSelfPermission(this, android.Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED)
                    {
                        // TODO: Consider calling
                        //    ActivityCompat#requestPermissions
                        // here to request the missing permissions, and then overriding
                        //   public void onRequestPermissionsResult(int requestCode, String[] permissions,
                        //                                          int[] grantResults)
                        // to handle the case where the user grants the permission. See the documentation
                        // for ActivityCompat#requestPermissions for more details.
                        return;
                    }
                    mLocationManager.removeUpdates(locationListener);
                }
            }

        } catch (Exception ex) {
            Log.e("Error on disableGPS,  ", ex);
        }
    }

    private void updateWithNewLocation(Location location) {
        Log.d("GpsService updateWithNewLocation START. GpsService.WorkInProgress: " + GpsService.IsRunning);

        try {
            if (!GpsService.IsRunning) //Changed 3.1
                return;

            if (location != null) {
                Log.d("onLocationChanged: " + location);

                if (location.hasAccuracy()) {
                    if (_routeRecorder != null) {
                        if (location.getAccuracy() < MINIMUN_ACCURACY) {
                            if ((mLastLocation != null) && (mLastLocation.hasAccuracy())) {
                                if (GpsService.IsJustRestarted) {
                                    if ((_routeRecorder.GetWalkedRoute() != null) && (_routeRecorder.GetWalkedRoute().IsOnRest)) {
                                        if ((location.distanceTo(mLastLocation) < (LOCATION_DISTANCE * 4f))) {
                                            //If is restart on rest, set distance * 4
                                            location = LocationTools.CopyLocation(location, mLastLocation);
                                        } else
                                            location = LocationTools.AvgLocation(location, mLastLocation);
                                    } else
                                        location = LocationTools.AvgLocation(location, mLastLocation);

                                    GpsService.IsJustRestarted = false;
                                }

                                if (location.distanceTo(mLastLocation) < (LOCATION_DISTANCE * 0.85f)) {
                                    //If too near return same location
                                    location = LocationTools.CopyLocation(location, mLastLocation);
                                } else if (location.getAccuracy() >= mLastLocation.getAccuracy()
                                        && location.distanceTo(mLastLocation) < (location.getAccuracy() * 0.85f)) {
                                    //If worst accuracy and inside acuraccy radio, return same accuracy
                                    location = LocationTools.CopyLocation(location, mLastLocation);
                                }
                            }

                            //BUGGY CODE BarometerEngine
//				        	if (BarometerEngine.IsReady())
//				        		location.setAltitude(BarometerEngine.GetAltitude());

                            if (location.hasAltitude()) {
                                boolean hasCoverage = false;
                                if (CheckAltitudeOnline) {
                                    hasCoverage = InternetConnectionHelper.isConnectedToInternet(this);
                                }

                                Log.d("GpsService updateWithNewLocation AddWaypointToWalkedRoute.");
                                setAscentNotification(_routeRecorder.AddWaypointToWalkedRoute(location, hasCoverage, location.getTime()));

                                mLastLocation = location;
                                Log.d("GpsService updateWithNewLocation AddWaypointToWalkedRoute. END");
                            }
                        } else {
                            Log.d("GpsService updateWithNewLocation WRONG ACCURACY.");
                            _routeRecorder.NotifyNewAccuracy(location);
                        }
                    } else
                        Log.d("GpsService updateWithNewLocation error: GpsService._routeRecorder IS NULL");
                } else
                    Log.d("GpsService updateWithNewLocation NO ACCURACY.");
            } else
                Log.d("GpsService updateWithNewLocation LOCATION IS NULL.");

        } catch (Exception ex) {
            Log.e("GpsService updateWithNewLocation error: ", ex);
        }

        Log.d("GpsService updateWithNewLocation END.");
    }

    protected void startTimer() {

        //ROUTE FOLLOWER HACK
        if (routeToFollow != null){
            startRouteFollowerTimer();
            return;
        }
        //ROUTE FOLLOWER HACK

        Log.i("GpsService: startTimer!!!");

        if (mTimerTask == null) {
            mHandler = new Handler();
            mLastMilis = Calendar.getInstance().getTimeInMillis();

            // Prepares view updates
            mTimerTask = new Runnable() {
                public void run() {
                    try {
                        if (!is_RM_Ready()) {
                            Log.i("GpsService run(): No ready for locating!!!");
                            GpsService.forceStop();
                            return;
                        }

//								if (_routeRecorder.MustRecover())
//								{
//									if (!_routeManager.RoutesLoaded)
//									{
//										Log.i("GpsService run(): Waiting for RouteManager.RoutesLoaded!!!");
//						    			mHandler.postAtTime(this, SystemClock.uptimeMillis() + 1500);
//						    			return;
//									}
//									else
//									{
//										_routeRecorder.Recover();
//										Log.i("GpsService run(): RouteRecorder.Recover!!!");
//									}
//								}

                        Log.i("GpsService ALIVE .....");
                        if (GpsService.IsRunning) //Changed 3.1
                        {
                            if (is_RM_Recording()) {
                                if (mLastMilis + MAXIMUN_IDLE < Calendar.getInstance().getTimeInMillis()) {
                                    Log.i("GpsService NO LOCATION FOUND: RESTARTING....");
                                    mLastMilis = Calendar.getInstance().getTimeInMillis();
                                    restart(true);
                                    return;
                                    //SetGettingLocationNotification ();
                                }

                                if (_routeRecorder.LastLocation != null) {
                                    if (mLastLocation != null) {
                                        if (_routeRecorder.LastLocation.getTime() + (Metrics.MinRestTime / 5) < Calendar.getInstance().getTimeInMillis()) {
                                            Log.i("GpsService Force AddWaypointToWalkedRoute...");
                                            mLastLocation.setTime(Calendar.getInstance().getTimeInMillis());
                                            _routeRecorder.AddWaypointToWalkedRoute(mLastLocation, false, mLastLocation.getTime());
                                        }
                                    }

                                    if (_routeRecorder.IsUserResting())
                                        setRestingNotification();
                                    else
                                        setRecordingNotification();

                                    //Log.i("GpsService BarometerEngine LocationUpdated...");

                                    //BUGGY CODE BarometerEngine
//									    	BarometerEngine.getInstance(getApplicationContext()).LocationUpdated(_routeRecorder.LastLocation);
                                }

                                //BUGGY CODE BarometerEngine
//								    	Log.i("GpsService BarometerEngine EnableBarometer...");
//								    	BarometerEngine.getInstance(getApplicationContext()).EnableBarometer();

                                mHandler.postAtTime(this, SystemClock.uptimeMillis() + 12000);
                            } else {
                                Log.i("GpsService notify_RM_TimeElapsed...");
                                notify_RM_TimeElapsed();
                                mHandler.postAtTime(this, SystemClock.uptimeMillis() + 1000);
                            }
                        } else {
                            Log.i("GpsService run(): GpsService not running, force stop!!");
                            GpsService.forceStop();
                        }

                    } catch (Exception ex) {
                        Log.e("GpsService Error on mTimerTask,  ", ex);
                    }
                }
            };

            mTimerTask.run();
        }

    }

    private void disableTimer() {
        Log.i("GpsService disableTimer");
        if (mTimerTask != null) {
            mHandler.removeCallbacks(mTimerTask);
            mTimerTask = null;
        }
    }

    private class LocationListener implements android.location.LocationListener {

        private LocationListener(String provider) {
            Log.d("LocationListener " + provider);
            mLastMilis = Calendar.getInstance().getTimeInMillis();
        }

        @Override
        public void onLocationChanged(Location location) {
            mLastMilis = Calendar.getInstance().getTimeInMillis();
            updateWithNewLocation(location);
        }

        @Override
        public void onProviderDisabled(String provider) {
            Log.d("onProviderDisabled: " + provider);
            GpsService.IsRunning = false;
            if (_routeRecorder != null)
                _routeRecorder.NotifyListeners(-4);
        }

        @Override
        public void onProviderEnabled(String provider) {
            Log.d("onProviderEnabled: " + provider);
        }

        @Override
        public void onStatusChanged(String provider, int status, Bundle extras) {
            //THIS COULD RAISE EXCEPTIONS Log.d("onStatusChanged: " + provider + " status: " + status + " extras: " + extras.keySet() + " sats: " + extras.getInt("satellites"));

            try {
                GpsService.ConnectedSatellites = extras.getInt("satellites");
                IsConnectedSatellitesAvailable = true;
                if (_routeRecorder != null)
                    _routeRecorder.NotifyNewAccuracy(_routeRecorder.LastLocation);
            } catch (Exception ex) {
                GpsService.ConnectedSatellites = 0;
                IsConnectedSatellitesAvailable = false;
            }
        }
    }


    //ROUTE FOLLOWER HACK

    public static Route routeToFollow = null;
    int idx = 0;
    long lastMilis = 0;
    float timeMultiplier = 100f;

    private void startRouteFollowerTimer() {
        idx = 0;
        lastMilis = 0;

        Log.i("GpsService: startTimer!!!");

        if (mTimerTask == null) {
            mHandler = new Handler();
            mLastMilis = Calendar.getInstance().getTimeInMillis();

            // Prepares view updates
            mTimerTask = new Runnable() {
                public void run() {
                    try {

                        if (routeToFollow != null)
                        {
                            if ((!is_RM_Recording ()) && (mLastLocation != null))
                            {
                                Log.i("GpsService ROUTE RECORDER NOT RECORDING....");
                                mHandler.postAtTime(this, SystemClock.uptimeMillis() + 2500);
                                return;
                            }

                            if (idx < routeToFollow.Waypoints.size())
                            {
                                Location loc = new Location("");
                                loc.setLatitude(routeToFollow.Waypoints.get(idx).latitude);
                                loc.setLongitude(routeToFollow.Waypoints.get(idx).longitude);

                                int altitude = routeToFollow.Waypoints.get(idx).altitude;
//							    		if (routeToFollow.Waypoints.get(idx).PointInfo != null)
//							    		{
//							    			altitude = altitude + (int)((Math.random() * 50) - 25);
//							    		}
//							    		else
//							    			altitude = altitude + (int)((Math.random() * 20) - 10);

//							    		altitude = altitude + (int)((Math.random() * 20) - 10);

//							    		if (!BarometerEngine.BarometerEnabled)
//							    		{
//								    		BarometerEngine.BarometerEnabled = true;
//							    		}

//							    		if (!BarometerEngine.BarometerEnabled)
                                loc.setAltitude(altitude);
//							    		else
//							    		{
//							    			BarometerEngine.getInstance(getApplicationContext()).SetBarometricAltitude(altitude - 100 + (int)((Math.random() * 20) - 10));
//							    			loc.setAltitude(BarometerEngine.GetAltitude());
//							    		}

//							    		if (idx % 25 == 0)
//							    			BarometerEngine.getInstance(getApplicationContext()).LocationUpdated(loc);

                                loc.setAccuracy(5f);//; + ((int)(Math.random() * 15)));

//							    		if (mLastLocation != null)
//							    		{
//							    			if (loc.distanceTo(mLastLocation) < 50)
//							    			{
//							    				//If too near from last location, set same location.
//							    				Log.i("GpsService: Sending same location...");
//							    				loc = CopyLocation(loc, mLastLocation);
//							    			}
//							    		}

                                PointOfInterest ascendedPoi = _routeRecorder.AddWaypointToWalkedRoute (loc,false, Calendar.getInstance().getTimeInMillis());
                                GpsService.thisService.setAscentNotification (ascendedPoi);

                                if (lastMilis == 0)
                                    lastMilis = routeToFollow.Waypoints.get(0).Milis;

                                idx ++;
                                long wpMilis = lastMilis;

                                if (idx < routeToFollow.Waypoints.size()) {
                                    WayPoint nextWaypoint = routeToFollow.Waypoints.get(idx);
                                    wpMilis = nextWaypoint.Milis;

                                    if (nextWaypoint.LastRestMilis > 0) {
                                        _routeRecorder.GetWalkedRoute().GetLastWaypoint().LastRestMilis = nextWaypoint.LastRestMilis;
                                    }
                                }

                                long nextMilis = (long) Metrics.CropValue(((wpMilis - lastMilis) / timeMultiplier), 100, 6000);

                                if (nextMilis > (Metrics.MinRestTime / timeMultiplier))
                                {
                                    routeToFollow.Waypoints.get(idx - 1).LastRestMilis = (long)(nextMilis * timeMultiplier);
                                }

                                mLastLocation = loc;
                                lastMilis = wpMilis;

                                mLastMilis = Calendar.getInstance().getTimeInMillis();

                                mHandler.postAtTime(this, SystemClock.uptimeMillis() + nextMilis);
                            }
                        }
                    } catch (Exception ex) {
                        Log.e("GpsService Error on mTimerTask,  ", ex);
                    }
                }
            };

            mTimerTask.run();
        }

    }

//	//END ROUTE FOLLOWER
}

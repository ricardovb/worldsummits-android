package ramLabs.namespace.common.engines;

import android.Manifest;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.AsyncTask;
import android.os.Bundle;
import android.os.Handler;
import android.os.Message;
import android.os.SystemClock;
import android.preference.PreferenceManager;
import androidx.core.app.ActivityCompat;

import java.lang.ref.WeakReference;
import java.util.Calendar;
import java.util.Date;

import ramLabs.namespace.common.util.LocationTools;
//import android.util.Log;

public class GpsEngine implements LocationListener {

    //private static final String TAG = "CimasEspana";

    private static GpsEngine _instance;

    private static int LocationTimeoutMilis = 45000;

    private LocationManager locationManager;

    private Runnable mUpdateTimeTask;
    private final Handler mHandler = new Handler();
    private Handler gpsHandler = new Handler();

    private GetAltitudeHandler altHandler;
    private GetAltitudeTask _getAltitudeTask;

    public static Location Location;
    public static boolean AltitudeSetted;
    private static boolean UseLastKnowLocation;
    public static boolean IsEnabled = false;
    public static boolean MustKeepAlive = false;

    //public static boolean BarometerEnabled = false;
    //static float barometricAltitude = -1;

    public static int RestingSecs = 0;

    private Location bestTmpLocation;
    private Location tmpLocation;

    private Context _context;

    private long startFetchMilis = 0;
    private boolean showLocationTimeout = false;
    private boolean halfTimeoutExpired = false;
    private final int minAcuraccy = 200;
    private final int maxLocations = 5;
    private int listenedLocations = 0;
    private double avgAltitude = 0;
    private int avgAltitudeCount = 0;

    private GpsEngine(Context context, Handler handler) {
        _context = context;
        gpsHandler = handler;
    }

    public static GpsEngine GetInstance(Context context, Handler handler) {
        if (_instance == null)
            _instance = new GpsEngine(context, handler);

        return _instance;
    }

    public void ConnectHandler(Context context, Handler handler) {

//		Log.i(TAG, "ConnectHandler...");

        _context = context;
        gpsHandler = handler;
    }

    private void SetRestingSecs() {
        long restingTime = LocationTimeoutMilis - (SystemClock.uptimeMillis() - startFetchMilis);
        if (restingTime < 0)
            restingTime = 0;
        RestingSecs = (int) (restingTime / 1000);
    }

    private void StartTimer() {
        if (mUpdateTimeTask == null) {
            // Prepares view updates
            mUpdateTimeTask = new Runnable() {
                public void run() {
                    try {
                        //BUGGY CODE BarometerEngine
//					    	BarometerEngine.getInstance(_context).EnableBarometer();

                        if (!GpsEngine.MustKeepAlive) {
                            if (((SystemClock.uptimeMillis() - startFetchMilis) > LocationTimeoutMilis) && (showLocationTimeout)) {
//								   	Log.i(TAG, "mUpdateTimeTask: INSIDE..");

                                if (bestTmpLocation != null) {
//						    			Log.i(TAG, "mUpdateTimeTask: bestTmpLocation");
                                    commitLocation(bestTmpLocation);
                                } else if (tmpLocation != null) {
//						    			Log.i(TAG, "mUpdateTimeTask: tmpLocation");
                                    commitLocation(Location);
                                } else {
//						    			Log.i(TAG, "mUpdateTimeTask: tmpLocation==null");
                                    showLocationTimeout = false;
                                    DisableGPS();

                                    //Can't get location from location services
                                    SendMsgToHandler(-1);
                                }

                                return;
                            } else if (((SystemClock.uptimeMillis() - startFetchMilis) > (LocationTimeoutMilis / 2)) && (showLocationTimeout) && (!halfTimeoutExpired)) {
                                halfTimeoutExpired = true;
                                SendMsgToHandler(-5);
                            }

                            SetRestingSecs();//Changed 3.1
                            SendMsgToHandler(-6);//Changed 3.1

                            mHandler.postAtTime(this, SystemClock.uptimeMillis() + 1000);
                        }
                    } catch (Exception ex) {
//					    	Log.e(TAG, "Error on mUpdateTimeTask,  " + ex.getMessage());
                    }
                }
            };

            mUpdateTimeTask.run();
        }
    }

    public void EnableGPS(boolean showGpsDisabled, boolean useLastKnownLocation, boolean mustKeepAlive) {
        try {
            // GPS
//			Log.i(TAG, "enableGPS: Waiting for new location.");
            System.gc();
            showLocationTimeout = true;
            Location = null;
            listenedLocations = 0;
            bestTmpLocation = null;
            tmpLocation = null;
            GpsEngine.IsEnabled = false;
            GpsEngine.UseLastKnowLocation = useLastKnownLocation;
            GpsEngine.MustKeepAlive = mustKeepAlive;

            avgAltitude = 0;
            avgAltitudeCount = 0;

            startFetchMilis = SystemClock.uptimeMillis();
            LoadSettings();

            //BUGGY CODE BarometerEngine
//	    	BarometerEngine.getInstance(_context).EnableBarometer();

            boolean gpsEnabled = false;
            boolean netEnabled = false;

            locationManager = (LocationManager) _context.getSystemService(Context.LOCATION_SERVICE);

            if (locationManager != null) {

                //Location services started
                SendMsgToHandler(0);

                if (ActivityCompat.checkSelfPermission(_context, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED && ActivityCompat.checkSelfPermission(_context, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                    //Location services disabled
                    SendMsgToHandler(-3);
                    return;
                }

                if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {

//					Log.i(TAG, "enableGPS: GPS_PROVIDER.");
                    gpsEnabled = true;
                    tryUpdateWithLastLocation(locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER));
                    locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 0, 0, this);

                } else if (showGpsDisabled) {
                    //Gps Location services disabled
                    SendMsgToHandler(-2);

                    return;
                }

                if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {

//					Log.i(TAG, "enableGPS: NETWORK_PROVIDER.");
                    netEnabled = true;
                    tryUpdateWithLastLocation(locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER));
                    locationManager.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 0, 0, this);

                }

                GpsEngine.IsEnabled = (gpsEnabled || netEnabled);
                if (GpsEngine.IsEnabled) {
                    StartTimer();
                    return;
                }
            }

//			Log.i(TAG, "Enable Gps, no providers found.");
            startFetchMilis = 0;
            showLocationTimeout = false;
            DisableGPS();

        } catch (Exception ex) {
//			Log.e(TAG, "Error on enableGPS,  " + ex.getMessage());
        }

        //Location services disabled
        SendMsgToHandler(-3);
    }

    private void tryUpdateWithLastLocation (Location location) {
        if ((location != null) && GpsEngine.UseLastKnowLocation) {
            if (location.hasAccuracy()) {
                Calendar c = Calendar.getInstance();
                c.add(Calendar.MINUTE, -5);

                Date date = new Date(location.getTime());

                if (date.after(c.getTime())) {
//								Log.i(TAG,"enableGPS: GPS_PROVIDER lastKnownLocation.");
                    updateWithNewLocation(location);
                }
            }
        }
    }

    public static Location GetLastLocation(Context context) {
        Location location = null;

        try {

            if (ActivityCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED && ActivityCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                //Location services disabled
                return null;
            }


            LocationManager locationManager = (LocationManager) context.getSystemService(Context.LOCATION_SERVICE);

            if (locationManager != null) {

                if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                    location = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER);
                }

                if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                    Location netlocation = locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);

                    if ((location != null) && (netlocation != null) && (location.hasAccuracy()) && (netlocation.hasAccuracy())) {
                        if (netlocation.getAccuracy() < location.getAccuracy())
                            location = netlocation;
                    } else if (location == null)
                        location = netlocation;
                }
            }
        } catch (Exception ex) {
//			Log.e(TAG, "Error on GetLastLocation,  " + ex.getMessage());
        }

        return location;
    }

    private void SendMsgToHandler(int msg) {
        if (gpsHandler != null) {
            gpsHandler.sendEmptyMessage(msg);
        } else {
            DisableGPS();
        }
    }

    public void DisableGPS() {
        try {
            // GPS
			//Log.i(TAG, "disableGPS: Disconecting GPS.");

            //BUGGY CODE BarometerEngine
//		  BarometerEngine.getInstance(_context).DisableBarometer ();

            if (!(ActivityCompat.checkSelfPermission(_context, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED && ActivityCompat.checkSelfPermission(_context, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED)) {
                if (locationManager != null) {
                    showLocationTimeout = false;
                    locationManager.removeUpdates(this);
                }
            }

            if (mUpdateTimeTask != null) {
                mHandler.removeCallbacks(mUpdateTimeTask);
                mUpdateTimeTask = null;
            }

            if (_getAltitudeTask != null) {
                _getAltitudeTask.cancel(true);
                _getAltitudeTask = null;
            }

            altHandler = null;

            GpsEngine.IsEnabled = false;

        } catch (Exception ex) {
//			Log.e(TAG, "Error on disableGPS,  " + ex.getMessage());
        }
    }

    public void onLocationChanged(Location location) {
        updateWithNewLocation(location);
//			Log.i(TAG, "gpslocationListener.onLocationChanged");
    }

    public void onProviderDisabled(String provider) {
        updateWithNewLocation(null);

			/* bring up the GPS settings */
        //Gps Location services disabled, can't continue
        SendMsgToHandler(-4);

//			Log.i(TAG, "gpslocationListener.onProviderDisabled provider: "+ provider.toString());
    }

    public void onProviderEnabled(String provider) {
    }

    public void onStatusChanged(String provider, int status, Bundle extras) {
//			Log.i(TAG, "gpslocationListener.onStatusChanged provider: " + provider + " status: " + status);
    }

    private void updateWithNewLocation(Location location) {
        if ((location != null) && IsEnabled) {
            try {
                //BUGGY CODE BarometerEngine
//	        	if (BarometerEngine.IsReady())
//	        		location.setAltitude(BarometerEngine.GetAltitude());

                if (!location.hasAltitude()) {
//					Log.i(TAG,"updateWithNewLocation, location has no altitude. Calling CommitLocationTask2...");

                    if (altHandler == null)
                        altHandler = new GetAltitudeHandler(GpsEngine.this);

                    if (_getAltitudeTask != null) {
                        _getAltitudeTask.cancel(true);
                        _getAltitudeTask = null;
                    }

                    _getAltitudeTask = new GetAltitudeTask(location, altHandler);
                    _getAltitudeTask.executeOnExecutor(AsyncTask.THREAD_POOL_EXECUTOR);

                    return;
                }

                listenedLocations++;
                tmpLocation = location;

                if (avgAltitude == 0) {
                    avgAltitude = location.getAltitude();
                    avgAltitudeCount = 1;
                } else if (Math.abs(location.getAltitude() - avgAltitude) < (avgAltitude * 0.3)) {
                    avgAltitude = avgAltitude + ((location.getAltitude() - avgAltitude) / avgAltitudeCount);
                    avgAltitudeCount++;
                }

//				Log.i(TAG, "AvgAltitude: " +avgAltitude);
                location.setAltitude(avgAltitude);

                if (location.hasAccuracy())
                    if ((location.getAccuracy() <= minAcuraccy) && (!GpsEngine.MustKeepAlive)) {
                        commitLocation(location);
                        return;
                    }

                boolean bestLocationSetted = false;
                if (location.hasAccuracy()) {
                    if (bestTmpLocation == null) {
                        bestTmpLocation = location;
                        bestLocationSetted = true;
                    } else if (location.getAccuracy() < bestTmpLocation.getAccuracy()) {
                        bestTmpLocation = location;
                        bestLocationSetted = true;
                    } else if (location.getAccuracy() < 40) {
                        final double distance = LocationTools.Distance(location.getLatitude(), location.getLongitude(), bestTmpLocation.getLatitude(), bestTmpLocation.getLongitude(), 'K');

                        if (distance > 0.03f) {
                            bestTmpLocation = location;
                            bestLocationSetted = true;
                        }
                    }
                }

                if (!GpsEngine.MustKeepAlive) {
                    if (listenedLocations > maxLocations) {
                        if (bestTmpLocation != null)
                            commitLocation(bestTmpLocation);
                        else
                            commitLocation(location);
                    }
                } else if (bestLocationSetted) {
                    commitLocation(bestTmpLocation);
                }

//				Log.i(TAG,
//						"updateWithNewLocation new location detected.. , acc: "
//								+ location.getAccuracy() + " list: "
//								+ listenedLocations + " , maxLocations: "
//								+ maxLocations + " ,minAcuraccy: "
//								+ minAcuraccy);

            } catch (Exception ex) {
//				Log.e(TAG, "Error on updateWithNewLocation,  " + ex.getMessage());
            }
        }
    }

    private void commitLocation(Location location) {
        if (location != null) {
            try {
//	    		Log.i(TAG, "commitLocation new location commited.. , acc: " + location.getAccuracy());

                //FORCE LOCATION
//                location.setLatitude(42.65283383012571);
//                location.setLongitude(0.646519660949707);
//                location.setAltitude(2894);
//                location.setAccuracy(1);
                //END FORCE LOCATION

                Location = location;
                AltitudeSetted = true;

                //Gps Location recived
                SendMsgToHandler(1);
            } catch (Exception ex) {
//				Log.e(TAG, "Error on commitLocation,  " + ex.getMessage());
            }
        }
//	      else
//	    	  Log.i(TAG, "commitLocation: location is null");
    }

    private void LoadSettings() {
        // Load preferences
        try {
            SharedPreferences sharedPrefs = PreferenceManager.getDefaultSharedPreferences(_context.getApplicationContext());

            LocationTimeoutMilis = Integer.parseInt(sharedPrefs.getString("timeout", ((Integer) LocationTimeoutMilis).toString()));

//	        Log.i(TAG, "Setting loaded ... LocationTimeoutMilis: " + LocationTimeoutMilis);
        } catch (Exception ex) {
//    		Log.e(TAG, "LoadSettings Error: " + ex.getMessage());
        }
    }

    static class GetAltitudeHandler extends Handler {
        private final WeakReference<GpsEngine> mThis;

        GetAltitudeHandler(GpsEngine _this) {
            mThis = new WeakReference<>(_this);
        }

        @Override
        public void handleMessage(Message msg) {
            GpsEngine _this = mThis.get();
            if (_this != null && IsEnabled) {
                if (msg.what == 0) {
                    _this.updateWithNewLocation(GetAltitudeTask.LastSettedLocation);
                }
            }
        }
    }
}

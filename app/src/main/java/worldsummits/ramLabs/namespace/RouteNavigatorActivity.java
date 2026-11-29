package worldsummits.ramLabs.namespace;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.PixelFormat;
import android.location.Location;
import android.os.Bundle;
import android.os.Handler;
import android.os.Message;
import android.preference.PreferenceManager;
import android.view.MotionEvent;
import android.view.View;
import android.view.View.OnTouchListener;
import android.widget.LinearLayout;

import java.lang.ref.WeakReference;

import ramLabs.namespace.common.arEngine.ArEngine;
import ramLabs.namespace.common.arEngine.entities.ArWayPoint;
import ramLabs.namespace.common.arEngine.orientation.Orientation;
import ramLabs.namespace.common.arEngine.orientation.OrientationEngine;
import ramLabs.namespace.common.arEngine.orientation.OrientationUtils;
import ramLabs.namespace.common.arEngine.views.RouteNavigatorLayer;
import ramLabs.namespace.common.engines.RouteRecorder;
import ramLabs.namespace.common.entities.WayPoint;
import ramLabs.namespace.common.util.LocationTools;
import ramLabs.namespace.common.util.Log;
import ramLabs.namespace.common.util.Metrics;
import ramLabs.namespace.common.views.CompassWithRadarView;
import ramLabs.namespace.common.views.RouteNavigatorPanelView;
import worldsummits.ramLabs.namespace.services.gps_service.GpsService;

public class RouteNavigatorActivity extends ArActivity {

    private static boolean _isBatterySaveEnabled = false;

    private RouteNavigatorPanelView customPanelView;
    private CompassWithRadarView customPanelViewCompass;

    private WayPoint rollbackWayPoint;
    private ArWayPoint rollbacViewerkWayPoint;

    private boolean isWaitingFromActivity = false;

    // Settings properties
    private static final double DistanceOfView = 10;
    private boolean Finished = false;

    private double WalkDistanceLeft = 0.0;

    /**
     * Called when the activity is first created.
     */
    @Override
    public void onCreate(Bundle savedInstanceState) {
        try {
            super.onCreate(savedInstanceState);

            customPanelView = new RouteNavigatorPanelView(this);
            ((LinearLayout) findViewById(R.id.linearLayout3)).addView(customPanelView);

            customPanelView.SetBatterySaveEnabled(false);
            customPanelView.setOnTouchListener(onTouchListener);

            // It talks from itself, please refer to android developer documentation.
            getWindow().setFormat(PixelFormat.RGB_565);//RGBA_8888 -> 10 ms, 12 ms , RGB_565 -> 8ms, 10 ms

        } catch (Exception ex) {
            Log.e("RouteNavigatorActivity onCreate Error: ", ex);
        }
    }

    private final OnTouchListener onTouchListener = new OnTouchListener() {

        public boolean onTouch(View v, MotionEvent event) {
            try {
                float _touchedX = event.getX();
                float _touchedY = event.getY();

                // Log.i(TAG, "OnTouchListener touched.... Action: " +
                // event.getAction());

                if (event.getAction() == 1) {
                    if (_isSystemReady) {
                        int buttonSize = (customPanelView.getWidth() / RouteNavigatorPanelView.bottonControlSize);

                        if (_touchedY > (customPanelView.getHeight() - buttonSize)) {
                            if (_touchedX < buttonSize) {
                                ShowMapsActivity();
                                return false;
                            } else if (_touchedX > customPanelView.getWidth() - buttonSize) {
                                _isBatterySaveEnabled = !_isBatterySaveEnabled;

                                if (_isBatterySaveEnabled) {
                                    if (preview != null) {
                                        preview.releaseCamera();
                                    }
                                } else {
                                    prepareCamera();
                                }

                                customPanelView.SetBatterySaveEnabled(_isBatterySaveEnabled);

                                return false;
                            }

                        }
                    }
                }
            } catch (Exception ex) {
                Log.e("OnTouchListener Error: ", ex);
            }

            return true;
        }
    };

    @Override
    protected void GetViewReady() {

        final boolean systemWasReady = _isSystemReady;

        if (!_isSystemReady) {
            if (customPanelViewCompass == null) {
                customPanelViewCompass = new CompassWithRadarView(this);
                ((LinearLayout) findViewById(R.id.linearLayout4)).addView(customPanelViewCompass);
            }
        }

        super.GetViewReady();

        if (!systemWasReady) {
            RouteNavigatorLayer routeNavigatorLayer = new RouteNavigatorLayer(this);
            ArEngine.LayerDrawer.addLayer(routeNavigatorLayer, 2);
        }

    }

    @Override
    protected Location getCurrentLocation() {
        return RouteRecorder.GetInstance().LastLocation;
    }

    private void ShowMapsActivity() {
        try {
            isWaitingFromActivity = true;

            MapsActivity.CurrentLocation = RouteRecorder.GetInstance().LastLocation;
            MapsActivity.SetRouteRecorder(RouteRecorder.GetInstance());
            Intent showMapIntent = new Intent(getBaseContext(),
                    MapsActivity.class);
            startActivityForResult(showMapIntent, 0);
        } catch (Exception ex) {
            // Log.e(TAG, "ShowMapsActivity Error: " + ex.getMessage());
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        try {
            Log.i("RouteNavigatorActivity RESUMED.");

            RouteRecorder.GetInstance().ConnectHandler(new WsApiHandler(this));

            GpsService.setSettings(1, GpsService.CheckAltitudeOnline);

            if (RouteRecorder.GetInstance().LastLocation != null) {
                resumeView();
                ReloadPoints(false);
            }

        } catch (Exception ex) {
            Log.e("Error on RouteNavigatorActivity.onResume, err: ", ex);
        }
    }

    private void ReloadPoints(boolean onlyWaypoints) {
        try {
//			Log.i("ReloadPoints: onlyWaypoints: " + onlyWaypoints);

            if (!Finished) {
                RouteRecorder rRecorder = RouteRecorder.GetInstance();
                rollbackWayPoint = rRecorder.GetRollbackWayPoint();

                if (rollbackWayPoint != null) {
                    final Location location = rRecorder.LastLocation;

                    if (location != null) {

                        WalkDistanceLeft = 0.0;
                        WayPoint prevWayPoint = null;
                        for (WayPoint wayPoint : rRecorder.GetWalkedRoute().Waypoints) {
                            if ((wayPoint != null) && (prevWayPoint != null)) {
                                if (rollbackWayPoint.Index > wayPoint.Index) {
                                    WalkDistanceLeft += LocationTools.Distance(
                                            prevWayPoint.latitude,
                                            prevWayPoint.longitude,
                                            wayPoint.latitude,
                                            wayPoint.longitude, 'K');
                                } else {
                                    break;
                                }
                            }

                            prevWayPoint = wayPoint;
                        }

                        WalkDistanceLeft += LocationTools.Distance(
                                location.getLatitude(),
                                location.getLongitude(),
                                rollbackWayPoint.latitude,
                                rollbackWayPoint.longitude, 'K');

                        if (WalkDistanceLeft < Metrics.RollbackMinDistance) {
                            Finished = true;
                            ShowRollbackEndDialog();
                        }

                        ArEngine.UpdateLocation(location, RouteNavigatorActivity.DistanceOfView, onlyWaypoints);

                    } else {
                        Log.e("ReloadPoints: location is NULL");
                    }
                } else {
                    Log.e("ReloadPoints: rollbackWayPoint is NULL");
                }
            } else {
                Log.i("ReloadPoints: Navigate finished...");
            }

        } catch (Exception ex) {
            Log.e("RouteNavigatorActivity ReloadPoints Error: ", ex);
        }
    }

    private void ShowRollbackEndDialog() {
        new AlertDialog.Builder(this)
                .setIcon(R.drawable.icon)
                .setTitle(getString(R.string.routenavigatoractivity_title))
                .setMessage(getString(R.string.routenavigatoractivity_end))
                .setPositiveButton(getString(android.R.string.yes),
                        new DialogInterface.OnClickListener() {
                            public void onClick(DialogInterface dialog, int id) {
                                finish();
                            }
                        }).show();
    }

    @Override
    public void onPause() {
        try {
            super.onPause();

            Log.i("RouteNavigatorActivity PAUSED.");

            System.gc();

            if (!isWaitingFromActivity) {
                finish();
            }
        } catch (Exception ex) {
            Log.e("Error on RouteNavigatorActivity.onPause, err: ", ex);
        }
    }

    @Override
    public void onDestroy() {
        try {
            super.onDestroy();

            Log.i("RouteNavigatorActivity DESTROYED.");

            if (customPanelView != null) {
                customPanelView.Destroy();
            }
        } catch (Exception ex) {
            Log.e("Error on RouteNavigatorActivity.onDestroy, err: ", ex);
        }
    }

    protected void loadSettings() {
        // Load preferences
        try {
            SharedPreferences sharedPrefs = PreferenceManager
                    .getDefaultSharedPreferences(getApplicationContext());

            Metrics.ShowCompass = sharedPrefs.getBoolean("showCompass",
                    Metrics.ShowCompass);

            Metrics.CameraAnglesSetted = sharedPrefs.getBoolean(
                    "cameraAnglesSetted", Metrics.CameraAnglesSetted);
            float tempHCameraAngle = Float.parseFloat(sharedPrefs.getString(
                    "hCameraAngle", "0"));
            float tempVCameraAngle = Float.parseFloat(sharedPrefs.getString(
                    "vCameraAngle", "0"));

//            Metrics.SummitDensity = 10 - Integer.parseInt(sharedPrefs
//                    .getString("summitDensity",
//                            ((Integer) Metrics.SummitDensity).toString()));

            if ((tempHCameraAngle > 0) && (tempVCameraAngle > 0)
                    && (Metrics.CameraAnglesSetted)) {
                Metrics.HCameraAngle = tempHCameraAngle;
                Metrics.VCameraAngle = tempVCameraAngle;
            }

            // Log.i(TAG, "Setting loaded ...");
        } catch (Exception ex) {
            Log.e("RouteNavigatorActivity LoadSettings Error: ", ex);
        }
    }

    protected void orientationUpdated() {
        try {
            OrientationEngine orientationEng = OrientationEngine.GetInstance();

            Orientation orientation = orientationEng.getOrientation();

            if ((orientation != null) && (customPanelViewCompass != null)) {

                if (rollbackWayPoint != null
                        && RouteRecorder.GetInstance().LastLocation != null) {

                    rollbacViewerkWayPoint = new ArWayPoint(rollbackWayPoint, RouteRecorder.GetInstance().LastLocation);
                    rollbacViewerkWayPoint = OrientationUtils.calculateArData(rollbacViewerkWayPoint,
                            orientation,
                            ArEngine.Floor);
                }

                customPanelViewCompass.SetBearing(orientation.Bearing,
                        rollbacViewerkWayPoint,
                        RouteRecorder.GetInstance().GetWalkedRoute(),
                        RouteRecorder.GetInstance().LastLocation);
            }

            Thread.sleep(1); // Allows views to take some time to refresh

        } catch (Exception ex) {
            //Log.e("OrientationUpdated Error: ", ex);
        }
    }

    protected void locationUpdated(int state) {
        try {

            if (state == 1) {
                if (!_isSystemReady) {
                    GetViewReady();
                }
                customPanelView.SetWalkDistanceLeft(WalkDistanceLeft);
//				Log.i("LocationUpdated executed... " + PointOfInterestMgr.getInstance().VisiblePoints.size() + " visible summits. state: " + state);
            }

        } catch (Exception ex) {
            Log.e("LocationUpdated Error: ", ex);
        }
    }

    @Override
    protected void areaDataReady() {
        ReloadPoints(false);
    }

    static class WsApiHandler extends Handler {
        private final WeakReference<RouteNavigatorActivity> mThis;

        WsApiHandler(RouteNavigatorActivity _this) {
            mThis = new WeakReference<>(_this);
        }

        @Override
        public void handleMessage(Message msg) {
            RouteNavigatorActivity _this = mThis.get();
            if (_this != null) {
                if (msg.what == 0) {
                    // Gps Location received
                    _this.ReloadPoints(false);
                }
            }
        }
    }

}
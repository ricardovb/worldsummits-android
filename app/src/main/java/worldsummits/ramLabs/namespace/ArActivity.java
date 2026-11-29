package worldsummits.ramLabs.namespace;

import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.graphics.Color;
import android.hardware.Sensor;
import android.hardware.SensorManager;
import android.location.Location;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.view.KeyEvent;
import android.view.View;
import android.view.View.OnClickListener;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.lang.ref.WeakReference;
import java.util.List;

import ramLabs.namespace.common.arEngine.ArEngine;
import ramLabs.namespace.common.arEngine.IArRepository;
import ramLabs.namespace.common.arEngine.orientation.OrientationEngine;
import ramLabs.namespace.common.camera.Preview;
import ramLabs.namespace.common.camera.Preview.OnCustomEventListener;
import ramLabs.namespace.common.engines.RouteManager;
import ramLabs.namespace.common.engines.location.PointOfInterestMgr;
import ramLabs.namespace.common.entities.PointOfInterest;
import ramLabs.namespace.common.entities.Route;
import ramLabs.namespace.common.util.ExceptionHandler;
import ramLabs.namespace.common.util.Log;
import ramLabs.namespace.common.util.Metrics;
import ramLabs.namespace.common.util.ResourcesTool;
import ramLabs.namespace.common.util.UITools;
import worldsummits.ramLabs.namespace.mvp.views.activities.BaseActivity;

public abstract class ArActivity extends BaseActivity {

    protected boolean _isSystemReady = false;

    protected Preview preview;

    protected SensorManager sensorManager;

    protected boolean errorMessageShown;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Thread.setDefaultUncaughtExceptionHandler(new ExceptionHandler(this));

        try {
            Log.i("Starting ArActivity...");

            Metrics.PACKAGE = Consts.PACKAGE;
            Metrics.LOG_TAG = Consts.LOG_TAG;

            Metrics.Density = this.getResources().getDisplayMetrics().density;

            InitResourcesTool();

            Metrics.SetScreenSize(this.getResources().getDisplayMetrics().widthPixels,
                    this.getResources().getDisplayMetrics().heightPixels,
                    ((WindowManager) getSystemService(Context.WINDOW_SERVICE)).getDefaultDisplay().getRotation());

            loadSettings();

            UITools.setTextSize(Metrics.TextSize);

            setContentView(R.layout.gosummit_activity);

        } catch (Exception ex) {
            Log.e("ArActivity onCreate Error: ", ex);
        }
    }

    protected void GetViewReady() {
        if (!_isSystemReady) {
            _isSystemReady = true;

            prepareCamera();

            OrientationEngine.IsOnCalibrateMode = false;

            if (ArEngine.LayerDrawer == null) {

                if (!RouteManager.GetInstance().GetRoutesLoaded()) {
                    RouteManager.GetInstance().ConnectHandler(new WsApiHandler(ArActivity.this));
                }

                ArEngine.Prepare(this,
                        new LocationUpdatedHandler(this),
                        new IArRepository<PointOfInterest>() {
                            @Override
                            public List<PointOfInterest> getItems(Location location) {
                                return PointOfInterestMgr.GetInstance().GetNearestPoints(location,
                                        Metrics.DistanceOfView,
                                        Metrics.DistanceOfView,
                                        new GetAreaPointsHandler (ArActivity.this));
                            }
                        },
                        new IArRepository<Route>() {
                            @Override
                            public List<Route> getItems(Location location) {
                                return RouteManager.GetInstance().GetNearRoutes(location, Metrics.AreaDistanceOfView);
                            }
                        },
                        ((LinearLayout) findViewById(R.id.linearLayout2)));


                ArEngine.StartRendering();
            }

            prepareCompass();

            ArEngine.UpdateLocation(getCurrentLocation(), Metrics.DistanceOfView, false);
        }
    }

    protected void prepareCamera() {
        try {

            if (preview == null) {
                preview = new Preview(this);
                ((FrameLayout) findViewById(R.id.frameLayoutMain)).addView(preview, 0);
                preview.setCameraAnglesDetectedListener(new OnCustomEventListener() {
                    public void onEvent() {

                        if (!Metrics.CameraAnglesSetted) {
                            //Log.i(TAG, "Camera Angles Detected .....");
                            Metrics.HCameraAngle = Preview.HCameraAngle;
                            Metrics.VCameraAngle = Preview.VCameraAngle;
                        }

                        onCameraReady();
                    }
                });
            } else {
                preview.prepareCamera();
            }

        } catch (Exception ex) {
            Log.e("Error on prepareCamera,  ", ex);
        }
    }

    protected void disableCamera() {
        if (preview != null) {
            preview.releaseCamera();
        }
    }

    protected void prepareCompass() {
        try {
            // COMPASS
            //Log.i(TAG, "prepareCompass: Preparing COMPASS...");

            OrientationEngine.GetInstance().Start(new OrientationUpdatedHandler(this), getCurrentLocation());

            if (sensorManager == null) {
                sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
            }

            if (sensorManager != null) {
                Sensor rsensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR);
                if (rsensor != null) {

                    sensorManager.registerListener(OrientationEngine.GetInstance(),
                            rsensor,
                            SensorManager.SENSOR_DELAY_GAME);

                } else {

                    Sensor accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
                    Sensor magField = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD);

                    if ((accelerometer != null) && (magField != null)) {
                        sensorManager.registerListener(OrientationEngine.GetInstance(),
                                accelerometer,
                                SensorManager.SENSOR_DELAY_GAME);
                        sensorManager.registerListener(OrientationEngine.GetInstance(),
                                magField,
                                SensorManager.SENSOR_DELAY_GAME);

                        //Log.i(TAG, "updateOrientation: sensorManager Listeners registered ... ");
                    } else {
                        //Log.e(Consts.LOG_TAG, "Error on prepareCompass,  " + getString(R.string.app_main_msg_sensor_error));
                        ShowErrorAndForceCloseDialog(getString(R.string.app_main_msg_sensor_error));
                    }
                }
            } else {
                //Log.e(Consts.LOG_TAG, "Error on prepareCompass,  " + getString(R.string.app_main_msg_sensor_error));
                ShowErrorAndForceCloseDialog(getString(R.string.app_main_msg_sensor_error));
            }

        } catch (Exception ex) {
            Log.e("Error on prepareCompass,  ", ex);
            ShowErrorAndForceCloseDialog(getString(R.string.app_main_msg_sensor_error));
        }
    }

    protected void disableCompass() {
        OrientationEngine.GetInstance().Stop();

        if (sensorManager != null) {
            sensorManager.unregisterListener(OrientationEngine.GetInstance());
            sensorManager = null;
        }
    }

    protected void resumeView () {

        if (!_isSystemReady) {
            GetViewReady();
        } else {
            prepareCompass();
            prepareCamera();
        }

        ArEngine.onResume();
    }

    @Override
    public void onPause() {
        try {

            super.onPause();

            Log.i("ArActivity PAUSED.");
            disableCompass();
            disableCamera();
            ArEngine.onPause();

        } catch (Exception ex) {
            Log.e("Error on ArActivity.onPause, err: ", ex);
        }
    }

    @Override
    public void onDestroy() {
        try {
            super.onDestroy();

            Log.i("ArActivity DESTROYED.");
            ArEngine.onDestroy();

            unbindDrawables(findViewById(R.id.RootView));
            System.gc();

        } catch (Exception ex) {
            Log.e("Error on onDestroy, err: ", ex);
        }
    }

    protected void unbindDrawables(View view) {
        if (view.getBackground() != null) {
            view.getBackground().setCallback(null);
        }
        if (view instanceof ViewGroup) {
            for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++) {
                unbindDrawables(((ViewGroup) view).getChildAt(i));
            }

            try {
                ((ViewGroup) view).removeAllViews();
            } catch (UnsupportedOperationException mayHappen) {
                // AdapterViews, ListViews and potentially other ViewGroups don’t support the removeAllViews operation
            }
        }
    }

    protected void ShowErrorAndForceCloseDialog(String errorMsg) {
        if (!errorMessageShown) {
            errorMessageShown = true;

            final Dialog dialog = new Dialog(this);
            dialog.setTitle(getString(R.string.app_name));

            LinearLayout ll = new LinearLayout(this);
            ll.setOrientation(LinearLayout.VERTICAL);

            TextView tv = new TextView(this);
            tv.setText(errorMsg);
            //tv.setWidth(240);
            tv.setTextColor(Color.LTGRAY);
            tv.setPadding(4, 0, 4, 10);
            ll.addView(tv);

            Button b2 = new Button(this);
            b2.setText(getString(android.R.string.ok));
            b2.setOnClickListener(new OnClickListener() {
                public void onClick(View v) {
                    dialog.dismiss();
                    finish();
                }
            });
            ll.addView(b2);

            dialog.setOnKeyListener(new Dialog.OnKeyListener() {
                public boolean onKey(DialogInterface arg0, int keyCode,
                                     KeyEvent event) {
                    if (keyCode == KeyEvent.KEYCODE_BACK) {
                        arg0.dismiss();
                        finish();
                    }
                    return true;
                }
            });

            // Showing Alert Message
            dialog.setContentView(ll);
            dialog.show();
        }
    }

    static class OrientationUpdatedHandler extends Handler {
        private final WeakReference<ArActivity> mThis;

        OrientationUpdatedHandler(ArActivity _this) {
            mThis = new WeakReference<>(_this);
        }

        @Override
        public void handleMessage(Message msg) {
            ArActivity _this = mThis.get();
            if ((_this != null) && ArEngine.IsRunning) {
                _this.orientationUpdated();
            }
        }
    }

    static class LocationUpdatedHandler extends Handler {
        private final WeakReference<ArActivity> mThis;

        LocationUpdatedHandler(ArActivity _this) {
            mThis = new WeakReference<>(_this);
        }

        @Override
        public void handleMessage(Message msg) {
            ArActivity _this = mThis.get();
            if ((_this != null) && ArEngine.IsRunning) {
                _this.locationUpdated(msg.what);
            }
        }
    }

    static class GetAreaPointsHandler extends Handler {
        private final WeakReference<ArActivity> mThis;

        GetAreaPointsHandler(ArActivity _this) {
            super(Looper.getMainLooper());
            mThis = new WeakReference<>(_this);
        }

        @Override
        public void handleMessage(Message msg) {
            ArActivity _this = mThis.get();
            if ((_this != null) && ArEngine.IsRunning) {
                if (msg.what == PointOfInterestMgr.AREAPOIS_UPDATE_COMPLETE) {
                    _this.areaDataReady();
                }
            }
        }
    }

    static class WsApiHandler extends Handler {
        private final WeakReference<ArActivity> mThis;

        WsApiHandler(ArActivity _this) {
            mThis = new WeakReference<>(_this);
        }

        @Override
        public void handleMessage(Message msg) {
            try {
                ArActivity _this = mThis.get();
                if (_this != null) {
                    if (msg.what == 50) {
                        //Routes Loaded
                        _this.areaDataReady();
                    }
                }
            } catch (Exception ex) {
                Log.e("WsApiHandler.handleMessage Error: ", ex);
            }
        }
    }

    protected void InitResourcesTool() {
        ResourcesTool.Init(R.drawable.icon,
                R.drawable.downarrow,
                R.drawable.downarrowred,
                R.drawable.downarrowblue,
                R.drawable.downarrowlightblue,
                R.drawable.refugiocuidado,
                R.drawable.refugiolibre,
                R.drawable.vivaccubierto,
                R.drawable.vivac,
                R.drawable.fuente,
                R.drawable.accomplished,
                R.drawable.danger,
                R.drawable.parking,
                R.drawable.camping,
                R.drawable.mountain,
                R.drawable.collado,
                R.drawable.mirador,
                R.drawable.puente,
                R.drawable.cruce,
                R.drawable.info,
                R.drawable.compass,
                R.drawable.zoom_slider,
                R.drawable.zoom_in,
                R.drawable.zoom_pointer,
                R.drawable.menubutton,
                R.drawable.camera,
                R.drawable.mapa,
                R.drawable.adjustarrows,
                R.drawable.adjust,
                R.drawable.adjustsetted,
                R.drawable.saveadjust,
                R.drawable.canceladjust,
                R.drawable.resetadjust,
                R.drawable.rotate_screen,
                R.drawable.batterysave,
                R.drawable.batterysave_enabled,
                R.drawable.poilist,
                R.drawable.search_poi,
                R.string.app_name,
                R.string.app_cust_panel_view_altitudetxt,
                R.string.app_main_photo_folder,
                R.string.routenavigatoractivity_distance,
                R.string.routenavigatoractivity_continuewalking,
                R.string.routenavigatoractivity_turnleft,
                R.string.routenavigatoractivity_turnright,
                R.string.routenavigatoractivity_routestart,
                R.string.app_cust_panel_view_calibratingtxt,
                R.string.app_cust_panel_view_calibratehelptxt);
    }

    //EVENTS
    protected void onCameraReady () {}

    //ABSTRACT GETTERS
    protected abstract void loadSettings();
    protected abstract Location getCurrentLocation();
    protected abstract void locationUpdated(int state);
    protected abstract void areaDataReady();
    protected abstract void orientationUpdated();
}
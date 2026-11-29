package worldsummits.ramLabs.namespace;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.app.ProgressDialog;
import android.content.ComponentName;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.ServiceConnection;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.drawable.AnimationDrawable;
import android.location.Location;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.IBinder;
import android.os.Message;
import android.os.SystemClock;
import android.preference.PreferenceManager;
import android.provider.MediaStore;
import android.text.InputType;
import android.view.KeyEvent;
import android.view.View;
import android.view.View.OnClickListener;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.lang.ref.WeakReference;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;

import ramLabs.namespace.common.engines.ExpansionsManager;
import ramLabs.namespace.common.engines.LocationEngine;
import ramLabs.namespace.common.engines.RouteManager;
import ramLabs.namespace.common.engines.RouteRecorder;
import ramLabs.namespace.common.engines.SectorManager;
import ramLabs.namespace.common.engines.location.PointOfInterestMgr;
import ramLabs.namespace.common.entities.PointOfInterest;
import ramLabs.namespace.common.entities.Route;
import ramLabs.namespace.common.entities.WayPoint;
import ramLabs.namespace.common.helpers.InternetConnectionHelper;
import ramLabs.namespace.common.helpers.PoiBitmapsHelper;
import ramLabs.namespace.common.offlineMaps.OfflineMapsMgr;
import ramLabs.namespace.common.offlineMaps.providers.MapProviderFactory;
import ramLabs.namespace.common.util.ExceptionHandler;
import ramLabs.namespace.common.util.LocationTools;
import ramLabs.namespace.common.util.Log;
import ramLabs.namespace.common.util.Metrics;
import ramLabs.namespace.common.util.ResourcesTool;
import ramLabs.namespace.common.util.UITools;
import ramLabs.namespace.common.util.image.ImageSaver;
import ramLabs.namespace.common.views.PlotView;
import ramLabs.namespace.common.views.RouteMapView;
import worldsummits.ramLabs.namespace.mvp.views.activities.BaseActivity;
import worldsummits.ramLabs.namespace.services.gps_service.GpsService;


public class TrackerActivity extends BaseActivity {

    private static final int DISMISSED_ACTIVITY = 0;
    private static final int WAITING_ACTIVITY = 1;
    private static final int PHOTO_ACTIVITY = 2;
    private static final int SUGGEST_ACTIVITY = 5;
    private static final int EDITDESC_ACTIVITY = 6;
    private static final int SETTINGS_ACTIVITY = 7;
    private static final int LOCSETTINGS_ACTIVITY = 8;
    private static final int OFFLINEMAPS_SETTINGS_ACTIVITY = 9;

    private Button fabPhoto;
    private Button fabRollback;
    private ImageButton centerOnLocationButton;
    private WsApiHandler wsApiHandler;
    private PhotoHandler photoHandler;

    private ProgressDialog m_ProgressDialog = null;

    private GpsService mBoundService;
    private boolean mIsBound = false;
    private boolean IsFinishing = false;
    private boolean WaitingForSettingsActivity = false;

    private PlotView altPlotView;
    private RouteMapView routeMapView;

    private Handler mTimerHandler;
    private Runnable mTimerTask;
    private OfflineMapsHandler mOffMapsHandler;

    private AnimationDrawable yourAnimation;

    private static Uri lastImageUri;

    private boolean isOnRouteEdit = false;
    private boolean IsFocused = false;
    private boolean isFABOpen = false;
    private HashMap<Integer, Boolean> _isBottomSheetOpenMap;

    private float STATS_PANEL_HEIGHT;
    private float POI_PANEL_HEIGHT;
    private float SECTOR_PANEL_HEIGHT;

    private final ServiceConnection mConnection = new ServiceConnection() {
        public void onServiceConnected(ComponentName className, IBinder service) {
            // This is called when the connection with the service has been
            // established, giving us the service object we can use to
            // interact with the service.  Because we have bound to a explicit
            // service that we know is running in our own process, we can
            // cast its IBinder to a concrete class and directly access it.
            mBoundService = ((GpsService.GpsBinder) service).getService();
            mIsBound = true;
            //Toast.makeText(TrackerActivity.this, "onServiceConnected", Toast.LENGTH_LONG).show();
        }

        public void onServiceDisconnected(ComponentName className) {
            // This is called when the connection with the service has been
            // unexpectedly disconnected -- that is, its process crashed.
            // Because it is running in our same process, we should never
            // see this happen.
            mBoundService = null;
            mIsBound = false;
            //Toast.makeText(TrackerActivity.this, "onServiceDisconnected", Toast.LENGTH_LONG).show();
        }
    };


    @Override
    public void onCreate(Bundle savedInstanceState) {

        try {

            super.onCreate(savedInstanceState);

            Thread.setDefaultUncaughtExceptionHandler(new ExceptionHandler(this));

            setContentView(R.layout.tracker_activity);

            Metrics.PACKAGE = Consts.PACKAGE;
            Metrics.Density = this.getResources().getDisplayMetrics().density;

            Log.i("TrackerActivity onCreate ...");

            LoadSettings();
            LoadOfflineMapsSettings();
            InitResourcesTool();

            findViewById(R.id.linearLayoutGettingLocation).setVisibility(View.VISIBLE);
            findViewById(R.id.linearLayoutReady).setVisibility(View.INVISIBLE);

            ((TextView) findViewById(R.id.textViewMsg)).setText(getString(R.string.app_main_location_get));

            Button settingsButton = findViewById(R.id.settingsButton);
            settingsButton.setOnClickListener(v -> {
                Intent settingsIntent = new Intent(getBaseContext(), TrackerSettingsActivity.class);
                startActivityForResult(settingsIntent, SETTINGS_ACTIVITY);
            });

            Button settingsButton2 = findViewById(R.id.settingsButton2);
            settingsButton2.setOnClickListener(v -> {
                Intent settingsIntent = new Intent(getBaseContext(), TrackerSettingsActivity.class);
                startActivityForResult(settingsIntent, SETTINGS_ACTIVITY);
            });

            Button downloadRoutesBtn = findViewById(R.id.buttonDownloadRoutes);
            downloadRoutesBtn.setOnClickListener(v -> {
                SearchRoutesActivity.SelectedRoute = null;
                SearchRoutesActivity.SettedLocation = RouteRecorder.GetInstance().LastLocation;
                Intent routesIntent = new Intent(getBaseContext(), SearchRoutesActivity.class);
                startActivityForResult(routesIntent, 1);
            });

            final ImageView imageView = findViewById(R.id.blankImageView);
            imageView.setBackgroundResource(R.drawable.getting_position);
            yourAnimation = (AnimationDrawable) imageView.getBackground();
            imageView.post(() -> yourAnimation.start());


            // FAB Menu button
            OnClickListener fabMenuBtnClickListener = view -> {
                if(!isFABOpen)
                {
                    showFABMenu();
                }
                else
                {
                    closeFABMenu();
                }
            };
            findViewById(R.id.fabMenu).setOnClickListener(fabMenuBtnClickListener);
            findViewById(R.id.fabMenuClose).setOnClickListener(fabMenuBtnClickListener);
            isFABOpen = false;

            fabPhoto = findViewById(R.id.fabPhoto);
            fabPhoto.setOnClickListener(v -> {
                closeFABMenu();
                launchTakePictureIntent();
            });

            Button fabMapsSettings = findViewById(R.id.fabMapsSettings);
            fabMapsSettings.setOnClickListener(v -> {
                closeFABMenu();

                final Location lastLoc = RouteRecorder.GetInstance().LastLocation;

                TrackeOMSettingsActivity.AvailableMaps = MapProviderFactory.GetAvailableMaps(lastLoc.getLatitude(), lastLoc.getLongitude());

                Intent omSettingsIntent = new Intent(getBaseContext(), TrackeOMSettingsActivity.class);
                startActivityForResult(omSettingsIntent, OFFLINEMAPS_SETTINGS_ACTIVITY);
            });

            Button fabGMaps = findViewById(R.id.fabGMaps);
            fabGMaps.setOnClickListener(v -> {
                closeFABMenu();
                MapsActivity.CurrentLocation = RouteRecorder.GetInstance().LastLocation;
                MapsActivity.SetRouteRecorder(RouteRecorder.GetInstance());
                MapsActivity.SettedRoute = RouteRecorder.GetInstance().GetWalkedRoute();
                Intent showMapIntent = new Intent(getBaseContext(), MapsActivity.class);
                startActivityForResult(showMapIntent, DISMISSED_ACTIVITY);
            });

            Button fabSuggestPoi = findViewById(R.id.fabSuggestPoi);
            fabSuggestPoi.setOnClickListener(v -> {
                closeFABMenu();
                ShowSuggestPoiDialog();
            });

            Button fabShowViewer = findViewById(R.id.fabShowViewer);
            fabShowViewer.setOnClickListener(v -> {
                closeFABMenu();
                LocationEngine.IsGpsLocation = true;
                LocationEngine.Location = RouteRecorder.GetInstance().LastLocation;

                Intent goSummitActivity = new Intent(getBaseContext(), GoSummitActivity.class);
                startActivityForResult(goSummitActivity, DISMISSED_ACTIVITY);
            });

            Button fabEditDesc = findViewById(R.id.fabEditDesc);
            fabEditDesc.setOnClickListener(v -> {
                closeFABMenu();
                PublishRouteActivity.WalkedRoute = RouteRecorder.GetInstance().GetWalkedRoute();
                PublishRouteActivity.IsOnEdit = true;

                Intent uploadRouteActivity = new Intent(getBaseContext(), PublishRouteActivity.class);
                startActivityForResult(uploadRouteActivity, EDITDESC_ACTIVITY);
            });

            fabRollback = findViewById(R.id.fabRollback);
            fabRollback.setAlpha(0.4f);
            fabRollback.setEnabled(false);

            findViewById(R.id.buttonCancelLocaton).setOnClickListener(v -> ForceStop());

            altPlotView = new PlotView(this);
            ((LinearLayout) findViewById(R.id.linearLayoutAltPlot)).addView(altPlotView);

            // Set offline mapps handler
            mOffMapsHandler = new OfflineMapsHandler(TrackerActivity.this);
            OfflineMapsMgr.mapsProviderHandler = mOffMapsHandler;

            routeMapView = new RouteMapView(this);
            routeMapView.setListener(new RouteMapView.RouteMapViewListener() {
                @Override
                public void onLocationClicked(double latitude, double longitude) {
                    routeMapView.centerOnLocation(latitude, longitude);
                }

                @Override
                public void onPointOfInterestClicked(PointOfInterest poi) {
                    routeMapView.setSelectedPoi(poi);
                    routeMapView.centerOnLocation(poi.latitude, poi.longitude);
                    showPoiPanel(poi);
                }

                @Override
                public void onSectorClicked(Route sector, int wpIdx) {
                    routeMapView.setSelectedSector(sector);
                    routeMapView.centerOnRoute(sector);
                    showSectorPanel(sector);
                }

                @Override
                public void onXYMoved(float x, float y) {
                    if (((int)x != 0) || ((int)y != 0))
                    {
                        centerOnLocationButton.setVisibility(View.VISIBLE);
                    }
                }
            });

            LinearLayout linearLayoutMap = findViewById(R.id.linearLayoutMap);
            linearLayoutMap.addView(routeMapView);

            centerOnLocationButton = findViewById(R.id.centerOnLocationButton);
            centerOnLocationButton.setOnClickListener(v -> {
                routeMapView.clearMovedXY();
                centerOnLocationButton.setVisibility(View.GONE);
            });
            centerOnLocationButton.setVisibility(View.GONE);

            // Prepare bottom sheets
            findViewById(R.id.btnBottomSheetStats).setOnClickListener(view ->
            {
                //hideBottomPanels();
                closeBottomSheets();

                LinearLayout statsPanel = findViewById(R.id.trackerBottomSheetStats);
                statsPanel.setVisibility(View.VISIBLE);
                statsPanel.invalidate();

                showBottomSheet(R.id.trackerBottomSheetStatsWrapper);
            });

            findViewById(R.id.btnBottomSheetCloseStats).setOnClickListener(view -> {
                closeBottomSheet(R.id.trackerBottomSheetStatsWrapper);
            });
            findViewById(R.id.btnBottomSheetClosePoi).setOnClickListener(view -> {
                routeMapView.clearSelectedPois();
                closeBottomSheet(R.id.trackerBottomSheetPoiWrapper);
            });
            findViewById(R.id.btnBottomSheetCloseSector).setOnClickListener(view -> {
                routeMapView.clearSelectedSectors();
                closeBottomSheet(R.id.trackerBottomSheetSectorWrapper);
            });

            _isBottomSheetOpenMap = new HashMap<>();
            _isBottomSheetOpenMap.put(R.id.trackerBottomSheetStatsWrapper, false);
            _isBottomSheetOpenMap.put(R.id.trackerBottomSheetPoiWrapper, false);
            _isBottomSheetOpenMap.put(R.id.trackerBottomSheetSectorWrapper, false);

            //Prepares route and sector managers if not ready
            RouteManager.GetInstance();
            SectorManager.GetInstance();

        } catch (Exception ex) {
            Log.e("Error on TrackerActivity.onCreate, err: ", ex);
        }
    }

    private void ForceStop() {
        Log.i("TrackerActivity forceStop");
        StopTracker();
        finish();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);

        Log.i("TrackerActivity onNewIntent");
        setIntent(intent);
    }

    @Override
    public void onResume() {
        super.onResume();
        try {
            Log.i("TrackerActivity onResume");

            if (IsFinishing) {
                Log.i("TrackerActivity onResume IsFinishing....");
                IsFinishing = false;
                finish();
                return;
            }

            ConnectWsApi();

            // Waiting for settings activity
            if (WaitingForSettingsActivity)//Changed 3.1
            {
                Log.i("TrackerActivity onResume WaitingForSettingsActivity....");
                WaitingForSettingsActivity = false;
                RouteRecorder.GetInstance().ResetElapsedSeconds();
                if (mIsBound)
                    mBoundService.restart(true);
            }//End Changed 3.1

            IsFocused = true;

            if (!RouteRecorder.GetInstance().IsReadyForRecording()) {
                Log.i("TrackerActivity onResume StartTracker....");
                StartTracker();
            } else {
                Log.i("TrackerActivity onResume doBindService....");
                doBindService();
                PrepareButtons();
                if ((RouteRecorder.GetInstance().IsRecording()))// || (RouteRecorder.getInstance().IsRecovering()))
                {
                    EnableTimer();
                    findViewById(R.id.RelativeLayoutHelp).setVisibility(View.GONE);
                    LocationRecived();
                }
            }
        } catch (Exception ex) {
            Log.e("Error on onResume, err: ", ex);
        }
    }

    @Override
    public void onPause() {
        try {
            super.onPause();

            IsFocused = false;

            Log.i("TrackerActivity onPause");

            if (RouteRecorder.GetInstance().IsRecording()) {
                //Toast.makeText(TrackerActivity.this, "Tracker is running, DisableTimer & UnbindService", Toast.LENGTH_LONG).show();
                DisableTimer();
                doUnbindService();
            } else {
                StopTracker();
            }

        } catch (Exception ex) {
            Log.e("Error on onPause, err: ", ex);
        }
    }

    @Override
    public void onDestroy() {
        try {
            super.onDestroy();

            Log.i("TrackerActivity DESTROYED.");

            altPlotView.destroy();
            routeMapView.destroy();

            unbindDrawables(findViewById(R.id.TrackerRootView));

            wsApiHandler = null;
            photoHandler = null;

            System.gc();
        } catch (Exception ex) {
            Log.e("Error on onDestroy, err: ", ex);
        }
    }

    private void unbindDrawables(View view) {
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

    private void showFABMenu(){
        isFABOpen=true;
        LinearLayout fabMenuPanel = findViewById(R.id.fabMenuPanel);
        fabMenuPanel.setVisibility(View.VISIBLE);
        fabMenuPanel.animate().translationY(0);
    }

    private void closeFABMenu(){
        isFABOpen=false;
        LinearLayout fabMenuPanel = findViewById(R.id.fabMenuPanel);
        fabMenuPanel.animate().translationY(-1.1f * fabMenuPanel.getHeight()).withEndAction(() -> fabMenuPanel.setVisibility(View.GONE));
    }

    private void showBottomSheet(int layoutBottomSheetId) {
        if (!_isBottomSheetOpenMap.get(layoutBottomSheetId)) {
            _isBottomSheetOpenMap.put(layoutBottomSheetId, true);

            LinearLayout layoutBottomSheet = findViewById(layoutBottomSheetId);
            LinearLayout linearLayoutMap = findViewById(R.id.linearLayoutMap);

            layoutBottomSheet.animate()
                    .y(linearLayoutMap.getHeight()).withEndAction(() -> {
                            layoutBottomSheet.setVisibility(View.VISIBLE);
                            layoutBottomSheet.invalidate();
                        })
                    .translationY(linearLayoutMap.getHeight() - layoutBottomSheet.getHeight());
        }
    }

    private void closeBottomSheet(int layoutBottomSheetId) {
        if (_isBottomSheetOpenMap.get(layoutBottomSheetId)) {
            _isBottomSheetOpenMap.put(layoutBottomSheetId, false);

            LinearLayout layoutBottomSheet = findViewById(layoutBottomSheetId);
            LinearLayout linearLayoutMap = findViewById(R.id.linearLayoutMap);
            layoutBottomSheet.animate().translationY(1.1f * linearLayoutMap.getHeight()).withEndAction(() ->
            {
                layoutBottomSheet.setVisibility(View.GONE);
            });
        }
    }

    private void closeBottomSheets()
    {
        closeBottomSheet(R.id.trackerBottomSheetStatsWrapper);
        closeBottomSheet(R.id.trackerBottomSheetPoiWrapper);
        closeBottomSheet(R.id.trackerBottomSheetSectorWrapper);
    }

    private void HideRoutesLoadingProgress() {
        UITools.DismissDialog(m_ProgressDialog);
        CheckRouteToContinueAndStartRecording();
    }

    private void RefreshTimerAndAccuracy() //Changed 3.1
    {
        ((TextView) findViewById(R.id.textViewMsg)).setText(getString(R.string.app_main_location_get) + ", " + RouteRecorder.GetInstance().GetRestingTime() + "s");

        String atTimeStr = "";
        if (RouteRecorder.GetInstance().LastLocation != null)
        {
            int elapsedSecs = (int)((Calendar.getInstance().getTimeInMillis() - RouteRecorder.GetInstance().LastLocation.getTime()) / 1000);
            atTimeStr = elapsedSecs + "s - ";
        }

        String numSatsStr = "";
        if (GpsService.IsConnectedSatellitesAvailable)
        {
            numSatsStr = ", Sats: " + GpsService.ConnectedSatellites;
        }

        if (RouteRecorder.GetInstance().CurrentAcurracy > 0)
        {
            ((TextView) findViewById(R.id.textViewMsgDetails)).setText(atTimeStr + getString(R.string.tracker_impaccuracy, RouteRecorder.GetInstance().CurrentAcurracy) + numSatsStr);
        }
        else if (RouteRecorder.GetInstance().LastLocation != null)
        {
            if (RouteRecorder.GetInstance().LastLocation.hasAltitude())
            {
                ((TextView) findViewById(R.id.textViewMsgDetails)).setText(atTimeStr + "No GPS Accuracy" + numSatsStr);
            }
            else
            {
                ((TextView) findViewById(R.id.textViewMsgDetails)).setText(atTimeStr + "No GPS Altitude" + numSatsStr);
            }
        }
        else
        {
            ((TextView) findViewById(R.id.textViewMsgDetails)).setText(atTimeStr + getString(R.string.expansions_activity_pleasewait) + numSatsStr);
        }
    }

    private void PrepareButtons() {
        findViewById(R.id.linearLayoutGettingLocation).setVisibility(View.GONE);
        findViewById(R.id.linearLayoutReady).setVisibility(View.VISIBLE);

        if (!RouteRecorder.GetInstance().IsRecording())// && !RouteRecorder.getInstance().IsRecovering())
        {
            findViewById(R.id.recButton).setOnClickListener(v -> {
//			    	Log.i("OnTouchListener Start Recording Clicked");

                if (!RouteManager.GetInstance().GetRoutesLoaded()) {
                    if (wsApiHandler == null)
                        wsApiHandler = new WsApiHandler(TrackerActivity.this);

                    RouteManager.GetInstance().ConnectHandler(wsApiHandler);

                    if (m_ProgressDialog == null)
                        m_ProgressDialog = ProgressDialog.show(TrackerActivity.this,
                                getString(R.string.expansions_activity_pleasewait), getString(R.string.expansions_activity_gettinginfo), true);

                    return;
                }

                CheckRouteToContinueAndStartRecording();

            });

            findViewById(R.id.RelativeLayoutReady).setVisibility(View.VISIBLE);
            findViewById(R.id.RelativeLayoutRecording).setVisibility(View.GONE);

        } else {

            findViewById(R.id.stopButton).setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    //Log.i(TAG, "OnTouchListener stop Recording Clicked");
                    ShowStopConfirmDialog();
                }
            });

            if (getBaseContext().getPackageManager().hasSystemFeature(PackageManager.FEATURE_CAMERA)) {
                fabPhoto.setVisibility(View.VISIBLE);
            }

            findViewById(R.id.RelativeLayoutReady).setVisibility(View.GONE);
            findViewById(R.id.RelativeLayoutRecording).setVisibility(View.VISIBLE);
        }
    }

    private void CheckRouteToContinueAndStartRecording() {
        final Route latestRoute = RouteManager.GetInstance().GetLatestRoute();

        if (latestRoute != null) {
            final WayPoint lastWaypoint = latestRoute.Waypoints.get(latestRoute.Waypoints.size() - 1);

            final double distance = LocationTools.Distance(lastWaypoint.latitude, lastWaypoint.longitude, RouteRecorder.GetInstance().LastLocation.getLatitude(), RouteRecorder.GetInstance().LastLocation.getLongitude(), 'K');

            if (distance < 0.2) {
                //Its possible to continue route
                ShowContinueRouteDialog(latestRoute);
            } else
                StartRecording(null);
        } else
            StartRecording(null);
    }

    private void StartRecording(Route routeToContinue) {

        Log.i("StartRecording ..... ");

        isOnRouteEdit = false;
        PointOfInterest poi = RouteRecorder.GetInstance().StartRecording(routeToContinue);

        findViewById(R.id.RelativeLayoutHelp).setVisibility(View.GONE);
        LocationRecived();
        EnableTimer();

        if (mIsBound) {
            mBoundService.setRecordingNotification();

            if (poi != null)
                mBoundService.setAscentNotification(poi);
        }

        Toast.makeText(TrackerActivity.this, getBaseContext().getString(R.string.tracker_recording), Toast.LENGTH_LONG).show();
        PrepareButtons();
    }

    private void ShowContinueRouteDialog(final Route routeToContinue) {
        new AlertDialog.Builder(this)
                .setIcon(R.drawable.icon)
                .setTitle(getString(R.string.tracker_recording))
                .setMessage(getString(R.string.tracker_continueroute, routeToContinue.Name))
                .setPositiveButton(getString(android.R.string.yes), new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface dialog, int id) {
                        StartRecording(routeToContinue);
                    }
                })
                .setNegativeButton(getString(android.R.string.no), new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface dialog, int id) {
                        StartRecording(null);
                    }
                })
                .setOnKeyListener(new Dialog.OnKeyListener() {
                    public boolean onKey(DialogInterface arg0, int keyCode,
                                         KeyEvent event) {
                        if (keyCode == KeyEvent.KEYCODE_BACK) {
                            StartRecording(null);
                            UITools.DismissDialog(arg0);
                        }
                        return true;
                    }
                })
                .show();
    }

    private void EnableTimer() {
        Log.i("TrackerActivity EnableTimer");

        if (mTimerTask == null)
        {
            //Create timer
            mTimerHandler = new Handler();

            // Prepares view updates
            mTimerTask = new Runnable() {
                public void run() {
                    try {

                        final Route route = RouteRecorder.GetInstance().GetWalkedRoute();

                        if (route != null)
                        {
                            TextView chronoView = (TextView) findViewById(R.id.textChrono);

                            if (route.TotalRestTime > 0)
                                chronoView.setText(Metrics.GetTimeStampText(route.GetWalkedTime(true), true) + " (" + Metrics.GetTimeStampText(route.GetTotalRestTime(true), false) + ")");
                            else
                                chronoView.setText(Metrics.GetTimeStampText(route.GetWalkedTime(true), true));

                            if (_isBottomSheetOpenMap.get(R.id.trackerBottomSheetStatsWrapper))
                            {
                                TextView bsChronoView = (TextView) findViewById(R.id.textBsChrono);
                                bsChronoView.setText(chronoView.getText());
                            }

                            Redraw();
                        }

                        mTimerHandler.postAtTime(this, SystemClock.uptimeMillis() + 1000);

                    } catch (Exception ex) {
                        Log.e("Error on mTimerTask,  ", ex);
                    }
                }
            };

            mTimerTask.run();
        }
    }

    private void DisableTimer() {
        Log.i("TrackerActivity DisableTimer");
        if (mTimerTask != null) {
            mTimerHandler.removeCallbacks(mTimerTask);
            mTimerTask = null;
        }
    }

    private void LocationRecived() {
        Redraw();

        if (mIsBound) {
            if (!GpsService.IsConnected)
                mBoundService.setRecordingNotification();
        }
    }

    private void Redraw() {
        try
        {
            final Route walkedRoute = RouteRecorder.GetInstance().GetWalkedRoute();
            final Location currentLocation = RouteRecorder.GetInstance().LastLocation;

            if ((walkedRoute != null) && (currentLocation != null) && (IsFocused))
            {
	    		//Log.d("Redraw() called");

                // UPDATE ALT PLOT
                altPlotView.setRoute(walkedRoute);
                altPlotView.updateView();


                // UPDATE MAP
                // Set route map view ofline maps handler
                if (Metrics.IsOfflineMapsEnabled) {
                    if (mOffMapsHandler == null) {
                        mOffMapsHandler = new OfflineMapsHandler(TrackerActivity.this);
                        routeMapView.setOffMapsHandler(mOffMapsHandler);
                    }
                }
                routeMapView.setOfflineMapsOnTheFly(Metrics.IsOfflineMapsOnFlyEnabled);

                // Is any poi or Sector bottom sheet open
                final boolean mustCenterOnLocation = !_isBottomSheetOpenMap.get(R.id.trackerBottomSheetPoiWrapper)
                                                    && !_isBottomSheetOpenMap.get(R.id.trackerBottomSheetSectorWrapper);

                // Set current route
                routeMapView.setRoute(walkedRoute, mustCenterOnLocation);
                routeMapView.setDrawCoverage(walkedRoute.HasCoverage);

                // Set location
                routeMapView.setCurrentLocation(currentLocation, mustCenterOnLocation);

                // Set area pois
                routeMapView.setAreaPois(PointOfInterestMgr.GetInstance().GetAllAreaPois());

                // Set near routes
                //routeMapView.setNearRoutes(RouteManager.GetInstance().GetNearRoutes(currentLocation, (Metrics.AreaDistanceOfView * 0.3f)));

                // Set area route sectors
                SectorManager.GetInstance().GetAreaSectors(routeMapView.getNELat(), routeMapView.getNELng(), routeMapView.getSWLat(), routeMapView.getSWLng(), new SectorManager.IGetAreaRoutesCallback() {
                    @Override
                    public void onAreaRoutesReceived(List<Route> areaRoutes) {
                        if (areaRoutes != null) {
                            routeMapView.setAreaSectors(areaRoutes);
                            routeMapView.setFollowingSectorIds(RouteRecorder.GetInstance().getFollowingSectorIds());
                        }
                    }

                    @Override
                    public void onError(String msg) {
                        Log.e("Error on Redraw.GetAreaSectors,  " + msg);
                    }
                });

                // Invoke redraw
                routeMapView.updateView();


                // UPDATE TEXT VIEWS
                UpdateTextViews();

                //Log.i("Redraw() call end");
            }
        } catch (Exception ex) {
            Log.e("Error on Redraw,  ", ex);
        }
    }

    private void UpdateTextViews() {
        try {

            //Log.d("UpdateTextViews()...");

            final Route route = RouteRecorder.GetInstance().GetWalkedRoute();
            final Location currentLocation = RouteRecorder.GetInstance().LastLocation;

            if ((route.TotalDistance > Metrics.RollbackMinDistance) && (!fabRollback.isEnabled()) && (ExpansionsManager.getInstance(null).isEmergencyReturnActive())) {
                fabRollback.setEnabled(true);
                fabRollback.setAlpha(1.0f);
                fabRollback.setOnClickListener(v -> {
                    closeFABMenu();
                    ShowRollbackDialog();
                });
            }

            UpdateRouteDescription();

            ((TextView) findViewById(R.id.textDistance)).setText(getBaseContext().getString(R.string.tracker_distance, String.format(Locale.getDefault(), "%.3f", route.TotalDistance)));

            //if (BarometerEngine.IsReady())
            //	((TextView) findViewById(R.id.textAltitude)).setText(getBaseContext().getString(R.string.tracker_altitude, route.altitude + "\r\n ( " + BarometerEngine.GetAltitude() + ", e: " + BarometerEngine.altitudeError + ", e: " + route.altitudeError + " )"));
            //else
            ((TextView) findViewById(R.id.textAltitude)).setText(getBaseContext().getString(R.string.tracker_altitude, route.Altitude));

            ((TextView) findViewById(R.id.textVelocity)).setText(getBaseContext().getString(R.string.tracker_velocity, String.format(Locale.getDefault(), "%.1f", route.Velocity)));
            ((TextView) findViewById(R.id.textDesnivelPos)).setText(getBaseContext().getString(R.string.tracker_desnivel_pos, route.DesnivelPos));
            ((TextView) findViewById(R.id.textAvgVelocity)).setText(getBaseContext().getString(R.string.tracker_avgvelocity, String.format(Locale.getDefault(), "%.1f", route.AvgVelocity)));
            ((TextView) findViewById(R.id.textDesnivelNeg)).setText(getBaseContext().getString(R.string.tracker_desnivel_neg, route.DesnivelNeg));
            ((TextView) findViewById(R.id.textMaxVelocity)).setText(getBaseContext().getString(R.string.tracker_maxvelocity, String.format(Locale.getDefault(), "%.1f", route.MaxVelocity)));
            ((TextView) findViewById(R.id.textMaxAltitude)).setText(getBaseContext().getString(R.string.tracker_maxaltitude, route.MaxAltitude));
            ((TextView) findViewById(R.id.textAltitudeGain)).setText(getBaseContext().getString(R.string.tracker_altitudegain, String.format(Locale.getDefault(), "%.1f", route.AltitudeGain)));
            ((TextView) findViewById(R.id.textAvgAltitudeGain)).setText(getBaseContext().getString(R.string.tracker_altitudegainavg, String.format(Locale.getDefault(), "%.1f", route.AvgAltitudeGain)));
            ((TextView) findViewById(R.id.textMaxAltitudeGain)).setText(getBaseContext().getString(R.string.tracker_altitudegainmax, String.format(Locale.getDefault(), "%.1f", route.MaxAltitudeGain)));

            if (currentLocation != null) {

                String numSatsStr = "";
                if (GpsService.IsConnectedSatellitesAvailable){
                    numSatsStr = ", Sat:" + GpsService.ConnectedSatellites;
                }

                ((TextView) findViewById(R.id.textAccuracy)).setText(getBaseContext().getString(R.string.tracker_accuracy, (int) currentLocation.getAccuracy()) + numSatsStr);// + ", D:" + route.DiscartedLocations + ", E:" + route.LocationErrors);
                if (LocationEngine.CoordinateType) {
                    ((TextView) findViewById(R.id.textLatitude)).setText(getBaseContext().getString(R.string.tracker_latitude, Location.convert(currentLocation.getLatitude(), Location.FORMAT_SECONDS)));
                    ((TextView) findViewById(R.id.textLongitude)).setText(getBaseContext().getString(R.string.tracker_longitude, Location.convert(currentLocation.getLongitude(), Location.FORMAT_SECONDS)));
                } else {
                    ((TextView) findViewById(R.id.textLatitude)).setText(getBaseContext().getString(R.string.tracker_latitude, currentLocation.getLatitude()));
                    ((TextView) findViewById(R.id.textLongitude)).setText(getBaseContext().getString(R.string.tracker_longitude, currentLocation.getLongitude()));
                }
            }

            //Log.d("UpdateTextViews()... end");

        } catch (Exception ex) {
            Log.e("Error on UpdateTextViews(),  ", ex);
        }
    }

    private void UpdateRouteDescription() {
        try {

            //Log.d("UpdateRouteDescription()...");

            final Route route = RouteRecorder.GetInstance().GetWalkedRoute();

            boolean mustSaveRoute = false;

            String ascentsTxt = new SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(route.StartMilis) + " " + getBaseContext().getString(R.string.tracker_startdate) + "\n";

            if (route.Description.equals("") && (!route.StartsWithPoi()) && (!isOnRouteEdit))
                mustSaveRoute = RouteRecorder.GetInstance().AppendToRouteDesc("00:00:00 " + getBaseContext().getString(R.string.tracker_startdate), false, 0) > 0;

            List<String> poisIds = new ArrayList<>();

            //Draws route.Waypoints
            WayPoint prevWayPoint = null;
            String restText;


            for (WayPoint wayPoint : route.Waypoints)
            {
                if (prevWayPoint != null)
                {
                    if ((prevWayPoint.LastRestMilis > 0) && (prevWayPoint.PointInfo == null))
                    {
                        if (((route.LastDescriptionIdx <= prevWayPoint.Index) || (prevWayPoint.Index == 0)) && (!isOnRouteEdit))
                        {
                            mustSaveRoute = RouteRecorder.GetInstance().AppendToRouteDesc(Metrics.GetTimeStampText(prevWayPoint.Milis - route.StartMilis, true) + " - " + getBaseContext().getString(R.string.tracker_rest) + " " + Metrics.GetTimeStampText(prevWayPoint.LastRestMilis, false), false, prevWayPoint.Index) > 0;
                        }

                        ascentsTxt += new SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(prevWayPoint.Milis) + " - " + getBaseContext().getString(R.string.tracker_rest) + " " + Metrics.GetTimeStampText(prevWayPoint.LastRestMilis, false) + "\n";
                    }
                    else if (prevWayPoint.PointInfo != null)
                    {
                        if ((route.LastDescriptionIdx <= prevWayPoint.Index) && (!isOnRouteEdit))
                        {
                            mustSaveRoute = RouteRecorder.GetInstance().SetPoiOnRouteDescription(prevWayPoint) > 0;
                        }
                    }
                }

                prevWayPoint = wayPoint;
            }

            if (mustSaveRoute)
            {
                RouteRecorder.GetInstance().CommitRouteChanges();
            }

            ((TextView) findViewById(R.id.text_ascents)).setText(ascentsTxt);

            //Log.d("UpdateRouteDescription()... end");

        } catch (OutOfMemoryError ex) {
            Log.e("Error on UpdateRouteDescription(): Error... OutOfMemoryError: ", ex);
        } catch (Exception ex) {
            Log.e("Error on UpdateRouteDescription(),  ", ex);
        }
    }

    private void StartTracker() {
        Log.i("StartTracker WorkInProgress: " + GpsService.IsRunning);
        if (!GpsService.IsRunning) {
            GpsService.routeToFollow = RouteManager.GetInstance().GetSelectedRoute();//ROUTE FOLLOWER HACK

            OfflineMapsMgr.GetInstance();

            if (InternetConnectionHelper.isAirplaneModeOn(this))
                ShowPlaneModeDialog();

            RouteRecorder.GetInstance().ResetElapsedSeconds();
            startService(new Intent(this, GpsService.class));
            doBindService();
        }
        //else
        //Toast.makeText(TrackerActivity.this, "StartTracker was started", Toast.LENGTH_LONG).show();
    }

    private void ConnectWsApi() {
        Log.i("TrackerActivity ConnectWsApi");
        wsApiHandler = new WsApiHandler(this);
        RouteRecorder.GetInstance().ConnectHandler(wsApiHandler);
        RouteRecorder.GetInstance().SetLocatingEnabled();
        //Log.i("TrackerActivity ConnectWsApi END");
    }

    private void StopTracker() {
        try {
            Log.i("TrackerActivity StopTracker");
            //Toast.makeText(TrackerActivity.this, "StopTracker", Toast.LENGTH_LONG).show();

            DisableTimer();

            RouteRecorder.GetInstance().SetRecordingDisabled();

            if (mIsBound) {
                mBoundService.stop();
                doUnbindService();
            } else
                GpsService.forceStop();

        } catch (Exception ex) {
            Log.e("StopTracker Error: ", ex);
        }
    }

    private void doBindService() {
        // Establish a connection with the service.  We use an explicit
        // class name because we want a specific service implementation that
        // we know will be running in our own process (and thus won't be
        // supporting component replacement by other applications).
        //Log.i("TrackerActivity doBindService Start");
        GpsService.setEngines(RouteManager.GetInstance(), RouteRecorder.GetInstance());
        //Log.i("TrackerActivity doBindService ....");
        bindService(new Intent(TrackerActivity.this,
                GpsService.class), mConnection, Context.BIND_AUTO_CREATE);
        //Log.i("TrackerActivity doBindService End");
    }

    private void doUnbindService() {
        //Log.i("TrackerActivity doUnbindService");

        if (mIsBound) {
            // Detach our existing connection.
            unbindService(mConnection);
            mIsBound = false;
        }
    }

    static class WsApiHandler extends Handler {
        private final WeakReference<TrackerActivity> mThis;

        WsApiHandler(TrackerActivity _this) {
            mThis = new WeakReference<>(_this);
        }

        @Override
        public void handleMessage(Message msg) {
            try {
                TrackerActivity _this = mThis.get();
                if (_this != null) {
                    if (msg.what == 0) {
                        //Gps Location recived
                        //_this.ReloadPoints(true);
                        _this.LocationRecived();
                    } else if (msg.what == 1) {
                        //Gps service is ready
                        _this.PrepareButtons();
                    } else if (msg.what == 2) {
                        //Gps service is ready
                        _this.RefreshTimerAndAccuracy();
                    } else if (msg.what == 3) {
                        //Gps service secs elapsed
                        _this.RefreshTimerAndAccuracy(); //Changed 3.1
                    } else if (msg.what == -2) {
                        //Gps Location services disabled
                        _this.ShowProviderDisabledDialog();
                    } else if (msg.what == -3) {
                        //Location services disabled
                        _this.ShowProviderDisabledDialog();
                    } else if (msg.what == -4) {
                        //Gps Location services disabled, can't continue
                        _this.ShowLocationSettings();
                    } else if (msg.what == -5) {
                        //Gps Location error
                        _this.ShowLocationErrorDialog();
                    } else if (msg.what == 50) {
                        //Routes Loaded
                        _this.HideRoutesLoadingProgress();
                    }
                }
            } catch (Exception ex) {
                Log.e("WsApiHandler.handleMessage Error: ", ex);
            }
        }
    }

    static class PhotoHandler extends Handler {
        private final WeakReference<TrackerActivity> mThis;

        PhotoHandler(TrackerActivity _this) {
            mThis = new WeakReference<>(_this);
        }

        @Override
        public void handleMessage(Message msg) {
            try {
                TrackerActivity _this = mThis.get();
                if (_this != null) {
                    if (msg.what == 0) {
                        //Gps Location recived
                        //_this.ReloadPoints(true);
                        _this.photoError();
                    } else if (msg.what == 1) {
                        //Gps service is ready
                        _this.photoTaken();
                    }
                }
            } catch (Exception ex) {
                Log.e("PhotoHandler.handleMessage Error: ", ex);
            }
        }
    }

    static class OfflineMapsHandler extends Handler {
        private final WeakReference<TrackerActivity> mThis;

        OfflineMapsHandler(TrackerActivity _this) {
            mThis = new WeakReference<>(_this);
        }

        @Override
        public void handleMessage(Message msg) {
            TrackerActivity _this = mThis.get();
            if (_this != null) {
                if (msg.what > 0) {
                    _this.Redraw();
                }
            }
        }
    }

    private void LoadSettings() {
        // Load preferences
        try {
            SharedPreferences sharedPrefs = PreferenceManager.getDefaultSharedPreferences(getApplicationContext());

            LocationEngine.CoordinateType = sharedPrefs
                    .getBoolean("checkboxCoordinateType",
                            LocationEngine.CoordinateType);

            boolean checkAltitudeOnline = sharedPrefs
                    .getBoolean("checkCoverage",
                            GpsService.CheckAltitudeOnline);

            int acurracyLevel = Integer.parseInt(sharedPrefs.getString("locationAccuracy", ((Integer) GpsService.AccuracyLevel).toString()));

            GpsService.setSettings(acurracyLevel, checkAltitudeOnline);

            Log.i("Tracker Setting loaded ... acurracyLevel: " + acurracyLevel + ", checkAltitudeOnline: " + checkAltitudeOnline);

        } catch (Exception ex) {
            Log.e("LoadSettings Error: ", ex);
        }
    }

    private void LoadOfflineMapsSettings() {
        // Load offline maps preferences
        try {
            SharedPreferences sharedPrefs = PreferenceManager.getDefaultSharedPreferences(getApplicationContext());

            Metrics.IsOfflineMapsEnabled = sharedPrefs.getBoolean("offlineMapsEnabled", Metrics.IsOfflineMapsEnabled);
            Metrics.IsOfflineMapsOnFlyEnabled = sharedPrefs.getBoolean("offlineMapsOnFlyEnabled", Metrics.IsOfflineMapsOnFlyEnabled);

        } catch (Exception ex) {
            Log.e("LoadOfflineMapsSettings Error: ", ex);
        }
    }

    private void ShowProviderDisabledDialog() {
        try {
            new AlertDialog.Builder(this)
                    .setIcon(R.drawable.icon)
                    .setTitle(getString(R.string.app_name))
                    .setMessage(getString(R.string.app_main_location_disabled))
                    .setPositiveButton(getString(R.string.app_main_location_btnsettings), new DialogInterface.OnClickListener() {

                        public void onClick(DialogInterface dialog, int id) {
                            ShowLocationSettings();
                        }

                    })
                    .setNegativeButton(getString(R.string.back), new DialogInterface.OnClickListener() {

                        public void onClick(DialogInterface dialog, int id) {
                            IsFinishing = true;
                            StopTracker();
                            finish();
                        }

                    })
                    .setOnKeyListener(new Dialog.OnKeyListener() { //Changed 3.1
                        public boolean onKey(DialogInterface arg0, int keyCode,
                                             KeyEvent event) {
                            if (keyCode == KeyEvent.KEYCODE_BACK) {
                                IsFinishing = true;
                                StopTracker();
                                finish();
                            }
                            return true;
                        }
                    })
                    .show();
        } catch (Exception ex) {
            Log.e("ShowProviderDisabledDialog Error: ", ex);
        }
    }

    private void ShowPlaneModeDialog() {
        try {
            new AlertDialog.Builder(this)
                    .setIcon(R.drawable.icon)
                    .setTitle(getString(R.string.app_name))
                    .setMessage(getString(R.string.app_main_plane_mode))
                    .setPositiveButton(getString(R.string.disclaimer_activity_btncontinue), new DialogInterface.OnClickListener() {
                        public void onClick(DialogInterface dialog, int id) {
                            dialog.dismiss();
                        }
                    })
                    .setNegativeButton(getString(R.string.back), new DialogInterface.OnClickListener() {
                        public void onClick(DialogInterface dialog, int id) {
                            IsFinishing = true;
                            StopTracker();
                            finish();
                        }
                    })
                    .setOnKeyListener(new Dialog.OnKeyListener() { //Changed 3.1
                        public boolean onKey(DialogInterface arg0, int keyCode,
                                             KeyEvent event) {
                            if (keyCode == KeyEvent.KEYCODE_BACK) {
                                IsFinishing = true;
                                StopTracker();
                                finish();
                            }
                            return true;
                        }
                    })
                    .show();
        } catch (Exception ex) {
            Log.e("ShowPlaneModeDialog Error: ", ex);
        }
    }

    private void ShowLocationErrorDialog() {
        try {
            if (!RouteRecorder.GetInstance().IsRecording()) {
                new AlertDialog.Builder(this)
                        .setIcon(R.drawable.icon)
                        .setTitle(getString(R.string.app_name))
                        .setMessage(getString(R.string.app_main_location_error))
                        .setPositiveButton(getString(R.string.app_main_location_btntryget), new DialogInterface.OnClickListener() {

                            public void onClick(DialogInterface dialog, int id) {
                                RouteRecorder.GetInstance().ResetElapsedSeconds();
                                UITools.DismissDialog(dialog);
                            }

                        })
                        .setNegativeButton(getString(R.string.back), new DialogInterface.OnClickListener() {

                            public void onClick(DialogInterface dialog, int id) {
                                IsFinishing = true;
                                StopTracker();
                                UITools.DismissDialog(dialog);
                                finish();
                            }

                        })
                        .setOnKeyListener(new Dialog.OnKeyListener() { //Changed 3.1
                            public boolean onKey(DialogInterface arg0, int keyCode,
                                                 KeyEvent event) {
                                if (keyCode == KeyEvent.KEYCODE_BACK) {
                                    IsFinishing = true;
                                    UITools.DismissDialog(arg0);
                                    StopTracker();
                                    finish();
                                }
                                return true;
                            }
                        })
                        .show();
            }
        } catch (Exception ex) {
            Log.e("ShowLocationErrorDialog Error: ", ex);
        }
    }

    private void ShowLocationSettings() {
        try {
            if (!WaitingForSettingsActivity) {
                WaitingForSettingsActivity = true;
                /* bring up the GPS settings */
                Intent intent = new Intent(
                        android.provider.Settings.ACTION_LOCATION_SOURCE_SETTINGS);
                startActivityForResult(intent, LOCSETTINGS_ACTIVITY);
            }
        } catch (Exception ex) {
            Log.e("buttonTryGetLocation Error: ", ex);
        }
    }

    private void ShowStopConfirmDialog() {
        try {
            new AlertDialog.Builder(this)
                    .setIcon(R.drawable.icon)
                    .setTitle(getString(R.string.tracker_recording))
                    .setMessage(getString(R.string.tracker_confirmstop))
                    .setPositiveButton(getString(android.R.string.yes), new DialogInterface.OnClickListener() {
                        public void onClick(DialogInterface dialog, int id) {
                            StopRecording();
                            UITools.DismissDialog(dialog);
                        }
                    })
                    .setNegativeButton(getString(android.R.string.no), new DialogInterface.OnClickListener() {
                        public void onClick(DialogInterface dialog, int id) {
                            Toast.makeText(TrackerActivity.this, getString(R.string.tracker_recording), Toast.LENGTH_LONG).show();
                            UITools.DismissDialog(dialog);
                        }
                    })
                    .setOnKeyListener(new Dialog.OnKeyListener() {
                        public boolean onKey(DialogInterface arg0, int keyCode,
                                             KeyEvent event) {
                            if (keyCode == KeyEvent.KEYCODE_BACK) {
                                Toast.makeText(TrackerActivity.this, getString(R.string.tracker_recording), Toast.LENGTH_LONG).show();
                                UITools.DismissDialog(arg0);
                            }
                            return true;
                        }
                    })
                    .show();
        } catch (Exception ex) {
            Log.e("ShowStopConfirmDialog Error: ", ex);
        }
    }

    private void StopRecording() {
        if (RouteRecorder.GetInstance().StopRecording()) {
//				StopServiceAlarm();
            StopTracker();
            Toast.makeText(TrackerActivity.this, getBaseContext().getString(R.string.tracker_stopped), Toast.LENGTH_LONG).show();
            ShowUploadRouteDialog();
        } else {
            StopTracker();
            Toast.makeText(TrackerActivity.this, getBaseContext().getString(R.string.tracker_routenotsaved), Toast.LENGTH_LONG).show();
            finish();
        }
    }

    private void ShowUploadRouteDialog() {
        final TrackerActivity currentActivity = this;
        new AlertDialog.Builder(this)
                .setIcon(R.drawable.icon)
                .setTitle(getString(R.string.confirm_ascent_title))
                .setMessage(getString(R.string.upload_route_msg))
                .setPositiveButton(getString(android.R.string.yes), new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface dialog, int id) {
                        IsFinishing = true;
                        StopTracker();
                        ShowUploadRoute();
                        finish();
                    }
                })
                .setNegativeButton(getString(android.R.string.no), new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface dialog, int id) {
                        Toast.makeText(currentActivity, getString(R.string.upload_route_later), Toast.LENGTH_LONG).show();
                        IsFinishing = true;
                        StopTracker();
                        ShowRoutes();
                        finish();
                    }
                })
                .setOnKeyListener(new Dialog.OnKeyListener() {
                    public boolean onKey(DialogInterface arg0, int keyCode,
                                         KeyEvent event) {
                        if (keyCode == KeyEvent.KEYCODE_BACK) {
                            Toast.makeText(currentActivity, getString(R.string.upload_route_later), Toast.LENGTH_LONG).show();
                            IsFinishing = true;
                            StopTracker();
                            ShowRoutes();
                            finish();
                        }
                        return true;
                    }
                })
                .show();
    }

    private void ShowUploadRoute() {
        try {
            //Toast.makeText(this, getString(R.string.app_main_msg_showing_upload_route), Toast.LENGTH_LONG).show();
            isOnRouteEdit = true;
            PublishRouteActivity.WalkedRoute = RouteRecorder.GetInstance().GetWalkedRoute();
            PublishRouteActivity.IsOnEdit = false;

            Intent uploadRouteActivity = new Intent(getBaseContext(), PublishRouteActivity.class);
            startActivityForResult(uploadRouteActivity, WAITING_ACTIVITY);
        } catch (Exception ex) {
            Log.e("Error on ShowUploadRoute,  ", ex);
        }
    }

    private void ShowRoutes() {
        try {
            Intent routesActivity = new Intent(getBaseContext(), RoutesActivity.class);
            startActivityForResult(routesActivity, WAITING_ACTIVITY);
        } catch (Exception ex) {
            Log.e("Error on ShowRoutes,  ", ex);
        }
    }

    private void ShowSuggestPoiDialog() {
        if (RouteRecorder.GetInstance().LastLocation != null) {
            SuggestPoiActivity.AutoPublish = false;
            SuggestPoiActivity.location = RouteRecorder.GetInstance().LastLocation;
            SuggestPoiActivity.PoiType = -1;
            Intent suggestPoiActivity = new Intent(getBaseContext(), SuggestPoiActivity.class);
            startActivityForResult(suggestPoiActivity, SUGGEST_ACTIVITY);
        }
    }

    private void launchTakePictureIntent() {
        try {
            final File SCREENSHOTS_LOCATIONS = (new File(Environment.getExternalStorageDirectory(), getString(ResourcesTool.Instance.photo_folder)));

            if (!SCREENSHOTS_LOCATIONS.exists()) {
                SCREENSHOTS_LOCATIONS.mkdirs();
            }

            // Create an image file name
            String imageFileName = RouteRecorder.GetInstance().GetWalkedRoute().Id + "_" + RouteRecorder.GetInstance().GetWalkedRoute().Waypoints.get(RouteRecorder.GetInstance().GetWalkedRoute().Waypoints.size() - 1).Index + "_";
            File image = File.createTempFile(
                    imageFileName,
                    ".jpg",
                    SCREENSHOTS_LOCATIONS
            );

            lastImageUri = Uri.fromFile(image);
            Intent takePictureIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
            takePictureIntent.putExtra(MediaStore.EXTRA_OUTPUT, lastImageUri);
            startActivityForResult(takePictureIntent, PHOTO_ACTIVITY);
        } catch (Exception ex) {
            Log.e("Error on launchTakePictureIntent(),  ", ex);
        }
    }

    private void photoError() {
        try {
            Toast.makeText(this, "Photo ERROR!!", Toast.LENGTH_LONG).show();
        } catch (Exception ex) {
            Log.e("Error on launchTakePictureIntent(),  ", ex);
        }
    }

    private void photoTaken() {
        try {

            if (ImageSaver.LastPhotoUri != null) {
                Toast.makeText(this, getString(R.string.tracker_phototaken), Toast.LENGTH_LONG).show();
                RouteRecorder.GetInstance().GetWalkedRoute().AddPhoto(ImageSaver.LastPhotoUri.toString());
                sendBroadcast(new Intent(Intent.ACTION_MEDIA_SCANNER_SCAN_FILE, ImageSaver.LastPhotoUri));
                lastImageUri = null;
                ImageSaver.Clear();
            }
        } catch (Exception ex) {
            Log.e("Error on photoTaken(),  ", ex);
        }
    }

    private void ShowRollback() {
        try {
            RouteRecorder.GetInstance().ResetRollbackWayPoint();
            Intent routeNavigatorActivity = new Intent(getBaseContext(), RouteNavigatorActivity.class);
            startActivityForResult(routeNavigatorActivity, DISMISSED_ACTIVITY);
        } catch (Exception ex) {
            Log.e("Error on ShowRollback,  ", ex);
        }
    }

    private void ShowRollbackDialog() {
        final Dialog dialog = new Dialog(this);
        dialog.setTitle(getString(R.string.routenavigatoractivity_title));

        LinearLayout ll = new LinearLayout(this);
        ll.setOrientation(LinearLayout.VERTICAL);

        TextView tv = new TextView(this);
        tv.setText(getString(R.string.routenavigatoractivity_desc));
        tv.setWidth(240);
        tv.setTextColor(Color.LTGRAY);
        tv.setPadding(4, 0, 4, 10);
        ll.addView(tv);

        Button b1 = new Button(this);
        b1.setText(getString(android.R.string.yes));
        b1.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                UITools.DismissDialog(dialog);
                Toast.makeText(TrackerActivity.this, getString(R.string.routenavigatoractivity_keeprecording), Toast.LENGTH_LONG).show();
                ShowRollback();
            }
        });
        ll.addView(b1);

        Button b2 = new Button(this);
        b2.setText(getString(android.R.string.cancel));
        b2.setOnClickListener(v -> UITools.DismissDialog(dialog));
        ll.addView(b2);

        Button b3 = new Button(this);
        b3.setText(getString(R.string.routenavigatoractivity_sharelocation));
        b3.setOnClickListener(v -> {
            UITools.DismissDialog(dialog);
            ShowShareLocationMsg();
        });
        ll.addView(b3);

        dialog.setOnKeyListener((arg0, keyCode, event) -> {
            if (keyCode == KeyEvent.KEYCODE_BACK) {
                UITools.DismissDialog(arg0);
            }
            return true;
        });

        // Showing Alert Message
        dialog.setContentView(ll);
        dialog.show();
    }

    private String m_Text = "";

    private void ShowShareLocationMsg() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle(getString(R.string.sharelocation_title));

        // Set up the input
        final EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_TEXT);
        input.setSingleLine(false);
        input.setImeOptions(EditorInfo.IME_FLAG_NO_ENTER_ACTION);
        input.setText(getString(R.string.sharelocation_msg));
        builder.setView(input);

        // Set up the buttons
        builder.setPositiveButton(getString(R.string.routenavigatoractivity_sharelocation), new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                m_Text = input.getText().toString();
                ShowShareLocation();
                UITools.DismissDialog(dialog);
            }
        });
        builder.setNegativeButton(android.R.string.cancel, new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                UITools.DismissDialog(dialog);
            }
        });

        builder.show();
    }

    private void ShowShareLocation() {

        //Launch share dialog
        Intent share = new Intent(android.content.Intent.ACTION_SEND);
        share.setType("text/plain");
        share.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);

        // Add data to the intent, the receiving app will decide
        // what to do with it.
        share.putExtra(Intent.EXTRA_SUBJECT, m_Text);

        String locationText = "latitude: " + RouteRecorder.GetInstance().LastLocation.getLatitude() + " / " + Location.convert(RouteRecorder.GetInstance().LastLocation.getLatitude(), Location.FORMAT_SECONDS)
                + "\nLongitude: " + RouteRecorder.GetInstance().LastLocation.getLongitude() + " / " + Location.convert(RouteRecorder.GetInstance().LastLocation.getLongitude(), Location.FORMAT_SECONDS)
                + "\nAltitude: " + ((RouteRecorder.GetInstance().LastLocation.hasAltitude()) ? (int) RouteRecorder.GetInstance().LastLocation.getAltitude() + " meters" : "Not available") + "\nAccuraccy:" + ((RouteRecorder.GetInstance().LastLocation.hasAccuracy()) ? (int) RouteRecorder.GetInstance().LastLocation.getAccuracy() + " meters" : "Not available") + "\nDate: " + new SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault()).format(Calendar.getInstance().getTime()) + "\nWorldSummits Exported Location:\n" + LocationTools.LocationToJson(RouteRecorder.GetInstance().LastLocation);
        share.putExtra(Intent.EXTRA_TEXT, locationText);

        startActivity(Intent.createChooser(share, getString(R.string.routes_activity_share)));
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        try {
            if ((requestCode == PHOTO_ACTIVITY) && (lastImageUri != null)) {
                if (resultCode == Activity.RESULT_OK) {
                    if (photoHandler == null)
                        photoHandler = new PhotoHandler(this);
                    ImageSaver.Save(lastImageUri, photoHandler);
                } else {
                    File file = new File(lastImageUri.getPath());
                    if (file.exists())
                        file.delete();
                }
            } else if (requestCode == SUGGEST_ACTIVITY) {
                if (SuggestPoiActivity.SuggestedPoi != null) {
                    RouteRecorder.GetInstance().AddPoiToWalkedRoute(SuggestPoiActivity.SuggestedPoi);
                    if ((SuggestPoiActivity.Images != null) && (SuggestPoiActivity.Images.size() > 0)) {
                        RouteRecorder.GetInstance().GetWalkedRoute().Images.addAll(SuggestPoiActivity.Images);
                    }
                }
            } else if (requestCode == EDITDESC_ACTIVITY) {
                isOnRouteEdit = false;
                if (PublishRouteActivity.Saved) {
                    RouteRecorder.GetInstance().EditRouteDesc(PublishRouteActivity.WalkedRoute.Name,
                            PublishRouteActivity.WalkedRoute.Description,
                            PublishRouteActivity.WalkedRoute.Dificulty,
                            -1, true);
                }
            } else if (requestCode == SETTINGS_ACTIVITY) {
                LoadSettings();
                RouteRecorder.GetInstance().ResetElapsedSeconds();
            } else if (requestCode == OFFLINEMAPS_SETTINGS_ACTIVITY) {
                LoadOfflineMapsSettings();
            }
        } catch (OutOfMemoryError ex) {
            Log.e("Error on onActivityResult: Error... OutOfMemoryError", ex);
        } catch (Exception ex) {
            Log.e("Error on onActivityResult(),  ", ex);
        }
    }

    private void InitResourcesTool() {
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

    private void showPoiPanel(PointOfInterest poi)
    {
        closeBottomSheets();

        LinearLayout poiPanel = findViewById(R.id.trackerBottomSheetPoi);
        poiPanel.setVisibility(View.VISIBLE);
        poiPanel.invalidate();

        ((ImageView) findViewById(R.id.poiImage)).setImageResource(PoiBitmapsHelper.GetResouceFromType(poi.Type, 0, poi.Ascended, true));
        ((TextView) findViewById(R.id.poiname)).setText(poi.GetName());

        Button poiMoreButton = findViewById(R.id.poiMore);
        poiMoreButton.setOnClickListener(v -> {
            routeMapView.clearSelectedPois();
            closeBottomSheet(R.id.trackerBottomSheetPoiWrapper);
            ShowPointInfo(poi);
        });

        showBottomSheet(R.id.trackerBottomSheetPoiWrapper);
    }

    private void ShowPointInfo(PointOfInterest poi) {
        try {
            Toast.makeText(this, getString(R.string.app_main_msg_showing_poi_info), Toast.LENGTH_LONG).show();

            PointInfoActivity.PoiToShow = poi;
            Intent pointInfoIntent = new Intent(getBaseContext(), PointInfoActivity.class);
            startActivityForResult(pointInfoIntent, WAITING_ACTIVITY);
        } catch (Exception ex) {
            //Log.e(TAG, "Error on ShowPointInfo,  " + ex.getMessage());
        }
    }

    private void showSectorPanel(Route sector)
    {
        closeBottomSheets();

        LinearLayout sectorPanel = findViewById(R.id.trackerBottomSheetSector);
        sectorPanel.setVisibility(View.VISIBLE);
        sectorPanel.invalidate();

        ((TextView) findViewById(R.id.sectorName)).setText(sector.Name);

        /*RatingBar sectorRatingBar = findViewById(R.id.sectorRatingBar);
        sectorRatingBar.setNumStars(5);
        sectorRatingBar.setRating(sector.AvgWpPrecision);
        sectorRatingBar.setMax(10);*/

        if (sector.PoiIdexes.size() == 2)
        {
            // Find pois start and end
            int minPoiIdx = 9999999;
            int maxPoiIdx = -1;
            for (int wpIdx :sector.PoiIdexes.values())
            {
                if (minPoiIdx > wpIdx)
                {
                    minPoiIdx = wpIdx;
                }

                if (maxPoiIdx < wpIdx)
                {
                    maxPoiIdx = wpIdx;
                }
            }

            // Set poi start image
            if (minPoiIdx >= 0) {
                PointOfInterest poiStart = sector.Waypoints.get(minPoiIdx).PointInfo;
                if (poiStart != null)
                {
                    ((ImageView) findViewById(R.id.poiImageStart)).setImageResource(PoiBitmapsHelper.GetResouceFromType(poiStart.Type, 0, poiStart.Ascended, true));
                    findViewById(R.id.poiImageStart).setVisibility(View.VISIBLE);
                }
                else
                {
                    findViewById(R.id.poiImageStart).setVisibility(View.INVISIBLE);
                }
            }
            else
            {
                findViewById(R.id.poiImageStart).setVisibility(View.INVISIBLE);
            }

            // Set poi end image
            if (maxPoiIdx > 0) {
                PointOfInterest poiEnd = sector.Waypoints.get(maxPoiIdx).PointInfo;
                if (poiEnd != null)
                {
                    ((ImageView) findViewById(R.id.poiImageEnd)).setImageResource(PoiBitmapsHelper.GetResouceFromType(poiEnd.Type, 0, poiEnd.Ascended, true));
                    findViewById(R.id.poiImageEnd).setVisibility(View.VISIBLE);
                }
                else
                {
                    findViewById(R.id.poiImageEnd).setVisibility(View.INVISIBLE);
                }
            }
            else
            {
                findViewById(R.id.poiImageEnd).setVisibility(View.INVISIBLE);
            }
        }

        ((TextView) findViewById(R.id.textSectorDistance)).setText(getBaseContext().getString(R.string.tracker_distance, String.format(Locale.getDefault(), "%.3f", sector.TotalDistance)));
        ((TextView) findViewById(R.id.textSectorMaxAltitude)).setText(getBaseContext().getString(R.string.tracker_maxaltitude, sector.MaxAltitude));
        ((TextView) findViewById(R.id.textSectorDesnivelPos)).setText(getBaseContext().getString(R.string.tracker_desnivel_pos, sector.DesnivelPos));
        ((TextView) findViewById(R.id.textSectorDesnivelNeg)).setText(getBaseContext().getString(R.string.tracker_desnivel_neg, sector.DesnivelNeg));

        Button poiMoreButton = findViewById(R.id.poiMore);
        poiMoreButton.setOnClickListener(v -> {
            routeMapView.clearSelectedSectors();
            closeBottomSheet(R.id.trackerBottomSheetSectorWrapper);
            //ShowPointInfo(poi);
        });

        showBottomSheet(R.id.trackerBottomSheetSectorWrapper);
    }
}

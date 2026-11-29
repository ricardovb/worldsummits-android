package worldsummits.ramLabs.namespace;

import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.location.Location;
import android.net.Uri;
import android.os.AsyncTask;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Message;
import android.preference.PreferenceManager;
import android.provider.Settings;
import android.view.KeyEvent;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ListPopupWindow;
import android.widget.RelativeLayout;
import android.widget.Toast;

import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.AdSize;
import com.google.android.gms.ads.AdView;
import com.karumi.dexter.PermissionToken;
import com.karumi.dexter.listener.PermissionRequest;

import java.io.File;
import java.lang.ref.WeakReference;
import java.util.ArrayList;

import butterknife.BindView;
import butterknife.ButterKnife;
import ramLabs.namespace.common.arEngine.ArEngine;
import ramLabs.namespace.common.billing.IabHelper;
import ramLabs.namespace.common.engines.ExpansionsManager;
import ramLabs.namespace.common.engines.GetLatestVersionTask;
import ramLabs.namespace.common.engines.GpsEngine;
import ramLabs.namespace.common.engines.LocationEngine;
import ramLabs.namespace.common.engines.NotificationsManager;
import ramLabs.namespace.common.engines.RouteRecorder;
import ramLabs.namespace.common.engines.WorldSummitsAPI;
import ramLabs.namespace.common.helpers.AppRater;
import ramLabs.namespace.common.interactors.CheckPermissionsInteractor;
import ramLabs.namespace.common.interactors.CheckPermissionsInteractorImpl;
import ramLabs.namespace.common.util.Devices;
import ramLabs.namespace.common.util.FileTools;
import ramLabs.namespace.common.util.Log;
import ramLabs.namespace.common.util.Metrics;
import ramLabs.namespace.common.util.ResourcesTool;
import ramLabs.namespace.common.util.UITools;
import worldsummits.ramLabs.namespace.mvp.views.activities.PurchaseWsProActivity;
import worldsummits.ramLabs.namespace.mvp.views.adapters.ListPopupWindowAdapter;

public class MainActivity extends WebActivity implements View.OnClickListener {

    private static final int EXPANSIONS_ACTIVITY = 4;
    private static final int DISCLAIMER_ACTIVITY = 7;
    private static final int PROFILE_ACTIVITY = 8;
    private static final int TRACK_ACTIVITY = 10;
    private static final int FMMSERVICES_ACTIVITY = 11;
    private static final int SETTINGS_ACTIVITY = 1;
    private static final int CONTACT_REQ_ACTIVITY = 2;
    private static final int SUGGEST_ACTIVITY = 5;
    private static final int SEARCH_ACTIVITY = 6;
    private static final int AUTO_ACTIVITY = 88;
    private static final int VIEWER_ACTIVITY = 100;


    //Start----------IN APP BILLING V3
    private IabHelper mHelper;
    //End----------IN APP BILLING V3

    private static boolean _mustShowDisclaimer = true;
    private static boolean _expansionsChecked = false;

    @BindView(R.id.linearLayoutAd)
    LinearLayout linearLayoutAd;
    @BindView(R.id.toolbar)
    androidx.appcompat.widget.Toolbar toolbar;
    @BindView(R.id.dashboard_button_play)
    Button dashboardButtonPlay;
    @BindView(R.id.dashboard_button_track)
    Button dashboardButtonTrack;
    @BindView(R.id.dashboard_button_track_recording)
    Button dashboardButtonTrackRecording;
    @BindView(R.id.dashboard_button_routes)
    Button dashboardButtonRoutes;
    @BindView(R.id.dashboard_button_expansions)
    Button dashboardButtonExpansions;
    @BindView(R.id.dashboard_button_fmmservices)
    Button dashboardButtonFmmservices;
    @BindView(R.id.dashboard_button_suggest)
    Button dashboardButtonSuggest;
    @BindView(R.id.dashboard_button_sharelocation)
    Button dashboardButtonSharelocation;
    @BindView(R.id.imageButtonHideHeader)
    ImageButton imageButtonHideHeader;
    @BindView(R.id.headerContainer)
    RelativeLayout headerContainer;

    private GetLatestVersionTask getLatestVersionTask = null;
    private GetLatestVersionTaskHandler getlatestVersionHandler;

    private static boolean _waitingForActivity = false;

    private static long _lastVersionCheck = 0;

    private View menuView;
    private ListPopupWindow popupWindow;
    private ArrayList<worldsummits.ramLabs.namespace.mvp.models.MenuItem> menuItems;
    private boolean checkPermissionsWorkInProgress;
    private boolean checkPermissionsGranted;
    private String deviceUniqueId = "";
    private static int resumeCount = 0;

    @Override
    public void onCreate(Bundle savedInstanceState) {

        this.WebViewEmbbebedOnHeader = true;

        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_main);
        ButterKnife.bind(this);

        try {

            this.AvoidResumeAndStop = true;

            Metrics.PACKAGE = Consts.PACKAGE;
            Metrics.Density = this.getResources().getDisplayMetrics().density;

            loadSettings();
            restoreExpansions();

            //attach event handler to dash buttons
            dashboardButtonPlay.setOnClickListener(this);
            dashboardButtonRoutes.setOnClickListener(this);
            dashboardButtonExpansions.setOnClickListener(this);

            dashboardButtonFmmservices.setOnClickListener(this);
            dashboardButtonFmmservices.setVisibility(View.GONE);

            dashboardButtonTrack.setOnClickListener(this);
            dashboardButtonTrackRecording.setOnClickListener(this);
            dashboardButtonTrackRecording.setVisibility(View.GONE);

            dashboardButtonSuggest.setOnClickListener(this);
            dashboardButtonSharelocation.setOnClickListener(this);
            imageButtonHideHeader.setOnClickListener(this);

            hideHeader();

            setToolbar();

            configureMenu();

            createAds();

            AppRater.app_launched(this);

            try
            {
                if (getIntent().getStringExtra("error") != null)
                {
                    // Some constants
                    final String LOG_LOCATION = (new File(Environment.getExternalStorageDirectory(), getString(ResourcesTool.Instance.photo_folder))).getAbsolutePath();

                    final File sddir = new File(LOG_LOCATION);
                    if (!sddir.exists()) {
                        sddir.mkdirs();
                    }

                    String prevText = FileTools.readTextFile(LOG_LOCATION + "/crashes.log");

                    prevText += getIntent().getStringExtra("error") + "\r\n";

                    FileTools.writeTextFile(prevText, LOG_LOCATION + "/crashes.log");
                }
            } catch (Exception ex) {
                Log.e("Error on onCreate.getErrorFromIntent, err: ", ex);
            }

//	  		RouteRecorder recorder = RouteRecorder.getInstance();
//	  		if (recorder.MustRecover())
//	  		{
//	  			Log.i("WSApplication Starting route recovering");
//	  			
//	  			recorder.StartRecover ();
//	  			RestartGpsService();
//	  		}
        } catch (Exception ex) {
            Log.e("Error on onCreate, err: ", ex);
        }
    }

    private void setToolbar() {
        toolbar.setTitle("");
        setSupportActionBar(toolbar);
    }

    private void configureMenu() {

        menuItems = new ArrayList<>();

        /*if (user != null) {
            User latestUser = meInteractor.getMe();
            try {
                if (!user.getImage().equals(latestUser.getImage())) {
                    Uri oldUri = Uri.parse(user.getImage());
                    if (oldUri != null) {
                        view.invalidateImage(oldUri);
                    }
                }
            } catch (Exception e) {

            }

            user = latestUser;
            menuItems.add(new MenuItem("", user));
        }*/

        menuItems.add(new worldsummits.ramLabs.namespace.mvp.models.MenuItem(getString(R.string.menu_settings), null));
        menuItems.add(new worldsummits.ramLabs.namespace.mvp.models.MenuItem(getString(R.string.menu_ascents), null));
        menuItems.add(new worldsummits.ramLabs.namespace.mvp.models.MenuItem(getString(R.string.menu_contact_req), null));
    }

    private void initMenu()
    {
        if (menuView != null)
        {
            ListPopupWindowAdapter mListPopUpAdapter = new ListPopupWindowAdapter(MainActivity.this, menuItems);
            popupWindow = new ListPopupWindow(this);
            popupWindow.setAdapter(mListPopUpAdapter);
            popupWindow.setAnchorView(menuView);
            popupWindow.setModal(true);
            popupWindow.setContentWidth(UITools.measureContentWidth(this, mListPopUpAdapter));
            popupWindow.setHeight(ListPopupWindow.WRAP_CONTENT);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                popupWindow.setBackgroundDrawable(getDrawable(R.drawable.menu_round_blue));
            }
            popupWindow.setOnItemClickListener((adapterView, view, position, l) -> {
                popupWindow.dismiss();
                switch (position) {
                    case 0:
                        showSettings();
                        break;
                    case 1:
                        showPendingAscents();
                        break;
                    case 2:
                        showContactRequest();
                        break;
                    default:
                        break;
                }
            });
        }

        if (popupWindow != null) {
            popupWindow.show();
        }
    }

//	   private void RestartGpsService()
//	   {
//		  if (!GpsService.WorkInProgress)
//		  {
//			  GpsService.setEngines(RouteManager.getInstance(), RouteRecorder.getInstance());
//			  startService(new Intent(this, GpsService.class));
//		  }
//	   }

    @Override
    protected void onStop() {
        try {
            //Unregister the observer since you dont need anymore
            super.onStop();

            closeBillingService();

            if (getLatestVersionTask != null)
                getLatestVersionTask.cancel(true);

            getLatestVersionTask = null;

            System.gc();
        } catch (Exception ex) {
            Log.e("Error on  MainAct.onStop, err: ", ex);
        }
    }

    @Override
    public void onDestroy() {
        try {
            if (adView != null)
                adView.destroy();
            super.onDestroy();

            GpsEngine.GetInstance(this, null).DisableGPS();

        } catch (Exception ex) {
            Log.e("Error on MainAct.onDestroy, err: ", ex);
        }
    }

    @Override
    public void onPause() {
        try {
            if (adView != null)
                adView.pause();
            super.onPause();
        } catch (Exception ex) {
            Log.e("Error on MainAct.onPause, err: ", ex);
        }
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        switch (item.getItemId()) {
            case R.id.toolbar_search:
                showSearch();
                return true;

            case R.id.toolbar_profile:
                ShowProfile(false);
                return true;

            case R.id.toolbar_more:
                menuView = findViewById(R.id.toolbar_more);
                initMenu();
                return true;

            default:
                return super.onOptionsItemSelected(item);
        }
    }

    private AdView adView;

    private void createAds() {
        try {
            if (!ExpansionsManager.getInstance(null).isNoAdsActive()) {
                if (adView == null) {
                    // Crear adView.
                    adView = new AdView(this);
                    adView.setAdUnitId(Consts.ADS_KEY);
                    adView.setAdSize(AdSize.BANNER);

                    // Añadirle adView.
                    linearLayoutAd.addView(adView);

                    // Iniciar una solicitud genérica.
                    AdRequest adRequest = new AdRequest.Builder().build();

                    // Cargar adView con la solicitud de anuncio.
                    adView.loadAd(adRequest);
                }

                adView.setVisibility(LinearLayout.VISIBLE);
            } else {
                hideAds();
            }
        } catch (Exception ex) {
            Log.e("Error on ShowAds(),  ", ex);
        }
    }

    private void hideAds() {
        try {
            if (adView != null) {
                adView.setVisibility(LinearLayout.INVISIBLE);
                adView.destroy();
                adView = null;
            }
        } catch (Exception ex) {
            Log.e("Error on ShowAds(),  ", ex);
        }
    }

    @Override
    public void onClick(View v) {
        switch (v.getId()) {
            case R.id.dashboard_button_play:
                showViewer();
                break;
            case R.id.dashboard_button_routes:
                showRoutes();
                break;
            case R.id.dashboard_button_expansions:
                showExpansions();
                break;
            case R.id.dashboard_button_fmmservices:
                showFmmServices();
                break;
            case R.id.dashboard_button_track:
            case R.id.dashboard_button_track_recording:
                showTrack();
                break;
            case R.id.dashboard_button_suggest:
                showSuggest();
                break;
            case R.id.dashboard_button_sharelocation:
                showShareLocation();
                break;
            case R.id.imageButtonHideHeader:
                hideHeader();
                break;
            default:
                break;
        }
    }

    private void showViewer() {
        try {
            if (!ShowDisclaimer()) {
                ShowAutoActivity();
            }
        } catch (Exception ex) {
            Log.e("Error on showViewer,  ", ex);
        }
    }

    private void checkAppPermissions() {
        CheckPermissionsInteractor checkPermissionsInteractor = new CheckPermissionsInteractorImpl();

        if (!checkPermissionsWorkInProgress && !checkPermissionsInteractor.hasPendingPermissionRequests()) {

            checkPermissionsWorkInProgress = true;
            checkPermissionsInteractor.checkAppPermissions(new CheckPermissionsInteractor.IPermissionListener() {
                @Override
                public void onPermissionGranted() {
                    checkPermissionsWorkInProgress = false;
                    checkPermissionsGranted = true;
                }

                @Override
                public void onPermissionDenied(boolean isAnyPermissionPermanentlyDenied) {
                    if (!isAnyPermissionPermanentlyDenied) {
                        checkPermissionsWorkInProgress = false;
                        checkAppPermissions();
                    }
                    else
                        showSomePermissionIsPermanentlyDenied();
                }

                @Override
                public void onPermissionRationaleShouldBeShown(PermissionRequest permission, PermissionToken token) {
                    token.continuePermissionRequest();
                    checkPermissionsWorkInProgress = false;
                }
            });
        }
    }

    private void showSomePermissionIsPermanentlyDenied() {
        try {

            new AlertDialog.Builder(this)
                    .setIcon(R.drawable.icon)
                    .setTitle(getString(R.string.app_name))
                    .setMessage(getString(R.string.app_some_permissions_has_been_denied))
                    .setPositiveButton(getString(R.string.app_open_settings), (dialog, id) -> {
                        checkPermissionsWorkInProgress = false;
                        ShowAppSettings();
                    })
                    .setNegativeButton(getString(R.string.app_ignore), (dialog, id) -> checkPermissionsWorkInProgress = false)
                    .show();

        } catch (Exception ex) {
            Log.e("Error on showSomePermissionIsPermanentlyDenied, ", ex);
            checkPermissionsWorkInProgress = false;
        }
    }

    private void ShowAppSettings() {
        try {
            /* bring up the APP Android settings */
            Intent intent = new Intent();
            intent.setAction(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
            Uri uri = Uri.fromParts("package", getPackageName(), null);
            intent.setData(uri);
            startActivity(intent);
        } catch (Exception ex) {
            Log.e("Error on ShowAppSettings, ", ex);
        }
    }

    private void ShowAutoActivity() {
        try {
            _waitingForActivity = true;

            LocationEngine.ClearLocation();

            SetLocationGPSActivity.UseLastKnowLocation = true;
            Intent showAutoIntent = new Intent(getBaseContext(),
                    SetLocationGPSActivity.class);
            startActivityForResult(showAutoIntent, AUTO_ACTIVITY);

        } catch (Exception ex) {
            Log.e("ShowAutoActivity Error: ", ex);
        }
    }

    private void onLocationCommitted() {
        try
        {
            //clear visible summits
            ArEngine.onDestroy();

            //Launches the viewer
            //Log.e(Consts.LOG_TAG, "ShowViewerActivity...");
            Intent showViewerIntent = new Intent(getBaseContext(), GoSummitActivity.class);
            startActivityForResult(showViewerIntent, VIEWER_ACTIVITY);

        } catch (Exception ex) {
            Log.e("onLocationCommitted Error: ", ex);
        }
    }

    @Override
    public void showExpansions() {
        try {
            _waitingForActivity = true;
            Intent expansionsActivity = new Intent(getBaseContext(), PurchaseWsProActivity.class);
            startActivityForResult(expansionsActivity, EXPANSIONS_ACTIVITY);
        } catch (Exception ex) {
            Log.e("Error on showExpansions,  ", ex);
        }
    }

    @Override
    public void ShowProfile(boolean showNotifications) {
        try {
            _waitingForActivity = true;
            ProfileActivity.ShowNotifications = showNotifications;
            Intent profileIntent = new Intent(getBaseContext(), ProfileActivity.class);
            startActivityForResult(profileIntent, PROFILE_ACTIVITY);
        } catch (Exception ex) {
            Log.e("Error on ShowProfile,  ", ex);
        }
    }

    private void showFmmServices() {
        try {
            _waitingForActivity = true;
            Intent fmmServicesActivity = new Intent(getBaseContext(), FmmServicesActivity.class);
            startActivityForResult(fmmServicesActivity, FMMSERVICES_ACTIVITY);
        } catch (Exception ex) {
            Log.e("Error on showFmmServices,  ", ex);
        }
    }

    private void showTrack() {
        try {
            _waitingForActivity = true;
            Intent trackIntent = new Intent(getBaseContext(), TrackerActivity.class);
            startActivityForResult(trackIntent, TRACK_ACTIVITY);
        } catch (Exception ex) {
            Log.e("Error on showTrack,  ", ex);
        }
    }

    private void showRoutes() {
        try {
            _waitingForActivity = true;
            RoutesActivity.StartUploadServiceAsked = false;
            Intent routesIntent = new Intent(getBaseContext(), RoutesActivity.class);
            startActivityForResult(routesIntent, PROFILE_ACTIVITY);
        } catch (Exception ex) {
            Log.e("Error on showRoutes,  ", ex);
        }
    }

    private boolean ShowDisclaimer() {
        if (_mustShowDisclaimer) {
            try {
                //Show disclaimer
                _waitingForActivity = true;
                Intent disclaimerIntent = new Intent(getBaseContext(), DisclaimerActivity.class);
                startActivityForResult(disclaimerIntent, DISCLAIMER_ACTIVITY);
                _mustShowDisclaimer = false;
                return true;
            } catch (Exception ex) {
                Log.e("Error on Show disclaimer,  ", ex);
            }
        }

        return false;
    }

    private void showSuggest() {
        try {
            SuggestPoiActivity.AutoPublish = true;
            SuggestPoiActivity.location = null;
            SuggestPoiActivity.PoiType = -1;
            Intent suggestSummIntent = new Intent(getBaseContext(), SuggestPoiActivity.class);
            startActivityForResult(suggestSummIntent, SUGGEST_ACTIVITY);
        } catch (Exception ex) {
            //Log.e(TAG, "Error on showPendingAscents,  " + ex.getMessage());
        }
    }

    private void showPendingAscents() {
        try {
            Intent pendingAscentActivity = new Intent(getBaseContext(), AscentsActivity.class);
            startActivityForResult(pendingAscentActivity, SEARCH_ACTIVITY);
        } catch (Exception ex) {
            //Log.e(TAG, "Error on showPendingAscents,  " + ex.getMessage());
        }
    }

    private void showSettings() {
        try {
            Intent settingsIntent = new Intent(getBaseContext(), SettingsActivity.class);
            startActivityForResult(settingsIntent, SETTINGS_ACTIVITY);
        } catch (Exception ex) {
            //Log.e(TAG, "Error on showSettings,  " + ex.getMessage());
        }
    }

    private void showContactRequest() {
        try {
            Intent contactReqIntent = new Intent(getBaseContext(), ContactActivity.class);
            startActivityForResult(contactReqIntent, CONTACT_REQ_ACTIVITY);
        } catch (Exception ex) {
            //Log.e(TAG, "Error on showContactRequest,  " + ex.getMessage());
        }
    }

    private void showSearch() {
        try {
            ShowUrlActivity.URL = Consts.NAMESPACE + getString(R.string.app_search_url);
            Intent searchIntent = new Intent(getBaseContext(), ShowUrlActivity.class);
            startActivityForResult(searchIntent, SEARCH_ACTIVITY);
        } catch (Exception ex) {
            //Log.e(TAG, "Error on showSearch,  " + ex.getMessage());
        }
    }

    private void showShareLocation() {
        try {
            ShareLocationActivity.location = null;
            Intent shareLocationIntent = new Intent(getBaseContext(), ShareLocationActivity.class);
            startActivityForResult(shareLocationIntent, SUGGEST_ACTIVITY);
        } catch (Exception ex) {
            //Log.e(TAG, "Error on showShareLocation,  " + ex.getMessage());
        }
    }

    @Override
    public void onResume() {
        try {
            super.onResume();

            Log.i("MainActivity.onResume ...");
            resumeCount++;

            hideHeader();

            if (RouteRecorder.GetInstance().IsRecording())// || RouteRecorder.getInstance().IsRecovering())
            {
                dashboardButtonTrack.setVisibility(View.GONE);
                dashboardButtonTrackRecording.setVisibility(View.VISIBLE);
            } else {
                dashboardButtonTrackRecording.setVisibility(View.GONE);
                dashboardButtonTrack.setVisibility(View.VISIBLE);
            }

            if (!ExpansionsManager.getInstance(null).isFederatedFMM()) {
                dashboardButtonFmmservices.setVisibility(View.GONE);
            } else {
                dashboardButtonFmmservices.setVisibility(View.VISIBLE);
            }

            if (!checkPermissionsGranted)
                checkAppPermissions();

            if (!_waitingForActivity) {
                showUnreadedNotificationsAvaliable();
            }

            _waitingForActivity = false;

            createAds();
            checkNewestVersions();

            if (adView != null)
                adView.resume();
        } catch (Exception ex) {
            Log.e("Error on MainActivity.onResume", ex);
        }
    }

    //    private void RestoreExpansionsIfNeeded() {
    private void restoreExpansions() {
        try {
//		    	SharedPreferences sharedPrefs = PreferenceManager.getDefaultSharedPreferences(getApplicationContext());
//		        
//		    	final boolean initialized = sharedPrefs.getBoolean("EXPANSIONS_RESTORED", false);
            if (!_expansionsChecked)
            {
                Toast.makeText(this, getString(R.string.app_main_check_expansions), Toast.LENGTH_LONG).show();

                //Start----------IN APP BILLING V3

                // compute your public key and store it in base64EncodedPublicKey
                mHelper = new IabHelper(this, Consts.Billing_base64EncodedPublicKey);

                mHelper.startSetup(result -> {

                    _expansionsChecked = true;

                    if (!result.isSuccess()) {
                        // Oh noes, there was a problem.
                        Toast.makeText(MainActivity.this, getString(R.string.expansions_activity_connection_error), Toast.LENGTH_LONG).show();
                        closeBillingService();
                        createAds();
                        return;
                    }
                    // Hooray, IAB is fully set up!

                    IabHelper.QueryInventoryFinishedListener mGotInventoryListener = (result1, inv) -> {
                        if (result1.isFailure()) {
                            // handle error here
                            Toast.makeText(MainActivity.this, getString(R.string.expansions_activity_connection_error), Toast.LENGTH_LONG).show();
                        } else {
                            ExpansionsManager.getInstance(null).setAvaliableExpansions(inv);
                        }

                        closeBillingService();
                        createAds();
                    };

                    mHelper.queryInventoryAsync(mGotInventoryListener);

                });
                //End----------IN APP BILLING V3

            }
////		        else
////		        {
////		        	//Log.i(Consts.LOG_TAG, "Expansions previously restored.");
////		        }
        } catch (Exception ex) {
            Log.e("Error on RestoreExpansionsIfNeeded", ex);
        }
    }

    private void loadSettings() {
        // Load preferences
        try {
            SharedPreferences sharedPrefs = PreferenceManager.getDefaultSharedPreferences(getApplicationContext());
            _mustShowDisclaimer = sharedPrefs.getBoolean("mustShowDisclaimer", _mustShowDisclaimer);

            deviceUniqueId = sharedPrefs.getString("deviceUniqueId", "");
            if (deviceUniqueId != null && deviceUniqueId.isEmpty()){
                try {
                    deviceUniqueId = java.util.UUID.randomUUID().toString();

                    SharedPreferences.Editor editor = sharedPrefs.edit();
                    editor.putString("deviceUniqueId", deviceUniqueId);
                    editor.apply();

                    Log.i("deviceUniqueId saved: " + deviceUniqueId);
                } catch (Exception ex) {
                    Log.e("Save settings deviceUniqueId Error: " + ex.getMessage());
                }
            }

            //Log.i(Consts.LOG_TAG, "Setting loaded ...");
        } catch (Exception ex) {
            Log.e("loadSettings Error: ", ex);
        }
    }

    private void closeBillingService() {
        //Log.i(Consts.LOG_TAG, "closeBillingService...");

        //Start----------IN APP BILLING V3
        if (mHelper != null) mHelper.dispose();
        mHelper = null;
        //End----------IN APP BILLING V3
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent intent) {
        try {
            super.onActivityResult(requestCode, resultCode, intent);

            //Log.i(Consts.LOG_TAG, "Activity Result, requestCode: " + requestCode + ", resultCode: " + resultCode);

            if ((requestCode == SETTINGS_ACTIVITY) || (requestCode == EXPANSIONS_ACTIVITY)) {

                loadSettings();
                restoreExpansions();

            } else if ((requestCode == DISCLAIMER_ACTIVITY) && (resultCode == RESULT_OK)) {

                showViewer();

            } else if (requestCode == AUTO_ACTIVITY) {

                if ((SetLocationGPSActivity.Location != null) && SetLocationGPSActivity.LocationCommited) {
                    LocationEngine.IsGpsLocation = true;

//                    SetLocationGPSActivity.Location.setLatitude(Double.parseDouble(getString(R.string.app_main_location_deflocation_lat)));
//                    SetLocationGPSActivity.Location.setLongitude(Double.parseDouble(getString(R.string.app_main_location_deflocation_long)));
//                    SetLocationGPSActivity.Location.setAltitude(Double.parseDouble(getString(R.string.app_main_location_deflocation_alt)));
//                    SetLocationGPSActivity.AltitudeSetted = true;

                    LocationEngine.CommitLocation(SetLocationGPSActivity.Location,
                            !SetLocationGPSActivity.AltitudeSetted, new LocationCommittedHandler(this));
                }

                System.gc();
            }
//	          else if (requestCode == REQUEST_CODE_RECOVER_PLAY_SERVICES)
//	          {
//		        if (resultCode == RESULT_CANCELED) {
//		          Toast.makeText(this, "Google Play Services must be installed.",
//		              Toast.LENGTH_SHORT).show();
//		          finish();
//		        }
//	          }
        } catch (Exception ex) {
            Log.e("Error on OnActivityResult,  ", ex);
        }
    }

    //@TargetApi(Build.VERSION_CODES.HONEYCOMB)
    private void checkNewestVersions() {
        try {
            if ((_lastVersionCheck + (Metrics.SendAppVersionInterval) < System.currentTimeMillis()))// && !_versionsChecked) --------------------------------
            {
                Log.i("checkNewestVersions.....");
                hideHeader();

                if (getlatestVersionHandler == null)
                    getlatestVersionHandler = new GetLatestVersionTaskHandler(this);

                PackageInfo manager = getPackageManager().getPackageInfo(getPackageName(), 0);
                Location loc = GpsEngine.GetLastLocation(this);
                String device;
                try {
                    device = Devices.getDeviceName();
                } catch (Exception ex) {
                    device = "Error";
                }

                _lastVersionCheck = System.currentTimeMillis();


                GetLatestVersionTask getLatestVersionTask = new GetLatestVersionTask(WorldSummitsAPI.GetInstance().Ticket,
                        getString(R.string.lang_code),
                        manager.versionName,
                        GetLatestVersionTask.GetExtraData(loc,
                                ExpansionsManager.getInstance(null).getBoughtExpansions()
                                , device
                                , this.getResources().getDisplayMetrics()
                                , deviceUniqueId
                                , manager.versionCode
                                , resumeCount),
                        getlatestVersionHandler);

                getLatestVersionTask.executeOnExecutor(AsyncTask.THREAD_POOL_EXECUTOR, (Void) null);
            }
        } catch (Exception ex) {
            Log.e("Error on checkNewestVersions,  ", ex);
            _lastVersionCheck = System.currentTimeMillis();
        }
    }

    private void showNewestVersionAvaliable() {
        try {
            new AlertDialog.Builder(this)
                    .setIcon(R.drawable.icon)
                    .setTitle(getString(R.string.app_name))
                    .setMessage(getString(R.string.new_version_found))
                    .setPositiveButton(getString(android.R.string.yes), (dialog, id) -> {
                        try {
                            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=worldsummits.ramLabs.namespace")));
                        } catch (ActivityNotFoundException anfe) {
                            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("http://play.google.com/store/apps/details?id=worldsummits.ramLabs.namespace")));
                        }
                    })
                    .setNegativeButton(getString(android.R.string.no), (dialog, id) -> { UITools.DismissDialog(dialog); })
                    .show();

        } catch (Exception ex) {
            Log.e("Error on showNewestVersionAvaliable,  ", ex);
        }
    }

    static class GetLatestVersionTaskHandler extends Handler {
        private final WeakReference<MainActivity> mThis;

        GetLatestVersionTaskHandler(MainActivity _this) {
            mThis = new WeakReference<>(_this);
        }

        @Override
        public void handleMessage(Message msg) {
            try {
                MainActivity _this = mThis.get();
                if (_this != null) {

                    if (msg.what == 0) {
                        if (GetLatestVersionTask.MustUpdate)
                            _this.showNewestVersionAvaliable();
                        else if (!GetLatestVersionTask.ShowUrl.isEmpty())
                            _this.showHeaderWebView(GetLatestVersionTask.ShowUrl,
                                    GetLatestVersionTask.MaxRequestSec,
                                    GetLatestVersionTask.HeaderHeight,
                                    GetLatestVersionTask.HeaderTop,
                                    GetLatestVersionTask.ShowAfterLoad);
                    }
                }
            } catch (Exception ex) {
                Log.e("GetLatestVersionTaskHandler handleMessage error: ", ex);
            }
        }
    }

    static class LocationCommittedHandler extends Handler {
        private final WeakReference<MainActivity> mThis;

        LocationCommittedHandler(MainActivity _this) {
            mThis = new WeakReference<>(_this);
        }

        @Override
        public void handleMessage(Message msg) {
            MainActivity _this = mThis.get();
            if (_this != null) {
                if (msg.what == LocationEngine.LOCATION_SUCCESS) {
                    _this.onLocationCommitted();
                }
            }
        }
    }

    private void showUnreadedNotificationsAvaliable() {
        try {
            if ((NotificationsManager.UnreadedNotificationsCount > 0) && (!NotificationsManager.ShowedUnreadedNotificationsDialog)) {
                NotificationsManager.ShowedUnreadedNotificationsDialog = true;

                new AlertDialog.Builder(this)
                        .setIcon(R.drawable.icon)
                        .setTitle(getString(R.string.app_name))
                        .setMessage(getString(R.string.notifications_pending, NotificationsManager.UnreadedNotificationsCount))
                        .setPositiveButton(getString(android.R.string.yes), (dialog, id) -> ShowProfile(true))
                        .setNegativeButton(getString(android.R.string.no), (dialog, id) -> UITools.DismissDialog(dialog))
                        .show();
            } else
                checkNewestVersions();

        } catch (Exception ex) {
            Log.e("Error on showUnreadedNotificationsAvaliable, ", ex);
        }
    }

    private String Url = "";
    private boolean ShowAfterLoad = true;
    private boolean HeaderIsVisible = false;

    private void showHeaderWebView(String url, int maxTime, int heigth, int top, boolean sal) {
        try {
            if (_lastVersionCheck + (maxTime * 1000) > System.currentTimeMillis()) {
                setHeaderHeight(heigth);
                setHeaderTop(top);

                Url = url;
                ShowAfterLoad = sal;
                initUI();
                hideAds();
            }
        } catch (Exception ex) {
            Log.e("Error on showHeaderWebView,  ", ex);
            hideHeader();
        }
    }

    @Override
    public void loadUrl() {
        webView.loadUrl(Url);
    }

    @Override
    public void onPageLoaded() {
        if (ShowAfterLoad)
            showHeader();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.toolbar_menu, menu);
        return true;
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (event.getAction() == KeyEvent.ACTION_DOWN) {
            switch (keyCode) {
                case KeyEvent.KEYCODE_BACK: {
                    if (HeaderIsVisible) {
                        hideHeader();
                        return true;
                    }
                }
            }

        }

        return super.onKeyDown(keyCode, event);
    }

    @Override
    public void showHeader() {
        try {
            if (headerContainer != null) {
                headerContainer.setVisibility(View.VISIBLE);
                HeaderIsVisible = true;
                headerContainer.invalidate();
            }
        } catch (Exception ex) {
            Log.e("showHeader() error: ", ex);
        }
    }

    @Override
    public void hideHeader() {
        try {
            if (headerContainer != null) {
                headerContainer.post(() -> {
                    try {
                        headerContainer.setVisibility(View.INVISIBLE);
                        headerContainer.invalidate();

                        HeaderIsVisible = false;
                    } catch (Exception ex) {
                        Log.e("hideHeader_post() error: ", ex);
                    }
                });
            }
        } catch (Exception ex) {
            Log.e("hideHeader() error: ", ex);
        }
    }

    @Override
    public boolean isHeaderVisible() {
        try {
            return (headerContainer != null) && headerContainer.getVisibility() == View.VISIBLE;
        } catch (Exception ex) {
            Log.e("isHeaderVisible() error: ", ex);
        }
        return false;
    }

    @Override
    public void setHeaderHeight(final int heigth) {
        try {
            if ((headerContainer != null) && (heigth > -1)) {
                headerContainer.post(() -> {
                    try {
                        headerContainer.getLayoutParams().height = heigth;
                        headerContainer.invalidate();
                    } catch (Exception ex) {
                        Log.e("setHeaderHeight_post() error: ", ex);
                    }
                });
            }
        } catch (Exception ex) {
            Log.e("setHeaderHeight() error: ", ex);
        }
    }

    @Override
    public int getHeaderHeight() {
        try {
            return (headerContainer != null) ? headerContainer.getLayoutParams().height : -1;
        } catch (Exception ex) {
            Log.e("getHeaderHeight() error: ", ex);
        }
        return -1;
    }

    @Override
    public void setHeaderTop(final int top) {
        try {
            if ((headerContainer != null) && (top > -1)) {
                headerContainer.post(() -> {
                    try {
                        ((RelativeLayout.LayoutParams) headerContainer.getLayoutParams()).topMargin = top;
                        headerContainer.invalidate();
                    } catch (Exception ex) {
                        Log.e("setHeaderTop_post() error: ", ex);
                    }
                });
            }
        } catch (Exception ex) {
            Log.e("setHeaderTop() error: ", ex);
        }
    }

    @Override
    public int getHeaderTop() {
        try {
            return (headerContainer != null) ? ((RelativeLayout.LayoutParams) headerContainer.getLayoutParams()).topMargin : -1;
        } catch (Exception ex) {
            Log.e("getHeaderTop() error: ", ex);
        }
        return -1;
    }

    @Override
    public void showHeaderCloseBtn() {
        try {
            if (imageButtonHideHeader != null) {
                imageButtonHideHeader.post(() -> {
                    try {
                        imageButtonHideHeader.setVisibility(View.VISIBLE);
                        imageButtonHideHeader.invalidate();
                    } catch (Exception ex) {
                        Log.e("showHeaderCloseBtn_post() error: ", ex);
                    }
                });
            }
        } catch (Exception ex) {
            Log.e("showHeaderCloseBtn() error: ", ex);
        }
    }

    @Override
    public void hideHeaderCloseBtn() {
        try {
            if (imageButtonHideHeader != null) {
                imageButtonHideHeader.post(() -> {
                    try {
                        imageButtonHideHeader.setVisibility(View.INVISIBLE);
                        imageButtonHideHeader.invalidate();
                    } catch (Exception ex) {
                        Log.e("hideHeaderCloseBtn_post() error: ", ex);
                    }
                });
            }
        } catch (Exception ex) {
            Log.e("hideHeaderCloseBtn() error: ", ex);
        }
    }
}

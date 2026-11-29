package worldsummits.ramLabs.namespace;

import android.app.AlertDialog;
import android.app.Dialog;
import android.app.ProgressDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.location.Location;
import android.os.Bundle;
import android.os.Handler;
import android.os.Message;
import android.preference.PreferenceManager;
import android.view.KeyEvent;
import android.view.View;
import android.view.View.OnClickListener;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.AdSize;
import com.google.android.gms.ads.AdView;

import java.lang.ref.WeakReference;
import java.util.Locale;

import ramLabs.namespace.common.engines.ExpansionsManager;
import ramLabs.namespace.common.engines.LocationEngine;
import ramLabs.namespace.common.engines.RouteManager;
import ramLabs.namespace.common.engines.location.PointOfInterestMgr;
import ramLabs.namespace.common.entities.Route;
import ramLabs.namespace.common.offlineMaps.MapDrawer;
import ramLabs.namespace.common.offlineMaps.providers.MapProviderFactory;
import ramLabs.namespace.common.offlineMaps.OfflineMapsMgr;
import ramLabs.namespace.common.util.ExceptionHandler;
import ramLabs.namespace.common.util.Log;
import ramLabs.namespace.common.util.Metrics;
import ramLabs.namespace.common.util.UITools;
import ramLabs.namespace.common.views.PlotView;
import ramLabs.namespace.common.views.RouteMapView;
import worldsummits.ramLabs.namespace.mvp.views.activities.BaseActivity;
import worldsummits.ramLabs.namespace.services.ws_service.WSService;

//import android.util.Log;

public class RouteViewerActivity extends BaseActivity {

    private static final int OFFLINEMAPS_SETTINGS_ACTIVITY = 9;
    private boolean WaitingForOMSettingsActivity = false;

    public static String TheRouteId;
    private Route TheRoute;

    private PlotView altPlotView;
    private RouteMapView routeMapView;

    private ImageButton uploadBtn;
    private ImageButton photoBtn;

    private ScrollView scrollView;

    private GetAreaPointsHandler areaPointsHandler;

    private OfflineMapsHandler mOffMapsHandler = null;
    private ProgressDialog m_ProgressDialog = null;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Thread.setDefaultUncaughtExceptionHandler(new ExceptionHandler(this));

        setContentView(R.layout.routeviewer_activity);

        Metrics.PACKAGE = Consts.PACKAGE;
        Metrics.Density = this.getResources().getDisplayMetrics().density;

        LoadSettings();
        LoadOfflineMapsSettings();

        scrollView = ((ScrollView) findViewById(R.id.linearLayoutScroll));

        altPlotView = new PlotView(this);
        ((LinearLayout) findViewById(R.id.linearLayoutAltPlot)).addView(altPlotView);

        // Set offline mapps handler
        mOffMapsHandler = new OfflineMapsHandler(RouteViewerActivity.this);
        OfflineMapsMgr.mapsProviderHandler = mOffMapsHandler;

        routeMapView = new RouteMapView(this);
        ((LinearLayout) findViewById(R.id.linearLayoutMap)).addView(routeMapView);

        photoBtn = ((ImageButton) findViewById(R.id.photoButton));

        ImageButton mapBtn = ((ImageButton) findViewById(R.id.mapButton));
        mapBtn.setBackgroundResource(R.drawable.map_small);
        mapBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                Location tmpLoc = new Location("");
                tmpLoc.setLatitude(TheRoute.Waypoints.get(0).latitude);
                tmpLoc.setLongitude(TheRoute.Waypoints.get(0).longitude);
                tmpLoc.setAltitude(TheRoute.Waypoints.get(0).altitude);

                MapsActivity.CurrentLocation = tmpLoc;
                MapsActivity.SettedRoute = TheRoute;

                Intent showMapIntent = new Intent(getBaseContext(), MapsActivity.class);
                startActivityForResult(showMapIntent, 0);
            }
        });

        uploadBtn = ((ImageButton) findViewById(R.id.publishButton));

        ImageButton deleteBtn = ((ImageButton) findViewById(R.id.deleteButton));
        deleteBtn.setBackgroundResource(R.drawable.delete);
        deleteBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                ShowConfirmDelete();
            }
        });

        Button buttonOfflineMaps = ((Button) findViewById(R.id.buttonOfflineMaps));
        buttonOfflineMaps.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                ShowOfflineMapsDialog();
            }
        });

        CreateAds();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);

        //Log.i(TAG, "TrackerActivity onNewIntent");
        setIntent(intent);
    }

    @Override
    public void onResume() {
        super.onResume();
        try {
            if (WaitingForOMSettingsActivity) {
                LoadOfflineMapsSettings();
                WaitingForOMSettingsActivity = false;
                ShowOfflineMapsDialog();
            }

            RepaintRoute();

            if (adView != null)
                adView.resume();

        } catch (Exception ex) {
            Log.e("Error on onResume, err: ", ex);
        }
    }

    @Override
    public void onDestroy() {
        try {
            super.onDestroy();

            //Log.i(TAG, "TrackerActivity DESTROYED.");

            if (adView != null)
                adView.destroy();

            altPlotView.destroy();
            routeMapView.destroy();

            unbindDrawables(findViewById(R.id.RouteViewerRootView));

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

    private void RepaintRoute() {
        try {
            TheRoute = RouteManager.GetInstance().GetRoute(TheRouteId);
            if (TheRoute == null)
                finish();

            scrollView.setVisibility(View.VISIBLE);

            //Set Buttons visibility
            if ((TheRoute.Images != null) && (TheRoute.Images.size() > 0)) {
                photoBtn.setBackgroundResource(R.drawable.gallery);
                photoBtn.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        RouteImagesActivity.Images = TheRoute.Images;

                        Intent routeImagesActivity = new Intent(getBaseContext(), RouteImagesActivity.class);
                        startActivityForResult(routeImagesActivity, 2);
                    }
                });
            } else
                photoBtn.setBackgroundResource(R.drawable.gallery_disabled);

            if (TheRoute.IsUploaded() || WSService.IsRouteWaiting(TheRoute.Id)) //Changed: 3.1
            {
                if (WSService.IsRouteWaiting(TheRoute.Id)) {
                    uploadBtn.setBackgroundResource(R.drawable.publishbtn_disabled);
                } else {
                    uploadBtn.setBackgroundResource(R.drawable.webbtn);
                    uploadBtn.setOnClickListener(new View.OnClickListener() {
                        public void onClick(View v) {
                            ShowRouteOnWeb();
                        }
                    });
                }
            } else {
                uploadBtn.setBackgroundResource(R.drawable.publishbtn);
                uploadBtn.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        ShowUploadRoute();
                    }
                });
            }

            // UPDATE ALT PLOT VIEW
            altPlotView.setRoute(TheRoute);
            altPlotView.updateView();


            // UPDATE MAP VIEW
            // Set route map view offline maps handler
            if (mOffMapsHandler == null)
            {
                mOffMapsHandler = new OfflineMapsHandler(RouteViewerActivity.this);
                routeMapView.setOffMapsHandler(mOffMapsHandler);
            }

            routeMapView.setOfflineMapsOnTheFly(false); // Metrics.IsOfflineMapsOnFlyEnabled

            // Set current route
            routeMapView.setRoute(TheRoute, true);
            routeMapView.setDrawCoverage(TheRoute.HasCoverage);

            // Set location
            Location loc = new Location("");
            loc.setLatitude((TheRoute.MaxLat + TheRoute.MinLat) / 2f);
            loc.setLongitude((TheRoute.MaxLng + TheRoute.MinLng) / 2f);

            // Set area pois
            PointOfInterestMgr thePoiMgr = PointOfInterestMgr.GetInstance();
            if (thePoiMgr.CanUseAreaPois(loc, Metrics.AreaDistanceOfView))
            {
                routeMapView.setAreaPois(thePoiMgr.GetAllAreaPois());
            }
            else
            {
                areaPointsHandler = new GetAreaPointsHandler(RouteViewerActivity.this);
                thePoiMgr.LoadAreaPois(loc, areaPointsHandler, Metrics.AreaDistanceOfView);
            }

            // Set near routes
            routeMapView.setNearRoutes(RouteManager.GetInstance().GetNearRoutes(loc, (Metrics.AreaDistanceOfView * 0.3f)));

            // Invoke redraw
            routeMapView.updateView();


            // UPDATE TEXT VIEWS
            TextView nameView = (TextView) findViewById(R.id.textName);
            nameView.setText(TheRoute.Name);

            TextView chronoView = (TextView) findViewById(R.id.textChrono);

            ((TextView) findViewById(R.id.text_ascents)).setText(TheRoute.Description);
            ((TextView) findViewById(R.id.textDistance)).setText(getBaseContext().getString(R.string.tracker_distance, String.format(Locale.getDefault(), "%.3f", TheRoute.TotalDistance)));
            ((TextView) findViewById(R.id.textMinAltitude)).setText(getBaseContext().getString(R.string.tracker_minaltitude, TheRoute.MinAltitude));
            ((TextView) findViewById(R.id.textMaxAltitude)).setText(getBaseContext().getString(R.string.tracker_maxaltitude, TheRoute.MaxAltitude));
            ((TextView) findViewById(R.id.textDesnivelPos)).setText(getBaseContext().getString(R.string.tracker_desnivel_pos, TheRoute.DesnivelPos));
            ((TextView) findViewById(R.id.textDesnivelNeg)).setText(getBaseContext().getString(R.string.tracker_desnivel_neg, TheRoute.DesnivelNeg));

            if ((TheRoute.EndMilis - TheRoute.StartMilis) > 0) {
                if (TheRoute.TotalRestTime > 0)
                    chronoView.setText(Metrics.GetTimeStampText(TheRoute.GetWalkedTime(false), true) + " (" + Metrics.GetTimeStampText(TheRoute.GetTotalRestTime(false), false) + ")");
                else
                    chronoView.setText(Metrics.GetTimeStampText(TheRoute.GetWalkedTime(false), true));

                ((TextView) findViewById(R.id.textAvgVelocity)).setText(getBaseContext().getString(R.string.tracker_avgvelocity, String.format(Locale.getDefault(), "%.1f", TheRoute.AvgVelocity)));
                ((TextView) findViewById(R.id.textMaxVelocity)).setText(getBaseContext().getString(R.string.tracker_maxvelocity, String.format(Locale.getDefault(), "%.1f", TheRoute.MaxVelocity)));
                ((TextView) findViewById(R.id.textAvgAltitudeGain)).setText(getBaseContext().getString(R.string.tracker_altitudegainavg, String.format(Locale.getDefault(), "%.1f", TheRoute.AvgAltitudeGain)));
                ((TextView) findViewById(R.id.textMaxAltitudeGain)).setText(getBaseContext().getString(R.string.tracker_altitudegainmax, String.format(Locale.getDefault(), "%.1f", TheRoute.MaxAltitudeGain)));
            } else {
                LinearLayout linearRight = (LinearLayout) findViewById(R.id.linearLayoutRight);
                linearRight.setVisibility(View.GONE);
                chronoView.setVisibility(View.GONE);
            }

            System.gc();

        } catch (OutOfMemoryError e) {
            Log.e("Error on RepaintRoute OutOfMemoryError", e);
        } catch (Exception ex) {
            Log.e("Error on RepaintRoute, err: ", ex);
        }
    }

    private void LoadSettings() {
        // Load preferences
        try {
            SharedPreferences sharedPrefs = PreferenceManager.getDefaultSharedPreferences(getApplicationContext());

            LocationEngine.CoordinateType = sharedPrefs
                    .getBoolean("checkboxCoordinateType",
                            LocationEngine.CoordinateType);

            //Log.i(TAG, "Setting loaded ...");
        } catch (Exception ex) {
            //Log.e(TAG, "LoadSettings Error: " + ex.getMessage());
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

    private void ShowUploadRoute() {
        try {
            //Toast.makeText(this, getString(R.string.app_main_msg_showing_upload_route), Toast.LENGTH_LONG).show();

            PublishRouteActivity.WalkedRoute = TheRoute;
            PublishRouteActivity.IsOnEdit = false;

            Intent uploadRouteActivity = new Intent(getBaseContext(), PublishRouteActivity.class);
            startActivityForResult(uploadRouteActivity, 1);
        } catch (Exception ex) {
            //Log.e(Consts.LOG_TAG, "Error on ShowUploadRoute,  " + ex.getMessage());
        }
    }

    private void ShowRouteOnWeb() {
        try {
            SearchRoutesActivity.SelectedRoute = TheRoute;
            Intent routesIntent = new Intent(getBaseContext(), SearchRoutesActivity.class);
            startActivityForResult(routesIntent, 1);
        } catch (Exception ex) {
            //Log.e(TAG, "Error on ShowRoutes,  " + ex.getMessage());
        }
    }

    private void ShowConfirmDelete() {
        new AlertDialog.Builder(this)
                .setIcon(R.drawable.icon)
                .setTitle(getString(R.string.routes_activity_confirmdelete_title))
                .setMessage(getString(R.string.routes_activity_confirmdelete_msg, TheRoute.Name))
                .setPositiveButton(getString(android.R.string.yes), new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface dialog, int id) {
                        RouteManager.GetInstance().RemoveRoute(TheRoute.Id);
                        finish();
                    }
                })
                .setNegativeButton(getString(android.R.string.no), new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface dialog, int id) {
                    }
                })
                .show();
    }

    @Override
    public void onPause() {
        try {
            if (adView != null)
                adView.pause();
            super.onPause();

            MapDrawer.OnStop();
        } catch (Exception ex) {
            //Log.e(Consts.LOG_TAG, "Error on onPause, err: " + ex.getMessage());
        }
    }

    private AdView adView;

    private void CreateAds() {
        try {
            if (!ExpansionsManager.getInstance(null).isNoAdsActive()) {
                if (adView == null) {
                    // Crear adView.
                    adView = new AdView(this);
                    adView.setAdUnitId(Consts.ADS_KEY);
                    adView.setAdSize(AdSize.BANNER);

                    // Buscar LinearLayout suponiendo que se le ha asignado
                    // el atributo android:id="@+id/mainLayout".
                    LinearLayout layout = (LinearLayout) findViewById(R.id.linearLayoutAd);

                    // Añadirle adView.
                    layout.addView(adView);

                    // Iniciar una solicitud genérica.
                    AdRequest adRequest = new AdRequest.Builder().build();

                    // Cargar adView con la solicitud de anuncio.
                    adView.loadAd(adRequest);
                }

                adView.setVisibility(LinearLayout.VISIBLE);
            } else {
                if (adView != null) {
                    adView.setVisibility(LinearLayout.INVISIBLE);
                    adView.destroy();
                    adView = null;
                }
            }
        } catch (Exception ex) {
            //Log.e(TAG, "Error on ShowAds(),  " + ex.getMessage());
        }
    }

    static class GetAreaPointsHandler extends Handler {
        private final WeakReference<RouteViewerActivity> mThis;

        GetAreaPointsHandler(RouteViewerActivity _this) {
            mThis = new WeakReference<>(_this);
        }

        @Override
        public void handleMessage(Message msg) {
            RouteViewerActivity _this = mThis.get();
            if ((_this != null) && (msg.what == 1)) {
                _this.RepaintRoute();
            }
        }
    }

    static class OfflineMapsHandler extends Handler {
        private final WeakReference<RouteViewerActivity> mThis;

        OfflineMapsHandler(RouteViewerActivity _this) {
            mThis = new WeakReference<>(_this);
        }

        @Override
        public void handleMessage(Message msg) {
            RouteViewerActivity _this = mThis.get();
            if (_this != null) {
                _this.OfflineMapsFinished(msg.what);
            }
        }
    }

    private void OfflineMapsFinished(int msg) {
        //-2 -- MapImagesProviderTask NO INTERNET CONNECTION...
        //-1 -- MapImagesProviderTask is WORKING
        // 0 -- MAP IMAGE PROVIDE ERROR
        // 1 -- MapImages PROVIDED!!!!
        // 2 -- MAP IMAGE PROVIDED

        if (msg < 2)
        {
            UITools.DismissDialog(m_ProgressDialog);

            if (msg == -2)
                Toast.makeText(this, getString(R.string.internet_connectionerror), Toast.LENGTH_LONG).show();
            else
                RepaintRoute();
        }
        else if (m_ProgressDialog != null)
        {
            m_ProgressDialog.setProgress(OfflineMapsMgr.GetInstance().GetProgress());
            RepaintRoute();
        }
    }

    private void ShowOfflineMapsDialog() {
        final Dialog dialog = new Dialog(this);
        dialog.setTitle(getString(R.string.app_om_title));

        LinearLayout ll = new LinearLayout(this);
        ll.setOrientation(LinearLayout.VERTICAL);

        Button b1 = new Button(this);
        b1.setText(getString(R.string.app_om_download));
        b1.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {

                try {
                    UITools.DismissDialog(dialog);

                    if (mOffMapsHandler == null)
                        mOffMapsHandler = new OfflineMapsHandler(RouteViewerActivity.this);

                    if (m_ProgressDialog == null) {
                        m_ProgressDialog = new ProgressDialog(RouteViewerActivity.this);
                        m_ProgressDialog.setCancelable(false);
                        m_ProgressDialog.setCanceledOnTouchOutside(false);

                        m_ProgressDialog.setProgressStyle(ProgressDialog.STYLE_HORIZONTAL);
                        m_ProgressDialog.setProgress(0);

                        m_ProgressDialog.setTitle(getString(R.string.expansions_activity_pleasewait));
                        m_ProgressDialog.setMessage(getString(R.string.expansions_activity_gettinginfo));

                        m_ProgressDialog.setButton(ProgressDialog.BUTTON_NEUTRAL,
                                getString(android.R.string.cancel), (DialogInterface.OnClickListener) null);

                        m_ProgressDialog.show();

                        Button dialogButton = m_ProgressDialog.getButton(DialogInterface.BUTTON_NEUTRAL);

                        dialogButton.setOnClickListener(new View.OnClickListener() {
                            @Override
                            public void onClick(View dialog) {
                                OfflineMapsMgr.GetInstance().OnStop();
                                OfflineMapsFinished(0);

                                UITools.DismissDialog(m_ProgressDialog);
                            }
                        });
                    } else
                        m_ProgressDialog.show();

                    OfflineMapsMgr.GetInstance().ProvideMapImages((float) TheRoute.MaxLat, (float) TheRoute.MinLng, (float) TheRoute.MinLat, (float) TheRoute.MaxLng, mOffMapsHandler);
                } catch (Exception ex) {
                    Log.e("Error on ShowOfflineMapsDialog() ", ex);
                }
            }
        });
        ll.addView(b1);

        Button b2 = new Button(this);
        b2.setText(getString(R.string.app_om_tackersettings));
        b2.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                UITools.DismissDialog(dialog);
                WaitingForOMSettingsActivity = true;

                double centerLat = (TheRoute.MaxLat + TheRoute.MinLat) / 2.0;
                double centerLng = (TheRoute.MaxLng + TheRoute.MinLng) / 2.0;

                TrackeOMSettingsActivity.AvailableMaps = MapProviderFactory.GetAvailableMaps(centerLat, centerLng);

                Intent omSettingsIntent = new Intent(getBaseContext(), TrackeOMSettingsActivity.class);
                startActivityForResult(omSettingsIntent, OFFLINEMAPS_SETTINGS_ACTIVITY);
            }
        });
        ll.addView(b2);

        dialog.setOnKeyListener(new Dialog.OnKeyListener() {
            public boolean onKey(DialogInterface arg0, int keyCode,
                                 KeyEvent event) {
                if (keyCode == KeyEvent.KEYCODE_BACK) {
                    UITools.DismissDialog(arg0);
                }
                return true;
            }
        });

        // Showing Alert Message
        dialog.setContentView(ll);
        dialog.show();
    }
}

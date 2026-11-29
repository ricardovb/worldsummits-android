package worldsummits.ramLabs.namespace;

import android.content.Intent;
import android.content.SharedPreferences;
import android.location.Location;
import android.os.Bundle;
import android.os.Handler;
import android.os.Message;
import android.preference.PreferenceManager;
import android.view.View;
import android.view.View.OnClickListener;
import android.widget.Button;
import android.widget.LinearLayout;

import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.AdSize;
import com.google.android.gms.ads.AdView;

import java.lang.ref.WeakReference;

import butterknife.BindView;
import butterknife.ButterKnife;
import ramLabs.namespace.common.arEngine.ArEngine;
import ramLabs.namespace.common.engines.ExpansionsManager;
import ramLabs.namespace.common.engines.LocationEngine;
import ramLabs.namespace.common.util.Log;
import worldsummits.ramLabs.namespace.mvp.views.activities.BaseActivity;

//import android.util.Log;

public class SetLocationActivity extends BaseActivity implements OnClickListener {

    private static final int MAPS_ACTIVITY = 5;
    private static final int MANUAL_ACTIVITY = 7;
    private static final int AUTO_ACTIVITY = 88;
    @BindView(R.id.dashboard_button_gps)
    Button dashboardButtonGps;
    @BindView(R.id.dashboard_button_maps)
    Button dashboardButtonMaps;
    @BindView(R.id.dashboard_button_manual)
    Button dashboardButtonManual;

    private LocationCommitedHandler handler;

    public static Location SettedLocation;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.setlocation_activity);
        ButterKnife.bind(this);

        LoadSettings();

        // attach event handler to dash buttons
        dashboardButtonGps.setOnClickListener(this);
        dashboardButtonMaps.setOnClickListener(this);
        dashboardButtonManual.setOnClickListener(this);

        handler = new LocationCommitedHandler(this);

        CreateAds();
    }

    @Override
    public void onResume() {
        super.onResume();
        try {
            //Log.i(TAG, "SetLocationActivity RESUMED.");

            ArEngine.onDestroy();

            if (adView != null)
                adView.resume();

        } catch (Exception ex) {
            Log.e("Error on onResume, err: ", ex);
        }
    }

    @Override
    public void onClick(View v) {
        switch (v.getId()) {
            case R.id.dashboard_button_gps:
                ShowAutoActivity(true);
                break;
            case R.id.dashboard_button_maps:
                ShowMapsActivity();
                break;
            case R.id.dashboard_button_manual:
                ShowManualActivity();
                break;
            default:
                break;
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode,
                                    Intent intent) {
        try {
            super.onActivityResult(requestCode, resultCode, intent);

            //Log.i(TAG, "Activity Result, requestCode: " + requestCode+ ", resultCode: " + resultCode);

            switch (requestCode) {
                case AUTO_ACTIVITY:

                    if ((SetLocationGPSActivity.Location != null) && SetLocationGPSActivity.LocationCommited) {
                        LocationEngine.IsGpsLocation = true;
                        LocationEngine.CommitLocation(SetLocationGPSActivity.Location,
                                !SetLocationGPSActivity.AltitudeSetted, handler);
                    }

                    System.gc();

                    break;

                case MAPS_ACTIVITY:

                    if ((MapsActivity.SettedLocation != null)) {
                        LocationEngine.IsGpsLocation = false;
                        LocationEngine.CommitLocation(MapsActivity.SettedLocation, false, handler);
                    }

                    MapsActivity.SettedLocation = null;
                    System.gc();

                    break;

                case MANUAL_ACTIVITY:

                    if (SetLocationManualActivity.Location != null) {
                        LocationEngine.IsGpsLocation = false;
                        LocationEngine.CommitLocation(SetLocationManualActivity.Location, false, handler);
                    }

                    SetLocationManualActivity.Location = null;

                    System.gc();

                    break;
            }
        } catch (Exception ex) {
            Log.e("Error on OnActivityResult,  ", ex);
        }
    }

    private void ShowAutoActivity(boolean useLastKnowLocation) {
        try {
            LocationEngine.ClearLocation();

            SetLocationGPSActivity.UseLastKnowLocation = useLastKnowLocation;
            Intent showAutoIntent = new Intent(getBaseContext(),
                    SetLocationGPSActivity.class);
            startActivityForResult(showAutoIntent, AUTO_ACTIVITY);
        } catch (Exception ex) {
            Log.e("ShowAutoActivity Error: ", ex);
        }
    }

    private void ShowMapsActivity() {
        try {

            LocationEngine.ClearLocation();

            MapsActivity.SetRouteRecorder(null);
            MapsActivity.SettedRoute = null;
            MapsActivity.AltitudeNeeded = true;
            Intent showMapIntent = new Intent(getBaseContext(), MapsActivity.class);
            startActivityForResult(showMapIntent, MAPS_ACTIVITY);
        } catch (Exception ex) {
            Log.e("ShowMapsActivity Error: ", ex);
        }
    }

    private void ShowManualActivity() {
        try {
            LocationEngine.ClearLocation();

            SetLocationManualActivity.Location = null;
            Intent showManualIntent = new Intent(getBaseContext(),
                    SetLocationManualActivity.class);
            startActivityForResult(showManualIntent, MANUAL_ACTIVITY);
        } catch (Exception ex) {
            Log.e("ShowManualActivity Error: ", ex);
        }
    }

    private void OnLocationCommited() {
        try {

            //clear visible summits
            //ArEngine.onDestroy();

            //Launches the viewer
            //Log.e(Consts.LOG_TAG, "ShowViewerActivity...");
            //Intent showViewerIntent = new Intent(getBaseContext(),
            //        GoSummitActivity.class);
            //startActivity(showViewerIntent);
            SettedLocation = LocationEngine.Location;
            LocationEngine.ClearLocation();
            finish();

        } catch (Exception ex) {
            Log.e("onLocationCommitted Error: ", ex);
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
            Log.e("LoadSettings Error: ", ex);
        }
    }

    @Override
    public void onPause() {
        try {
            if (adView != null)
                adView.pause();
            super.onPause();
        } catch (Exception ex) {
            Log.e("Error on onPause, err: ", ex);
        }
    }

    @Override
    public void onDestroy() {
        if (adView != null)
            adView.destroy();

        super.onDestroy();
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

    static class LocationCommitedHandler extends Handler {
        private final WeakReference<SetLocationActivity> mThis;

        LocationCommitedHandler(SetLocationActivity _this) {
            mThis = new WeakReference<>(_this);
        }

        @Override
        public void handleMessage(Message msg) {
            SetLocationActivity _this = mThis.get();
            if (_this != null) {
                if (msg.what == LocationEngine.LOCATION_SUCCESS) {
                    _this.OnLocationCommited();
                }
            }
        }
    }
}

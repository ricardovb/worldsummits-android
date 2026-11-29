package worldsummits.ramLabs.namespace;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.drawable.AnimationDrawable;
import android.location.Location;
import android.os.Bundle;
import android.os.Handler;
import android.os.Message;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.AdSize;
import com.google.android.gms.ads.AdView;

import java.lang.ref.WeakReference;

import ramLabs.namespace.common.engines.ExpansionsManager;
import ramLabs.namespace.common.engines.GpsEngine;
import ramLabs.namespace.common.util.ExceptionHandler;
import worldsummits.ramLabs.namespace.mvp.views.activities.BaseActivity;

//import android.util.Log;

public class SetLocationGPSActivity extends BaseActivity {

    //private static final String TAG = "CimasEspana";

    private static SetLocationGPSActivity _me;

    public static Location Location;
    public static boolean AltitudeSetted;
    public static boolean LocationCommited;
    public static boolean UseLastKnowLocation;
    public static boolean KeepAlive = true;

    private GpsEngineHandler handler;

    private AnimationDrawable yourAnimation;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Thread.setDefaultUncaughtExceptionHandler(new ExceptionHandler(this));

        setContentView(R.layout.setlocation_gps_activity);

        _me = this;

        final ImageView imageView = (ImageView) findViewById(R.id.blankImageView);

        imageView.setBackgroundResource(R.drawable.getting_position);
        yourAnimation = (AnimationDrawable) imageView.getBackground();
        imageView.post(new Runnable() {
            public void run() {
                yourAnimation.start();
            }
        });

        CreateAds();
    }

    @Override
    public void onResume() {
        try {
            super.onResume();

            handler = new GpsEngineHandler(this);

            SetLocationGPSActivity.LocationCommited = false;
            SetLocationGPSActivity.Location = null;

//	   		  Log.i(TAG, "SetLocationGPSActivity RESUMED.");

            GpsEngine.GetInstance(this, handler).ConnectHandler(this, handler);
            GpsEngine.GetInstance(this, handler).EnableGPS(true, SetLocationGPSActivity.UseLastKnowLocation, false);

            ShowGpsStarted();

            if (adView != null)
                adView.resume();
        } catch (Exception ex) {
//	   		  Log.e(TAG, "Error on onResume, err: " + ex.getMessage());
        }
    }

    @Override
    public void onPause() {
        try {
            if (adView != null)
                adView.pause();

            super.onPause();

//	   		  Log.i(TAG, "SetLocationGPSActivity PAUSED.");

            if (!SetLocationGPSActivity.LocationCommited) {
//	   			  Log.i(TAG, "SetLocationGPSActivity: No location commited, disabling GPS.");
                GpsEngine.GetInstance(this, handler).DisableGPS();
            }

            handler = null;

            System.gc();
        } catch (Exception ex) {
//	   		  Log.e(TAG, "Error on onStop, err: " + ex.getMessage());
        }
    }

    private void ShowGpsStarted() {
        ((TextView) findViewById(R.id.textViewMsg)).setText(getString(R.string.app_main_location_get));
    }

    private void ShowGpsProviderDisabledDialog() {
        new AlertDialog.Builder(this)
                .setIcon(R.drawable.icon)
                .setTitle(getString(R.string.app_name))
                .setMessage(getString(R.string.app_main_gps_disabled))
                .setPositiveButton(getString(R.string.app_main_location_btnsettings), new DialogInterface.OnClickListener() {

                    public void onClick(DialogInterface dialog, int id) {
                        ShowLocationSettings();
                    }

                })
                .setNegativeButton(getString(R.string.disclaimer_activity_btncontinue), new DialogInterface.OnClickListener() {

                    public void onClick(DialogInterface dialog, int id) {
                        GpsEngine.GetInstance(SetLocationGPSActivity._me, handler).EnableGPS(false, SetLocationGPSActivity.UseLastKnowLocation, false);
                    }

                })
                .show();
    }

    private void ShowProviderDisabledDialog() {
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
                        finish();
                    }

                })
                .show();
    }

    private void ShowLocationErrorDialog() {
        new AlertDialog.Builder(this)
                .setIcon(R.drawable.icon)
                .setTitle(getString(R.string.app_name))
                .setMessage(getString(R.string.app_main_location_error))
                .setPositiveButton(getString(R.string.app_main_location_btntryget), new DialogInterface.OnClickListener() {

                    public void onClick(DialogInterface dialog, int id) {
                        GpsEngine.GetInstance(SetLocationGPSActivity._me, handler).EnableGPS(true, SetLocationGPSActivity.UseLastKnowLocation, false);
                    }

                })
                .setNegativeButton(getString(R.string.back), new DialogInterface.OnClickListener() {

                    public void onClick(DialogInterface dialog, int id) {
                        finish();
                    }

                })
                .show();
    }

    private void ShowLocationSettings() {
        /* bring up the GPS settings */
        Intent intent = new Intent(
                android.provider.Settings.ACTION_LOCATION_SOURCE_SETTINGS);
        startActivityForResult(intent, 0);
    }

    private void ShowLocationNotAvaliable() {
        Toast.makeText(this, getString(R.string.app_main_location_notavaliable), Toast.LENGTH_LONG).show();
    }

    private void ShowRestingTime()//Changed 3.1
    {
        ((TextView) findViewById(R.id.textViewMsg)).setText(getString(R.string.app_main_location_get) + " - " + GpsEngine.RestingSecs + "s");
    }

    private void CommitLocation() {
        if (GpsEngine.Location != null) {
            try {
//	    		Log.i(TAG, "commitLocation new location commited.. , acc: " + GpsEngine.Location.getAccuracy());

                Location = GpsEngine.Location;
                AltitudeSetted = GpsEngine.AltitudeSetted;

                if (!KeepAlive)
                    GpsEngine.GetInstance(SetLocationGPSActivity._me, handler).DisableGPS();
                else if (!SetLocationGPSActivity.LocationCommited)
                    Toast.makeText(this, getString(R.string.app_main_msg_preparing_view), Toast.LENGTH_LONG).show();

                SetLocationGPSActivity.LocationCommited = true;

                finish();
            } catch (Exception ex) {
//				Log.e(TAG, "Error on commitLocation,  " + ex.getMessage());
            }
        }
//	      else
//	      	Log.i(TAG, "commitLocation: location is null");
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

    static class GpsEngineHandler extends Handler {
        private final WeakReference<SetLocationGPSActivity> mThis;

        GpsEngineHandler(SetLocationGPSActivity _this) {
            mThis = new WeakReference<>(_this);
        }

        @Override
        public void handleMessage(Message msg) {
            SetLocationGPSActivity _this = mThis.get();
            if (_this != null) {
                if (msg.what == 0) {
                    //Location services started
                    _this.ShowGpsStarted();
                } else if (msg.what == 1) {
                    //Gps Location recived
                    _this.CommitLocation();
                } else if (msg.what == -1) {
                    //Can't get location from location services
                    _this.ShowLocationErrorDialog();
                } else if (msg.what == -2) {
                    //Gps Location services disabled
                    _this.ShowGpsProviderDisabledDialog();
                } else if (msg.what == -3) {
                    //Location services disabled
                    _this.ShowProviderDisabledDialog();
                } else if (msg.what == -4) {
                    //Gps Location services disabled, can't continue
                    _this.ShowLocationSettings();
                } else if (msg.what == -5) {
                    _this.ShowLocationNotAvaliable();
                } else if (msg.what == -6) {
                    _this.ShowRestingTime();//Changed 3.1
                }

            }
        }
    }
}

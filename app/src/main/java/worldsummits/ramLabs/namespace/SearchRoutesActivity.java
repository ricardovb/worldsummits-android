package worldsummits.ramLabs.namespace;

import android.app.Dialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Color;
import android.location.Location;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.View;
import android.view.View.OnClickListener;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import ramLabs.namespace.common.engines.LocationEngine;
import ramLabs.namespace.common.entities.Route;
import ramLabs.namespace.common.helpers.InternetConnectionHelper;
import ramLabs.namespace.common.util.Metrics;
import ramLabs.namespace.common.util.UITools;

//import android.util.Log;

public class SearchRoutesActivity extends WebActivity {

    private static final int MAPS_ACTIVITY = 5;
    private static final int AUTO_ACTIVITY = 8;

    public static Route SelectedRoute;
    public static Location SettedLocation;

    private String Url = "";

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        this.AvoidResumeAndStop = true;
    }

    @Override
    public void loadUrl() {
        webView.loadUrl(Url);
    }

    @Override
    public void onResume() {
        super.onResume();
        try {

            if (!InternetConnectionHelper.isConnectedToInternet(this)) {
                PageCantLoad();
            } else {
                if (SelectedRoute == null) {
                    if (!WaitingForActivity) {
                        if (SettedLocation == null)
                            ShowChooseSearchLocationDialog();
                        else {
                            Url = Consts.NAMESPACE + getString(R.string.app_routes_url) + "&latitude=" + SettedLocation.getLatitude() + "&Longitude=" + SettedLocation.getLongitude();
                            initUI();
                        }

                    }
                } else {
                    Url = Consts.NAMESPACE + getString(R.string.app_route_url, Metrics.PrepareForUrl(SelectedRoute.Name), Metrics.PrepareForUrl(SelectedRoute.Id));
                    initUI();
                }
            }

            WaitingForActivity = false;

        } catch (Exception ex) {
//			Log.e(Consts.LOG_TAG, "Error on onResume, err: " + ex.getMessage());
        }
    }

    private void ShowChooseSearchLocationDialog() {
        final Dialog dialog = new Dialog(this);
        dialog.setTitle(getString(R.string.app_name));
        dialog.setCanceledOnTouchOutside(false);

        LinearLayout ll = new LinearLayout(this);
        ll.setOrientation(LinearLayout.VERTICAL);

        TextView tv = new TextView(this);
        tv.setText(getString(R.string.search_routes_msg));
        tv.setTextColor(Color.LTGRAY);
        tv.setPadding(4, 0, 4, 10);
        ll.addView(tv);

        Button b1 = new Button(this);
        b1.setText(getString(R.string.search_routes_usegps));
        b1.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                UITools.DismissDialog(dialog);
                ShowAutoActivity(true);
            }
        });
        ll.addView(b1);

        Button b2 = new Button(this);
        b2.setText(getString(R.string.main_activity_set_google));
        b2.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                UITools.DismissDialog(dialog);
                ShowMapsActivity();
            }
        });
        ll.addView(b2);

        Button b3 = new Button(this);
        b3.setText(getString(R.string.search_routes_searchname));
        b3.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                UITools.DismissDialog(dialog);
                Url = Consts.NAMESPACE + getString(R.string.app_routes_url);
                initUI();
            }
        });
        ll.addView(b3);

        dialog.setOnKeyListener(new Dialog.OnKeyListener() {
            public boolean onKey(DialogInterface arg0, int keyCode,
                                 KeyEvent event) {
                if (keyCode == KeyEvent.KEYCODE_BACK) {
                    UITools.DismissDialog(arg0);
                    finish();
                }
                return true;
            }
        });

        // Showing Alert Message
        dialog.setContentView(ll);
        dialog.show();
    }

    private void ShowAutoActivity(boolean useLastKnowLocation) {
        try {
            WaitingForActivity = true;
            SetLocationGPSActivity.KeepAlive = false;
            SetLocationGPSActivity.UseLastKnowLocation = useLastKnowLocation;
            Intent showAutoIntent = new Intent(getBaseContext(),
                    SetLocationGPSActivity.class);
            startActivityForResult(showAutoIntent, AUTO_ACTIVITY);
        } catch (Exception ex) {
            //Log.e(TAG, "ShowAutoActivity Error: " + ex.getMessage());
        }
    }

    private void ShowMapsActivity() {
        try {
            WaitingForActivity = true;
            LocationEngine.ClearLocation();

            MapsActivity.SetRouteRecorder(null);
            MapsActivity.SettedRoute = null;
            MapsActivity.AltitudeNeeded = false;
            Intent showMapIntent = new Intent(getBaseContext(), MapsActivity.class);
            startActivityForResult(showMapIntent, MAPS_ACTIVITY);
        } catch (Exception ex) {
            //Log.e(TAG, "ShowMapsActivity Error: " + ex.getMessage());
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

                    if (SetLocationGPSActivity.Location != null)
                        Url = Consts.NAMESPACE + getString(R.string.app_routes_url) + "&Latitude=" + SetLocationGPSActivity.Location.getLatitude() + "&Longitude=" + SetLocationGPSActivity.Location.getLongitude();
                    else
                        Url = Consts.NAMESPACE + getString(R.string.app_routes_url);

                    initUI();
                    SetLocationGPSActivity.KeepAlive = true;
                    System.gc();

                    break;

                case MAPS_ACTIVITY:

                    if (MapsActivity.SettedLocation != null)
                        Url = Consts.NAMESPACE + getString(R.string.app_routes_url) + "&Latitude=" + MapsActivity.SettedLocation.getLatitude() + "&Longitude=" + MapsActivity.SettedLocation.getLongitude();
                    else
                        Url = Consts.NAMESPACE + getString(R.string.app_routes_url);

                    initUI();

                    MapsActivity.SettedLocation = null;
                    System.gc();

                    break;
            }
        } catch (Exception ex) {
//			Log.e(Consts.LOG_TAG, "Error on OnActivityResult,  " + ex.getMessage());
        }
    }
}

package worldsummits.ramLabs.namespace;

import android.app.AlertDialog;
import android.app.Dialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.PixelFormat;
import android.location.Location;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Message;
import android.preference.PreferenceManager;
import androidx.appcompat.widget.LinearLayoutCompat;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.Menu;
import android.view.MotionEvent;
import android.view.View;
import android.view.View.OnClickListener;
import android.view.View.OnTouchListener;
import android.view.Window;
import android.view.inputmethod.EditorInfo;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.TextView.OnEditorActionListener;
import android.widget.Toast;

import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.AdSize;
import com.google.android.gms.ads.AdView;

import java.lang.ref.WeakReference;
import java.util.Calendar;

import ramLabs.namespace.common.arEngine.ArEngine;
import ramLabs.namespace.common.arEngine.entities.ArPointOfInterest;
import ramLabs.namespace.common.arEngine.orientation.Orientation;
import ramLabs.namespace.common.arEngine.orientation.OrientationEngine;
import ramLabs.namespace.common.camera.Preview;
import ramLabs.namespace.common.camera.ScreenShooter;
import ramLabs.namespace.common.engines.AscendedPoisManager;
import ramLabs.namespace.common.engines.ExpansionsManager;
import ramLabs.namespace.common.engines.GpsEngine;
import ramLabs.namespace.common.engines.LocationEngine;
import ramLabs.namespace.common.engines.RouteRecorder;
import ramLabs.namespace.common.engines.location.PointOfInterestMgr;
import ramLabs.namespace.common.entities.Ascent;
import ramLabs.namespace.common.entities.PointOfInterest;
import ramLabs.namespace.common.util.LocationTools;
import ramLabs.namespace.common.util.Log;
import ramLabs.namespace.common.util.Metrics;
import ramLabs.namespace.common.util.UITools;
import ramLabs.namespace.common.views.CompassView;
import ramLabs.namespace.common.views.CustomPanelView;
import worldsummits.ramLabs.namespace.services.gps_service.GpsService;

public class GoSummitActivity extends ArActivity {

    private static final int WAITING_ACTIVITY = 2;
    private static final int PHOTO_ACTIVITY = 4;
    private static final int SUGGEST_ACTIVITY = 5;


    private CustomPanelView customPanelView;
    private CompassView compassView;

    private boolean _lookingForBetterLocation = false;
    private boolean isWaitingFromActivity = false;

    private static boolean suggestionShowed = false;
    private static boolean _showConfirmAscentShowed = false;

    //Settings properties
    private static double DistanceOfView = 50;

    private long startMillis = 0;

    private GpsImproverHandler gpsHandler;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        try {
            super.onCreate(savedInstanceState);

            customPanelView = new CustomPanelView(this);
            ((LinearLayout) findViewById(R.id.linearLayout3)).addView(customPanelView);

            customPanelView.setOnTouchListener(onTouchListener);

            compassView = new CompassView(this);
            ((LinearLayout) findViewById(R.id.linearLayout4)).addView(compassView);

            // It talks from itself, please refer to android developer documentation.
            getWindow().setFormat(PixelFormat.RGB_565);//RGBA_8888 -> 10 ms, 12 ms , RGB_565 -> 8ms, 10 ms

            CreateAds();
        } catch (Exception ex) {
            Log.e("GoSummitActivity onCreate Error: ", ex);
        }
    }

    private final OnTouchListener onTouchListener = new OnTouchListener() {

        public boolean onTouch(View v, MotionEvent event) {
            try {
                float _touchedX = event.getX();
                float _touchedY = event.getY();

                //Log.i(TAG, "OnTouchListener touched.... Action: " + event.getAction());

                if (event.getAction() == 1) {
                    customPanelView.setClickedPoint(_touchedX, _touchedY);

                    if (_isSystemReady) {
                        int buttonSize = (Metrics.Width / Metrics.ButtonControlSize);
                        if (OrientationEngine.GetInstance().IsOnManualAdjust()) {

                            if (_touchedY < buttonSize) {
                                if (_touchedX < buttonSize) {
                                    RotateScreen();
                                    return false;
                                } else if (_touchedX > (Metrics.Width - buttonSize)) {
                                    ResetAdjust();
                                    return false;
                                } else if ((_touchedX > (Metrics.Width - (buttonSize * 2))) && Preview.IsCameraReady) {
                                    CancelAdjust();
                                    return false;
                                } else if ((_touchedX > (Metrics.Width - (buttonSize * 3)))) {
                                    SaveAdjust();
                                    return false;
                                }
                            }

                            if (Math.sqrt(((Metrics.CenterX - _touchedX) * (Metrics.CenterX - _touchedX)) + ((Metrics.CenterY - _touchedY) * (Metrics.CenterY - _touchedY))) < (buttonSize * 2.6f)) {
                                if (Metrics.CenterX - buttonSize > _touchedX)
                                    OrientationEngine.GetInstance().ManualAdjust(1, 0);
                                else if (Metrics.CenterX + buttonSize < _touchedX)
                                    OrientationEngine.GetInstance().ManualAdjust(-1, 0);

                                if (Metrics.CenterY - buttonSize > _touchedY)
                                    OrientationEngine.GetInstance().ManualAdjust(0, 1);
                                else if (Metrics.CenterY + buttonSize < _touchedY)
                                    OrientationEngine.GetInstance().ManualAdjust(0, -1);
                            } else if (Math.abs(Metrics.CenterY - _touchedY) < Metrics.Height / 6f) {
                                if (_touchedX < Metrics.CenterX) {
                                    //Vertical angle
                                    if (_touchedX < Metrics.Width / 8f) {
                                        Metrics.VCameraAngle++;
                                        if (Metrics.VCameraAngle > 160)
                                            Metrics.VCameraAngle = 160;
                                    } else {
                                        Metrics.VCameraAngle--;
                                        if (Metrics.VCameraAngle < 30)
                                            Metrics.VCameraAngle = 30;
                                    }
                                } else {
                                    //Horizontal angle
                                    if (_touchedY < Metrics.Height * 0.52f) {
                                        Metrics.HCameraAngle++;
                                        if (Metrics.HCameraAngle > 160)
                                            Metrics.HCameraAngle = 160;
                                    } else {
                                        Metrics.HCameraAngle--;
                                        if (Metrics.HCameraAngle < 30)
                                            Metrics.HCameraAngle = 30;
                                    }
                                }
                            }

                        } else {

                            if (_touchedY < buttonSize) {
                                if (_touchedX > (Metrics.Width - buttonSize)) {
                                    //Log.i(TAG, "OnTouchListener Menu Clicked");
                                    ShowMenuDialog();
                                    return false;
                                } else if ((_touchedX > (Metrics.Width - (buttonSize * 2))) && Preview.IsCameraReady) {
                                    //Log.i(TAG, "OnTouchListener Photo Clicked");
                                    ScreenShooter.DoScreenShoot(preview, new PhotoHandler(GoSummitActivity.this), ArEngine.getAllSummits(), ArEngine.TargetedRoutes, ArEngine.Floor, getResources());
                                    return false;
                                } else if ((_touchedX > (Metrics.Width - (buttonSize * 3)))) {
                                    ShowAdjust();
                                    return false;
                                }
                            } else if (_touchedX < buttonSize) {
                                if ((_touchedY > (float) (Metrics.Width / (Metrics.ButtonControlSize / 1.5)))
                                        && (_touchedY < ((float) (Metrics.Width / (Metrics.ButtonControlSize / 1.5)) + buttonSize))) {
                                    ShowPoiListActivity();
                                    return false;
                                }

                                if ((_touchedY > (float) (Metrics.Width / (Metrics.ButtonControlSize / 2.5)))
                                        && (_touchedY < ((float) (Metrics.Width / (Metrics.ButtonControlSize / 2.5)) + buttonSize))) {
                                    ShowSearchDialog();
                                    return false;
                                }

                                if (_touchedY > (Metrics.Height - buttonSize)) {
                                    ShowMapsActivity();
                                    return false;
                                }
                            } else if (_touchedX > (Metrics.Width - (buttonSize * 1.5))) {
                                if (_touchedY > (Metrics.Height - (Metrics.Width / Metrics.ZoomControlSize))) {
                                    if (!Metrics.IsZoomClicked) {
                                        SetCameraZoom(Metrics.MaxZoom / 2);
                                        return false;
                                    } else {
                                        SetCameraZoom(1);
                                        //Log.i(TAG, "OnTouchListener ZoomClicked False");
                                        return false;
                                    }
                                }
                            } else {

                                double minLookDistance = 50 * Metrics.Density;
                                double lookDist;
                                String clickedPointId = "";

                                if (ArEngine.overPoint != null) {
                                    final float centerX = (float) compassView.getWidth() / 2;
                                    final float centerY = (float) ((compassView.getHeight() * 1.5) - (Math.sin((float) Math.toRadians(compassView._heading)) * (compassView.getHeight() / 2)));

                                    if (Math.sqrt(((centerX - _touchedX) * (centerX - _touchedX)) + ((centerY - _touchedY) * (centerY - _touchedY))) < (float) (Metrics.Height / 2)) {
                                        ShowPointInfo(PointOfInterestMgr.GetInstance().GetPointOfInterest(ArEngine.overPoint.Id));
                                        return false;
                                    }
                                }

                                for (ArPointOfInterest poi : ArEngine.getAllSummits()) {
                                    lookDist = Math.sqrt(((poi.drawX - _touchedX) * (poi.drawX - _touchedX)) + ((poi.drawY - _touchedY) * (poi.drawY - _touchedY)));
                                    if (lookDist < minLookDistance) {
                                        clickedPointId = poi.Id;
                                        minLookDistance = lookDist;
                                    }
                                }

                                if (!clickedPointId.isEmpty()) {
                                    ShowPointInfo(PointOfInterestMgr.GetInstance().GetPointOfInterest(clickedPointId));
                                    return false;
                                }

                            }
                        }
                    }
                } else if (event.getAction() == 2) {
                    int size = (Metrics.Width / Metrics.ZoomControlSize);
                    if (_touchedX > (Metrics.Width - size) && Metrics.IsZoomClicked) {
                        final int topY = (int) (Metrics.Height - (size * 3.3f));
                        if ((_touchedY > topY) && (_touchedY < (Metrics.Height - size)) && Metrics.IsZoomClicked) {
                            SetCameraZoom(Metrics.CropValue((int) ((((size * 2.3f) - (_touchedY - topY)) / topY) * Metrics.MaxZoom), 2, Metrics.MaxZoom));
                            return true;
                        }
                    }
                }
            } catch (ArrayIndexOutOfBoundsException ex) {
                Log.e("OnTouchListener ArrayIndexOutOfBoundsException Error: ", ex);
            } catch (Exception ex) {
                Log.e("OnTouchListener Error: ", ex);
            }

            return true;
        }
    };

    private void SetCameraZoom(int newZoom) {
        if (Metrics.Zoom != newZoom) {
            if (newZoom < 2) {
                Metrics.IsZoomClicked = false;
                Metrics.Zoom = 1;
            } else {
                Metrics.IsZoomClicked = true;
                Metrics.Zoom = newZoom;
            }

            if (preview != null) {
                Metrics.ZoomRatio = (float) preview.setZoom(Metrics.Zoom) / 100;
            }
            customPanelView.invalidate();
            //Log.i(TAG, "OnTouchListener Zoom: " + GoSummitActivity.Zoom + " ZoomRatio: " + GoSummitActivity.ZoomRatio);
        }
    }

    private void ShowSearchDialog() {

        final Dialog dialog = new Dialog(this, R.style.SearchDialog);
        dialog.setCanceledOnTouchOutside(false);
        dialog.setTitle(getString(R.string.app_searchsummit));

        LinearLayout ll = new LinearLayout(this);
        ll.setOrientation(LinearLayout.VERTICAL);

        ArrayAdapter<String> adapter = new ArrayAdapter<>(getBaseContext(), android.R.layout.simple_dropdown_item_1line, ArEngine.GetPointNames());

        final AutoCompleteTextView atv = new AutoCompleteTextView(this);
        atv.setThreshold(3);
        atv.setText("");
        atv.setAdapter(adapter);

        atv.setOnEditorActionListener(new OnEditorActionListener() {
            public boolean onEditorAction(TextView v, int actionId, KeyEvent event) {
                if ((actionId == EditorInfo.IME_ACTION_GO)
                        //|| (actionId == EditorInfo.IME_ACTION_DONE)
                        || (actionId == EditorInfo.IME_ACTION_SEARCH)
                        || (actionId == EditorInfo.IME_ACTION_NEXT)
                        || (actionId == EditorInfo.IME_ACTION_SEND)) {
                    dialog.dismiss();
                    ArEngine.SetSelectedPointOfInterest(atv.getText().toString());
                    return true;
                }
                return false;
            }
        });

        atv.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> adapterView, View view, int position, long l) {
                dialog.dismiss();
                ArEngine.SetSelectedPointOfInterest(adapter.getItem(position).toString());
            }
        });

        ll.addView(atv);

        Button b1 = new Button(this);
        b1.setText(getString(R.string.back));
        b1.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                dialog.dismiss();
                ArEngine.SetSelectedPointOfInterest("");
            }
        });
        ll.addView(b1);

        dialog.setOnKeyListener(new Dialog.OnKeyListener() {
            public boolean onKey(DialogInterface arg0, int keyCode,
                                 KeyEvent event) {
                if (keyCode == KeyEvent.KEYCODE_BACK) {
                    dialog.dismiss();
                    ArEngine.SetSelectedPointOfInterest("");
                }
                return true;
            }
        });

        dialog.setContentView(ll);
        dialog.show();

    }

    private void ShowLocation() {
        try {
            isWaitingFromActivity = true;

            Intent myLocationActivity = new Intent(getBaseContext(), MyLocationActivity.class);
            startActivityForResult(myLocationActivity, WAITING_ACTIVITY);

        } catch (Exception ex) {
            Log.e("Error on ShowLocation,  ", ex);
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent intent) {
        try {
            super.onActivityResult(requestCode, resultCode, intent);

            //Log.i(TAG, "Activity Result, requestCode: " + requestCode + ", resultCode: " + resultCode);

            switch (requestCode) {

                case PHOTO_ACTIVITY:
                    ShowSharePhoto();
                    break;

                case SUGGEST_ACTIVITY:
                    if (SuggestPoiActivity.SuggestedPoi != null) {
                        reloadVisiblePois();
                    }
                    break;

            }
        } catch (Exception ex) {
            Log.e("Error on OnActivityResult,  ", ex);
        }
    }

    private void ShowSuggestSummit() {
        try {
            isWaitingFromActivity = true;

            SuggestPoiActivity.AutoPublish = true;
            SuggestPoiActivity.location = LocationEngine.Location;
            Intent suggestSummIntent = new Intent(getBaseContext(), SuggestPoiActivity.class);
            startActivityForResult(suggestSummIntent, SUGGEST_ACTIVITY);
        } catch (Exception ex) {
            //Log.e(TAG, "Error on ShowSuggestSummit,  " + ex.getMessage());
        }
    }

    private void setIsOnCalibrateMode(boolean state) {
        OrientationEngine.IsOnCalibrateMode = state;
        if (customPanelView != null) {
            customPanelView.invalidate();
        }
        ArEngine.RefreshView();
    }

    private void ShowAdjust() {
        try {
            if (!CalibrateDialogShowed) {
                setIsOnCalibrateMode(true);
                ShowCalibrateDialog();
            } else {
                Toast.makeText(this, getString(R.string.main_activity_adjuststart), Toast.LENGTH_LONG).show();
                OrientationEngine.GetInstance().StartManualAdjust();
                customPanelView.SetShowAdjust(true);
            }
        } catch (Exception ex) {
            //Log.e(TAG, "Error on ShowAdjust,  " + ex.getMessage());
        }
    }

    private void SaveAdjust() {
        try {
            Toast.makeText(this, getString(R.string.main_activity_adjustsaved), Toast.LENGTH_LONG).show();
            OrientationEngine.GetInstance().SaveManualAdjust();
            customPanelView.SetAdjustSetted(true);
            customPanelView.SetShowAdjust(false);

            Metrics.CameraAnglesSetted = true;
            SaveCameraMetrics();
        } catch (Exception ex) {
            //Log.e(TAG, "Error on CancelAdjust,  " + ex.getMessage());
        }
    }

    private void CancelAdjust() {
        try {
            OrientationEngine.GetInstance().CancelManualAdjust();
            Metrics.SettedScreenOrientation = 0;
            customPanelView.SetShowAdjust(false);
        } catch (Exception ex) {
            //Log.e(TAG, "Error on CancelAdjust,  " + ex.getMessage());
        }
    }

    private void ResetAdjust() {
        try {
            Toast.makeText(this, getString(R.string.main_activity_adjustreset), Toast.LENGTH_LONG).show();
            OrientationEngine.GetInstance().ResetManualAdjust();
            customPanelView.SetAdjustSetted(false);
            customPanelView.SetShowAdjust(false);

            Metrics.CameraAnglesSetted = false;
            Metrics.HCameraAngle = 0;
            Metrics.VCameraAngle = 0;
            Metrics.SettedScreenOrientation = 0;
            SaveCameraMetrics();

            Metrics.HCameraAngle = 50;
            Metrics.VCameraAngle = 40;
        } catch (Exception ex) {
            //Log.e(TAG, "Error on CancelAdjust,  " + ex.getMessage());
        }
    }

    private void RotateScreen() {
        Metrics.SettedScreenOrientation = (Metrics.SettedScreenOrientation + 90) % 360;
    }

    private void SaveCameraMetrics() {
        SharedPreferences sharedPrefs = PreferenceManager.getDefaultSharedPreferences(getApplicationContext());
        SharedPreferences.Editor editor = sharedPrefs.edit();

        editor.putBoolean("cameraAnglesSetted", Metrics.CameraAnglesSetted);
        editor.putString("hCameraAngle", ((Float) Metrics.HCameraAngle).toString());
        editor.putString("vCameraAngle", ((Float) Metrics.VCameraAngle).toString());
        editor.putInt("settedScreenOrientation", Metrics.SettedScreenOrientation);

        editor.apply();
    }

    @Override
    public boolean onPrepareOptionsMenu(Menu menu) {
        ShowMenuDialog();
        return true;
    }

    private void ShowMenuDialog() {
        final Dialog dialog = new Dialog(this);

        final int padding = (int) (12 * Metrics.Density);

        LinearLayoutCompat ll = new LinearLayoutCompat(this);
        ll.setOrientation(LinearLayoutCompat.VERTICAL);
        ll.setHorizontalGravity(Gravity.CENTER_HORIZONTAL);
        ll.setVerticalGravity(Gravity.CENTER_VERTICAL);
        ll.setBackgroundResource(R.drawable.button_dark_alpha);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayoutCompat.LayoutParams.WRAP_CONTENT,
                LinearLayoutCompat.LayoutParams.WRAP_CONTENT
        );
        ll.setLayoutParams(lp);
        ll.setPadding(padding, padding, padding, padding);

        Button b2 = new Button(this);
        b2.setText(getString(R.string.menu_suggest_summit));
        b2.setBackgroundResource(R.drawable.button_round_white_alpha);
        b2.setPadding(padding, padding, padding, padding);
        b2.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                UITools.DismissDialog(dialog);
                ShowSuggestSummit();
            }
        });
        ll.addView(b2);

        Button b3 = new Button(this);
        b3.setText(getString(R.string.menu_location));
        b3.setBackgroundResource(R.drawable.button_round_white_alpha);
        b3.setPadding(padding, padding, padding, padding);
        b3.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                UITools.DismissDialog(dialog);
                ShowLocation();
            }
        });
        ll.addView(b3);

        Button b4 = new Button(this);
        b4.setText(getString(R.string.menu_adjust));
        b4.setBackgroundResource(R.drawable.button_round_white_alpha);
        b4.setPadding(padding, padding, padding, padding);
        b4.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                UITools.DismissDialog(dialog);
                ShowAdjust();
            }
        });
        ll.addView(b4);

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
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(ll);
        dialog.show();
    }

    @Override
    protected void GetViewReady() {

        if (ArEngine.LayerDrawer == null) {
            customPanelView.SetText(getString(R.string.app_main_msg_preparing_view));
        }

        super.GetViewReady();

        if (LocationEngine.IsGpsLocation) {
            LookForBetterLocations();
        }

        _showConfirmAscentShowed = false;

        CreateAds();
    }

    @Override
    protected void onCameraReady() {
        super.onCameraReady();

        if (customPanelView != null) {
            customPanelView.SetCameraReady(Preview.IsCameraReady);
        }
    }

    @Override
    protected Location getCurrentLocation() {
        return LocationEngine.Location;
    }

    private void LookForBetterLocations() {
        if (!_lookingForBetterLocation) {
            _lookingForBetterLocation = true;

            if (!GpsService.IsRunning) {
//				  Log.i("Looking for better locations... Connect to GpsEngine..");	

                if (gpsHandler == null) {
                    gpsHandler = new GpsImproverHandler(this);
                }

                GpsEngine.GetInstance(this, gpsHandler).ConnectHandler(this, gpsHandler);

                if (!GpsEngine.IsEnabled) {
                    GpsEngine.GetInstance(this, gpsHandler).EnableGPS(false, false, true);
                }

                GpsEngine.MustKeepAlive = true;
            } else {
//				  Log.i("Looking for better locations... Connect to WsApiHandler..");

                RouteRecorder.GetInstance().ConnectHandler(new WsApiHandler(this));
            }
        }
    }

    private void ShowMapsActivity() {
        try {
            isWaitingFromActivity = true;

            MapsActivity.SetRouteRecorder(null);
            MapsActivity.SettedRoute = null;

            Intent showMapIntent = new Intent(getBaseContext(), MapsActivity.class);
            startActivityForResult(showMapIntent, WAITING_ACTIVITY);
        } catch (Exception ex) {
            //Log.e(TAG, "ShowMapsActivity Error: " + ex.getMessage());
        }
    }

    private void ShowPoiListActivity() {
        try {
            isWaitingFromActivity = true;

            Intent poiListIntent = new Intent(getBaseContext(), PoiListActivity.class);
            startActivityForResult(poiListIntent, WAITING_ACTIVITY);
        } catch (Exception ex) {
            //Log.e(TAG, "ShowPoiListActivity Error: " + ex.getMessage());
        }
    }

    private void ShowPointInfo(PointOfInterest poi) {
        try {
            isWaitingFromActivity = true;

            Toast.makeText(this, getString(R.string.app_main_msg_showing_poi_info), Toast.LENGTH_LONG).show();

            PointInfoActivity.PoiToShow = poi;
            Intent pointInfoIntent = new Intent(getBaseContext(), PointInfoActivity.class);
            startActivityForResult(pointInfoIntent, WAITING_ACTIVITY);
        } catch (Exception ex) {
            //Log.e(TAG, "Error on ShowPointInfo,  " + ex.getMessage());
        }
    }

    private void ShowConfirmAscent() {
        if (!_showConfirmAscentShowed){
            _showConfirmAscentShowed = true;

            final Ascent currentAscent = new Ascent(java.util.UUID.randomUUID().toString(),
                    ArEngine.overPoint.Id,
                    ArEngine.overPoint.Name,
                    Calendar.getInstance().getTimeInMillis());

            if (AscendedPoisManager.GetInstance().AddPendingAscent(currentAscent)) {
                new AlertDialog.Builder(this)
                        .setIcon(R.drawable.icon)
                        .setTitle(getString(R.string.confirm_ascent_title))
                        .setMessage(getString(R.string.confirm_ascent_msg, ArEngine.overPoint.Name))
                        .setPositiveButton(getString(android.R.string.yes), new DialogInterface.OnClickListener() {
                            public void onClick(DialogInterface dialog, int id) {
                                dialog.dismiss();
                                ShowRegisterAscent(currentAscent); //Changed: 3.1
                            }
                        })
                        .setNegativeButton(getString(android.R.string.no), new DialogInterface.OnClickListener() {
                            public void onClick(DialogInterface dialog, int id) {
                                dialog.dismiss();
                            }
                        })
                        .show();
            }
        }
    }

    private void ShowRegisterAscent(Ascent ascent)
    {
        try {
            isWaitingFromActivity = true;

            Toast.makeText(this, getString(R.string.app_main_msg_showing_registerascent), Toast.LENGTH_LONG).show();

            RegisterAscentActivity.currentAscent = ascent;

            Intent registerAscentActivity = new Intent(getBaseContext(), RegisterAscentActivity.class);
            startActivityForResult(registerAscentActivity, WAITING_ACTIVITY);

        } catch (Exception ex) {
            //Log.e(TAG, "Error on ShowPointInfo,  " + ex.getMessage());
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        try {
            Log.i("GoSummitActivity RESUMED.");

            startMillis = System.currentTimeMillis();

            if (LocationEngine.Location != null) {

                resumeView();

                CheckReloadPoints();

            } else {
                Log.e("GoSummitActivity RESUMED. Location is null");
                ShowErrorAndForceCloseDialog("ERROR. LOCATION LOST. TRY AGAIN.");
            }

            if (adView != null) {
                adView.resume();
            }

        } catch (Exception ex) {
            Log.e("Error on onResume, err: ", ex);
        }
    }

    private void CheckReloadPoints() {
        if ((ArEngine.VisiblePoints == null) || (!PointOfInterestMgr.GetInstance().LoadFinished)) {
            reloadVisiblePois();
        } else {
            locationUpdated(1);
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
            Log.e("Error on ShowAds(),  ", ex);
        }
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            if (OrientationEngine.IsOnCalibrateMode) {
                setIsOnCalibrateMode(false);
                return true;
            } else if (OrientationEngine.GetInstance().IsOnManualAdjust()) {
                CancelAdjust();
                return true;
            } else if (Metrics.IsZoomClicked) {
                SetCameraZoom(1);
                return true;
            }
        }
        return super.onKeyDown(keyCode, event);
    }

    private void BetterLocationRecived() {
        try {
//	   		 Log.i("BetterLocationRecived... Checking if is better location.");
            if (GpsEngine.Location != null) {
                if (GpsEngine.Location.hasAccuracy()) {
                    final double distance = LocationTools.Distance(GpsEngine.Location.getLatitude(), GpsEngine.Location.getLongitude(), LocationEngine.Location.getLatitude(), LocationEngine.Location.getLongitude(), 'K');
                    final int desnivel = (int) Math.abs(GpsEngine.Location.getAltitude() - LocationEngine.Location.getAltitude());

                    if ((GpsEngine.Location.getAccuracy() / LocationEngine.Location.getAccuracy() < 0.7f) || ((distance > 0.03) && (GpsEngine.Location.getAccuracy() < LocationEngine.Location.getAccuracy() * 3f)) || (desnivel > 50)) {
                        //Log.i(Consts.LOG_TAG, "BetterLocationRecived: " + GpsEngine.Location.getAccuracy());

                        LocationEngine.Location = GpsEngine.Location;

                        reloadVisiblePois();
                    }
                }
            }
        } catch (Exception ex) {
            Log.e("Error on BetterLocationRecived, err: ", ex);
        }
    }

    private void WsApiLocationRecived() {
        try {
//	   		 Log.i("WsApiLocationRecived...");

            LocationEngine.Location = RouteRecorder.GetInstance().LastLocation;
            LocationEngine.IsGpsLocation = true;

            reloadVisiblePois();

        } catch (Exception ex) {
            Log.e("Error on WsApiLocationRecived, err: ", ex);
        }
    }

    @Override
    public void onPause() {
        try {
            if (adView != null)
                adView.pause();

            super.onPause();

            Log.i("GoSummitActivity PAUSED.");

            System.gc();

            if (!isWaitingFromActivity) {

                if (GpsEngine.IsEnabled) {
                    GpsEngine.GetInstance(this, gpsHandler).DisableGPS();
                }

                _lookingForBetterLocation = false;

//		   		  Log.i(Consts.LOG_TAG, "GoSummitActivity onPause Call FINISHED.");
                finish();
            }

        } catch (Exception ex) {
            Log.e("Error on onPause, err: ", ex);
        }
    }

    @Override
    public void onDestroy() {
        try {
            super.onDestroy();

            Log.i("GoSummitActivity DESTROYED.");

            if (customPanelView != null) {
                customPanelView.Destroy();
            }

            if (adView != null) {
                adView.destroy();
            }

            gpsHandler = null;

        } catch (Exception ex) {
            Log.e("Error on onDestroy, err: ", ex);
        }
    }

    protected void loadSettings() {
        // Load preferences
        try {
            SharedPreferences sharedPrefs = PreferenceManager.getDefaultSharedPreferences(getApplicationContext());

            Metrics.ShowCompass = sharedPrefs.getBoolean("showCompass", Metrics.ShowCompass);

            Metrics.CameraAnglesSetted = sharedPrefs.getBoolean("cameraAnglesSetted", Metrics.CameraAnglesSetted);
            float tempHCameraAngle = Float.parseFloat(sharedPrefs.getString("hCameraAngle", "0"));
            float tempVCameraAngle = Float.parseFloat(sharedPrefs.getString("vCameraAngle", "0"));

            if ((tempHCameraAngle > 0) && (tempVCameraAngle > 0) && (Metrics.CameraAnglesSetted)) {
                Metrics.HCameraAngle = tempHCameraAngle;
                Metrics.VCameraAngle = tempVCameraAngle;
                //Log.i(TAG, "Camera Settings loadeds, HCameraAngle: " + GoSummitActivity.HCameraAngle + ", VCameraAngle: " + GoSummitActivity.VCameraAngle);
            }

            Metrics.SettedScreenOrientation = sharedPrefs.getInt("settedScreenOrientation", Metrics.SettedScreenOrientation);

            //Log.i(TAG, "Setting loaded ...");
        } catch (Exception ex) {
            Log.e("LoadSettings Error: ", ex);
        }
    }

    protected void orientationUpdated() {
        try {
            //Log.i(Consts.LOG_TAG, Calendar.getInstance().getTimeInMillis() + " - " + "OrientationUpdated start..");
            OrientationEngine orientationEng = OrientationEngine.GetInstance();

            final Orientation orientation = orientationEng.getOrientation();
            if (orientation != null) {

                compassView.SetBearing(orientation.Bearing, orientation.Heading);

                if (!OrientationEngine.IsOnCalibrateMode) {

                    //Log.i(Consts.LOG_TAG, "OrientationUpdated... " + orientationEng.TargetedRoutes.size());

                    if (!suggestionShowed) {
                        if (startMillis + 2500 < System.currentTimeMillis()) {

                            if ((ArEngine.Floor > Metrics.Height) || (ArEngine.Floor < -Metrics.Height / 2f)
                                    || (Math.abs(orientation.GetFinalGliding()) > 50f)) {

                                ShowViewSuggest();

                            } else if (startMillis + 7500 < System.currentTimeMillis()) {
                                setSuggestionAsShowed();
                            }
                        }
                    }

                    if (customPanelView.hasText() && (startMillis + 5000 < System.currentTimeMillis())) {
                        customPanelView.SetText("");
                    }

                } else {
                    customPanelView.invalidate();
                }
            }

            Thread.sleep(1); //Allows views to take some time to refresh
        } catch (Exception ex) {
            //Log.e("OrientationUpdated Error: ", ex);
        }
    }

    private void setSuggestionAsShowed() {

        if (!suggestionShowed) {
            suggestionShowed = true;

            if (ArEngine.VisiblePoints != null
                    && ArEngine.VisiblePoints.size() > 0
                    && PointOfInterestMgr.GetInstance().LoadFinished) {
                Toast.makeText(this, getString(R.string.app_main_msg_click_on_poi_to_show), Toast.LENGTH_LONG).show();
            }
        }
    }

    private static boolean CalibrateDialogShowed = false;

    private void ShowCalibrateDialog() {
        //Log.i(Consts.LOG_TAG, "ShowCalibrateDialog OrientationEngine.IsOnCalibrateMode: " + OrientationEngine.IsOnCalibrateMode + "  CalibrateDialogShowed:"+ CalibrateDialogShowed);

        if (OrientationEngine.IsOnCalibrateMode && !CalibrateDialogShowed) {
            CalibrateDialogShowed = true;

            new AlertDialog.Builder(this)
                    .setIcon(R.drawable.icon)
                    .setTitle(getString(R.string.calibrate_title))
                    .setMessage(getString(R.string.calibrate_msg))
                    .setPositiveButton(getString(android.R.string.yes), new DialogInterface.OnClickListener() {

                        public void onClick(DialogInterface dialog, int id) {

                        }

                    })
                    .setNegativeButton(getString(android.R.string.no), new DialogInterface.OnClickListener() {

                        public void onClick(DialogInterface dialog, int id) {
                            setIsOnCalibrateMode(false);
                        }

                    })
                    .setOnKeyListener(new Dialog.OnKeyListener() {
                        public boolean onKey(DialogInterface arg0, int keyCode,
                                             KeyEvent event) {
                            if (keyCode == KeyEvent.KEYCODE_BACK) {
                                setIsOnCalibrateMode(false);
                                arg0.dismiss();
                            }
                            return true;
                        }
                    })
                    .show();
        }
    }

    protected void locationUpdated(int state) {
        //Log.i("LocationUpdated... call");

        if (!_isSystemReady) {
            GetViewReady();
        }

        if (state == ArEngine.LOCATION_UPDATE_IN_PROGRESS) {
            if ((ArEngine.VisiblePoints != null) && (ArEngine.VisiblePoints.size() % 10 == 0)) {
                customPanelView.SetComment(getString(R.string.app_main_location_summdistances, (ArEngine.VisiblePoints != null) ? ArEngine.VisiblePoints.size() : 0));
            }
        } else {

            if (ArEngine.overPoint != null) {

                CompassView.OverPointTxt = ArEngine.overPoint.GetName();
                LocationEngine.Location.setAltitude(ArEngine.overPoint.altitude);

                if (!_showConfirmAscentShowed) {

                    final PointOfInterest poi = PointOfInterestMgr.GetInstance().GetPointOfInterest(ArEngine.overPoint.Id);
                    final boolean isSuggested = (poi != null) && poi.IsSuggested;

                    if ((LocationEngine.IsGpsLocation) && !isSuggested && !OrientationEngine.IsOnCalibrateMode) {
                        ShowConfirmAscent();
                    }
                }
            } else {
                CompassView.OverPointTxt = "";
            }

            if (LocationEngine.Location != null) {
                customPanelView.SetAltitude((int) LocationEngine.Location.getAltitude(),
                        (int) LocationEngine.Location.getAccuracy());
            }

            //Log.i("LocationUpdated executed... " + ArEngine.VisiblePoints.size() + " visible pois. " + ArEngine.VisibleRoutes.size() + " visible routes.");
        }
    }

    @Override
    protected void areaDataReady() {
        reloadVisiblePois();
    }

    private void reloadVisiblePois () {
        ArEngine.UpdateLocation(LocationEngine.Location,
                GoSummitActivity.DistanceOfView,
                false);
    }

    static class GpsImproverHandler extends Handler {
        private final WeakReference<GoSummitActivity> mThis;

        GpsImproverHandler(GoSummitActivity _this) {
            mThis = new WeakReference<>(_this);
        }

        @Override
        public void handleMessage(Message msg) {
            GoSummitActivity _this = mThis.get();
            if ((_this != null) && GpsEngine.IsEnabled) {
                //Gps Location recived
                _this.BetterLocationRecived();
            }
        }
    }

    static class WsApiHandler extends Handler {
        private final WeakReference<GoSummitActivity> mThis;

        WsApiHandler(GoSummitActivity _this) {
            mThis = new WeakReference<>(_this);
        }

        @Override
        public void handleMessage(Message msg) {
            GoSummitActivity _this = mThis.get();
            if ((_this != null) && ArEngine.IsRunning) {
                if (msg.what == 0) {
                    //Gps Location recived
                    _this.WsApiLocationRecived();
                }
            }
        }
    }

    static class PhotoHandler extends Handler {
        private final WeakReference<GoSummitActivity> mThis;

        PhotoHandler(GoSummitActivity _this) {
            mThis = new WeakReference<>(_this);
        }

        @Override
        public void handleMessage(Message msg) {
            GoSummitActivity _this = mThis.get();
            if (_this != null) {
                if (msg.what == 0) {
                    _this.ShowConfirmWatchPhoto();
                } else if (msg.what == -1) {
                    _this.PhotoStarted();
                }
            }
        }
    }

    private void ShowConfirmWatchPhoto() {
        Preview.IsCameraReady = true;
        customPanelView.SetCameraReady(true);
        prepareCompass();

        if (!ScreenShooter.LastPhotoUri.isEmpty()) {
            Uri imageUri = Uri.parse("file://" + ScreenShooter.LastPhotoUri);
            sendBroadcast(new Intent(Intent.ACTION_MEDIA_SCANNER_SCAN_FILE, imageUri));
            //Log.i(Consts.LOG_TAG, "Showing confirm dialog _lastPhotoUri: " + imageUri.toString());

            new AlertDialog.Builder(this)
                    .setIcon(R.drawable.icon)
                    .setTitle(getString(R.string.app_main_photo_title))
                    .setMessage(getString(R.string.app_main_photo_desc))
                    .setPositiveButton(getString(android.R.string.yes), new DialogInterface.OnClickListener() {

                        public void onClick(DialogInterface dialog, int id) {

                            isWaitingFromActivity = true;

                            Intent intent = new Intent();
                            intent.setAction(android.content.Intent.ACTION_VIEW);
                            Uri hacked_uri = Uri.parse("file://" + ScreenShooter.LastPhotoUri);
                            intent.setDataAndType(hacked_uri, "image/*");
                            startActivityForResult(intent, PHOTO_ACTIVITY);
                        }

                    })
                    .setNegativeButton(getString(android.R.string.no), new DialogInterface.OnClickListener() {

                        public void onClick(DialogInterface dialog, int id) {
                            ShowSharePhoto();
                        }

                    })
                    .show();
        }
    }

    private void ShowSharePhoto() {
        if (!ScreenShooter.LastPhotoUri.isEmpty()) {
            new AlertDialog.Builder(this)
                    .setIcon(R.drawable.icon)
                    .setTitle(getString(R.string.app_main_sharephoto_title))
                    .setMessage(getString(R.string.app_main_sharephoto_desc))
                    .setPositiveButton(getString(android.R.string.yes), new DialogInterface.OnClickListener() {

                        public void onClick(DialogInterface dialog, int id) {

                            isWaitingFromActivity = true;

                            Uri imageUri = Uri.parse("file://" + ScreenShooter.LastPhotoUri);

                            //Launch share dialog
                            Intent share = new Intent(Intent.ACTION_SEND);
                            share.setType("image/jpeg");
                            share.putExtra(Intent.EXTRA_STREAM, imageUri);
                            startActivityForResult(Intent.createChooser(share, getString(R.string.share)), WAITING_ACTIVITY);
                        }

                    })
                    .setNegativeButton(getString(android.R.string.no), null)
                    .show();
        }
    }

    private void PhotoStarted() {
        customPanelView.SetCameraReady(false);
        disableCompass();
    }

    private void ShowViewSuggest() {
        if (!suggestionShowed) {
            suggestionShowed = true;

            final Dialog dialog = new Dialog(this);
            dialog.setCanceledOnTouchOutside(false);
            dialog.setContentView(R.layout.view_suggestion);
            dialog.setTitle(getString(R.string.app_main_msg_preparing_view));
            dialog.findViewById(R.id.dismiss).setOnClickListener(new Button.OnClickListener() {
                @Override
                public void onClick(View v) {
                    dialog.dismiss();
                    setSuggestionAsShowed();
                }
            });

            dialog.show();
        }
    }
}
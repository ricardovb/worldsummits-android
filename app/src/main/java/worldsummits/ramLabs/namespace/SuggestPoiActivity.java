package worldsummits.ramLabs.namespace;

import android.app.Activity;
import android.app.Dialog;
import android.content.ComponentName;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.ServiceConnection;
import android.graphics.Color;
import android.location.Location;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.IBinder;
import android.os.Message;
import android.provider.MediaStore;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.View.OnClickListener;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import butterknife.BindView;
import butterknife.ButterKnife;
import ramLabs.namespace.common.engines.RouteManager;
import ramLabs.namespace.common.engines.WorldSummitsAPI;
import ramLabs.namespace.common.engines.location.PointOfInterestMgr;
import ramLabs.namespace.common.entities.Photo;
import ramLabs.namespace.common.entities.PointOfInterest;
import ramLabs.namespace.common.helpers.PoiBitmapsHelper;
import ramLabs.namespace.common.util.ExceptionHandler;
import ramLabs.namespace.common.util.Log;
import ramLabs.namespace.common.util.Metrics;
import ramLabs.namespace.common.util.ResourcesTool;
import ramLabs.namespace.common.util.UITools;
import ramLabs.namespace.common.util.image.ImageSaver;
import worldsummits.ramLabs.namespace.mvp.views.activities.BaseActivity;
import worldsummits.ramLabs.namespace.services.ws_service.PublishStatusManager;
import worldsummits.ramLabs.namespace.services.ws_service.WSService;

public class SuggestPoiActivity extends BaseActivity {

    private static final int LOCATION_ACTIVITY = 0;
    private static final int PHOTO_ACTIVITY = 2;
    private static final int GALLERY_ACTIVITY = 3;
    private static final int LOGIN_ACTIVITY = 4;

    public static Location location;
    public static PointOfInterest SuggestedPoi;
    @BindView(R.id.buttonAddPhoto)
    Button buttonAddPhoto;
    @BindView(R.id.buttonShowPhotos)
    Button buttonShowPhotos;
    @BindView(R.id.imageType)
    ImageView imageType;
    @BindView(R.id.spinnerType)
    Spinner spinnerType;
    @BindView(R.id.poiname)
    EditText poiname;
    @BindView(R.id.poialtitude)
    EditText poialtitude;
    @BindView(R.id.radioVisibility)
    RadioGroup radioVisibility;
    @BindView(R.id.buttonSuggestPoi)
    Button buttonSuggestPoi;
    @BindView(R.id.textViewVisibility)
    TextView textViewVisibility;

    private static String poiID = "";
    private int selectedPoiIdx = -1;
    public static int PoiType = -1;
    private static List<PointOfInterest> nearestPoints;
    public static List<Photo> Images;

    private static boolean WaitingForActivity = false;
    private static boolean WaitingForLogin = false;
    public static boolean AutoPublish = false;
    private static Uri lastImageUri;

    private WSService mBoundService;
    private boolean mIsBound;

    private PhotoHandler photoHandler;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Log.e("onCreate");

        Thread.setDefaultUncaughtExceptionHandler(new ExceptionHandler(this));

        setContentView(R.layout.suggest_poi);
        ButterKnife.bind(this);

        buttonSuggestPoi.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {

                try {
                    SuggestedPoi = null;

                    if (!poiname.getText().toString().trim().equals("") && !poialtitude.getText().toString().trim().equals("")) {
                        int type = spinnerType.getSelectedItemPosition();

                        // get selected radio button from radioGroup
                        int selectedId = radioVisibility.getCheckedRadioButtonId();

                        SetPoiId ();

                        SuggestedPoi = new PointOfInterest(poiID, poiname.getText().toString().trim(), location.getLatitude(), location.getLongitude(), Integer.parseInt(poialtitude.getText().toString().trim()), type);
                        SuggestedPoi.IsNew = true;
                        SuggestedPoi.IsSuggested = true;
//                        if ((Images != null) && (Images.size() > 0))
//                        {
//                            SuggestedPoi.Images = new ArrayList<>(Images);
//                        }

                        if (selectedPoiIdx == -1)
                            SuggestedPoi.IsPublic = (selectedId == R.id.radioButton2);
                        else
                            SuggestedPoi.IsPublic = nearestPoints.get(selectedPoiIdx).IsPublic;

                        if (AutoPublish) {
                            WorldSummitsAPI wsApi = WorldSummitsAPI.GetInstance();

                            if (!wsApi.IsLogged()) {
                                ShowLogin();
                            } else {
                                PointOfInterestMgr.GetInstance().AddSuggestedPoi(SuggestPoiActivity.SuggestedPoi);
                                WSService.SetWsAPI(wsApi.Ticket, PublishStatusManager.GetInstance(), RouteManager.GetInstance(), PointOfInterestMgr.GetInstance());
                                WSService.publishPhotos(Images);

                                doBindService();
                                finish();
                            }
                        } else
                            finish();
                    } else
                        Toast.makeText(SuggestPoiActivity.this, getString(R.string.suggest_activity_fillall), Toast.LENGTH_LONG).show();

                } catch (Exception ex) {
                    SuggestedPoi = null;
                }

            }
        });

        spinnerType.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                imageType.setImageResource(PoiBitmapsHelper.GetResouceFromType(position, 0, false, true));
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        buttonAddPhoto.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                try {
                    final File SCREENSHOTS_LOCATIONS = (new File(Environment.getExternalStorageDirectory(), getString(ResourcesTool.Instance.photo_folder)));

                    if (!SCREENSHOTS_LOCATIONS.exists()) {
                        SCREENSHOTS_LOCATIONS.mkdirs();
                    }

                    SetPoiId ();

                    // Create an image file name
                    String imageFileName = poiID + "_SPOI_";
                    File image = File.createTempFile(
                            imageFileName,
                            ".jpg",
                            SCREENSHOTS_LOCATIONS
                    );

                    WaitingForActivity = true;
                    lastImageUri = Uri.fromFile(image);
                    Intent takePictureIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
                    takePictureIntent.putExtra(MediaStore.EXTRA_OUTPUT, lastImageUri);
                    startActivityForResult(takePictureIntent, PHOTO_ACTIVITY);
                } catch (Exception ex) {
                    Log.e("Error on launchTakePictureIntent(),  ", ex);
                }
            }
        });

        buttonShowPhotos.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                RouteImagesActivity.Images = Images;

                Intent routeImagesActivity = new Intent(getBaseContext(), RouteImagesActivity.class);
                startActivityForResult(routeImagesActivity, GALLERY_ACTIVITY);
            }
        });
        buttonShowPhotos.setVisibility(View.GONE);

        poiID = "";
        Images = new ArrayList<>();
    }

    private synchronized void SetPoiId () {
        if (poiID.isEmpty()) {
            poiID = UUID.randomUUID().toString();
            if (selectedPoiIdx > -1)
                poiID = nearestPoints.get(selectedPoiIdx).Id;
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        try {

            if (WaitingForLogin) {
                WaitingForLogin = false;

                if (WorldSummitsAPI.GetInstance().IsLogged()) {
                    buttonSuggestPoi.performClick();
                }

            } else {

                if (!WaitingForActivity && PoiType < 0) {
                    SuggestedPoi = null;

                    poiname.setText("");

                    if (location == null) {
                        ShowSetLocationActivity();//ShowAutoActivity(true);
                    } else {
                        if (!ShowNearestPois())
                            Refresh();
                    }
                }

                if ((Images != null) && (Images.size() > 0)) {
                    buttonShowPhotos.setVisibility(View.VISIBLE);
                }
            }

            WaitingForActivity = false;
        } catch (Exception ex) {
            Log.e("Error on onResume, err: ", ex);
        }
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
            } else if (requestCode == GALLERY_ACTIVITY) {

                //Reset Images
                if (RouteImagesActivity.Images != null) {
                    Images = new ArrayList<>(RouteImagesActivity.Images);
                }

            } else if (requestCode == LOCATION_ACTIVITY) {
                if (SetLocationActivity.SettedLocation != null)
                    location = SetLocationActivity.SettedLocation;
                else
                    finish();

                System.gc();
            }
        } catch (OutOfMemoryError ex) {
            Log.e("Error on onActivityResult: Error... OutOfMemoryError", ex);
        } catch (Exception ex) {
            Log.e("Error on onActivityResult(),  ", ex);
        }
    }

    private void Refresh() {
        try {

            SetPoiId ();

            if (selectedPoiIdx > -1) {
                poiname.setText(nearestPoints.get(selectedPoiIdx).Name);
                poialtitude.setText(nearestPoints.get(selectedPoiIdx).altitude + "");
                PoiType = nearestPoints.get(selectedPoiIdx).Type;
                spinnerType.setSelection(PoiType);
                imageType.setImageResource(PoiBitmapsHelper.GetResouceFromType(PoiType, 0, false, true));
                textViewVisibility.setVisibility(View.GONE);
                radioVisibility.setVisibility(View.GONE);
            } else {
                if (PoiType > -1) {
                    spinnerType.setSelection(PoiType);
                    imageType.setImageResource(PoiBitmapsHelper.GetResouceFromType(PoiType, 0, false, true));
                    poialtitude.setText((int) location.getAltitude() + "");
                    textViewVisibility.setVisibility(View.VISIBLE);
                    radioVisibility.setVisibility(View.VISIBLE);
                } else {
                    ShowSelectPoiType();
                }
            }

        } catch (Exception ex) {
            Log.e("Error on refresh, err: ", ex);
        }
    }

    @Override
    protected void onStop() {
        try {
            super.onStop();
            doUnbindService();
        } catch (Exception ex) {
            Log.e("Error on onStop, err: ", ex);
        }
    }

    private boolean ShowNearestPois() {
        try {

            nearestPoints = PointOfInterestMgr.GetInstance().GetNearestPoints(location, 0.250f, Metrics.AreaDistanceOfView);

            if (nearestPoints.size() > 0) {
                final Dialog dialog = new Dialog(this);
                dialog.setCanceledOnTouchOutside(false);
                dialog.setTitle(getString(R.string.app_name));
                dialog.setTitle(this.getString(R.string.suggest_activity_title));

                LinearLayout ll = new LinearLayout(this);
                ll.setOrientation(LinearLayout.VERTICAL);
                ll.setBackgroundColor(Color.WHITE);

                TextView tv = new TextView(this);
                tv.setText(this.getString(R.string.suggest_activity_select_if_available));
                tv.setWidth(240);
                tv.setPadding(4, 0, 4, 10);
                tv.setTextColor(Color.BLACK);
                ll.addView(tv);

                ListView list = new ListView(this);
                ll.addView(list);

                String[] poisS = new String[nearestPoints.size()];
                for (int i = 0; i < nearestPoints.size(); i++)
                    poisS[i] = nearestPoints.get(i).GetName();

                CustomList adapter = new CustomList(SuggestPoiActivity.this, nearestPoints.toArray(new PointOfInterest[nearestPoints.size()]), poisS);

                list.setAdapter(adapter);
                list.setOnItemClickListener(new AdapterView.OnItemClickListener() {
                    @Override
                    public void onItemClick(AdapterView<?> parent, View view,
                                            int position, long id) {
                        selectedPoiIdx = position;
                        Refresh();
                        UITools.DismissDialog(dialog);
                    }
                });


                Button b1 = new Button(this);
                b1.setText(this.getString(R.string.suggest_activity_is_other));
                b1.setOnClickListener(new OnClickListener() {
                    public void onClick(View v) {
                        selectedPoiIdx = -1;
                        Refresh();
                        UITools.DismissDialog(dialog);
                    }
                });
                ll.addView(b1);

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

                dialog.setContentView(ll);
                dialog.show();

                return true;
            }

        } catch (Exception ex) {
            Log.e("ShowNearestPois Error: ", ex);
        }

        return false;
    }

    private void ShowSelectPoiType() {
        try {

            final Dialog dialog = new Dialog(this);
            dialog.setCanceledOnTouchOutside(false);
            dialog.setTitle(getString(R.string.app_name));
            dialog.setTitle(this.getString(R.string.suggest_activity_title));

            LinearLayout ll = new LinearLayout(this);
            ll.setOrientation(LinearLayout.VERTICAL);
            ll.setBackgroundColor(Color.WHITE);

            TextView tv = new TextView(this);
            tv.setText(this.getString(R.string.suggest_activity_lbltype));
            tv.setWidth(240);
            tv.setPadding(4, 0, 4, 10);
            tv.setTextColor(Color.BLACK);
            ll.addView(tv);

            ListView list = new ListView(this);
            ll.addView(list);

            list.setAdapter(new PoiTypeList(SuggestPoiActivity.this));
            list.setOnItemClickListener(new AdapterView.OnItemClickListener() {
                @Override
                public void onItemClick(AdapterView<?> parent, View view,
                                        int position, long id) {
                    PoiType = position;
                    Refresh();
                    UITools.DismissDialog(dialog);
                }
            });
            //list.setLayoutParams(new RelativeLayout.LayoutParams(230, 115));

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

            dialog.setContentView(ll);
            dialog.show();

        } catch (Exception ex) {
            Log.e("ShowSelectPoiType Error: ", ex);
        }
    }

    private void ShowAutoActivity(boolean useLastKnowLocation) {
        try {
            WaitingForActivity = true;
            SetLocationGPSActivity.KeepAlive = false;
            SetLocationGPSActivity.UseLastKnowLocation = useLastKnowLocation;
            Intent showAutoIntent = new Intent(getBaseContext(),
                    SetLocationGPSActivity.class);
            startActivityForResult(showAutoIntent, LOCATION_ACTIVITY);
        } catch (Exception ex) {
            Log.e("ShowAutoActivity Error: ", ex);
        }
    }

    private void ShowSetLocationActivity() {
        try {
            WaitingForActivity = true;
            Intent showAutoIntent = new Intent(getBaseContext(),
                    SetLocationActivity.class);
            startActivityForResult(showAutoIntent, LOCATION_ACTIVITY);
        } catch (Exception ex) {
            Log.e("ShowAutoActivity Error: ", ex);
        }
    }

    public class CustomList extends ArrayAdapter<String> {
        private final Activity context;
        private final PointOfInterest[] pois;

        public CustomList(Activity context, PointOfInterest[] pois, String[] poisNames) {
            super(context, R.layout.image_list, poisNames);
            this.context = context;
            this.pois = pois;
        }

        @Override
        public View getView(int position, View view, ViewGroup parent) {
            LayoutInflater inflater = context.getLayoutInflater();
            View rowView = inflater.inflate(R.layout.image_list, null, true);

            TextView txtTitle = (TextView) rowView.findViewById(R.id.txt);
            txtTitle.setText(pois[position].GetName());
            txtTitle.setTextColor(Color.GRAY);

            ImageView imageView = (ImageView) rowView.findViewById(R.id.img);
            imageView.setImageResource(PoiBitmapsHelper.GetResouceFromType(pois[position].Type, 0, false, true));

            return rowView;
        }
    }

    public class PoiTypeList extends ArrayAdapter<String> {
        private final Activity context;

        public PoiTypeList(Activity context) {
            super(context, R.layout.image_list, getResources().getStringArray(R.array.point_type_arrays));
            this.context = context;
        }

        @Override
        public View getView(int position, View view, ViewGroup parent) {
            LayoutInflater inflater = context.getLayoutInflater();
            View rowView = inflater.inflate(R.layout.image_list, null, true);
            TextView txtTitle = (TextView) rowView.findViewById(R.id.txt);
            ImageView imageView = (ImageView) rowView.findViewById(R.id.img);
            txtTitle.setText(getResources().getStringArray(R.array.point_type_arrays)[position]);
            imageView.setImageResource(PoiBitmapsHelper.GetResouceFromType(position, 0, false, true));
            return rowView;
        }
    }

    private final ServiceConnection mConnection = new ServiceConnection() {
        public void onServiceConnected(ComponentName className, IBinder service) {
            // This is called when the connection with the service has been
            // established, giving us the service object we can use to
            // interact with the service.  Because we have bound to a explicit
            // service that we know is running in our own process, we can
            // cast its IBinder to a concrete class and directly access it.
            mBoundService = ((WSService.WSBinder) service).getService();
            //Toast.makeText(TrackerActivity.this, "onServiceConnected", Toast.LENGTH_LONG).show();
        }

        public void onServiceDisconnected(ComponentName className) {
            // This is called when the connection with the service has been
            // unexpectedly disconnected -- that is, its process crashed.
            // Because it is running in our same process, we should never
            // see this happen.
            mBoundService = null;
            //Toast.makeText(TrackerActivity.this, "onServiceDisconnected", Toast.LENGTH_LONG).show();
        }
    };

    private void doBindService() {
        // Establish a connection with the service.  We use an explicit
        // class name because we want a specific service implementation that
        // we know will be running in our own process (and thus won't be
        // supporting component replacement by other applications).
        //Log.i(Consts.LOG_TAG, "PublishRouteActivity doBindService");

        if (!WSService.IsRunning) {
            //Log.i(Consts.LOG_TAG, "PublishRouteActivity doBindService");
            startService(new Intent(this, WSService.class));
        }

        bindService(new Intent(SuggestPoiActivity.this,
                WSService.class), mConnection, Context.BIND_AUTO_CREATE);
        mIsBound = true;
    }

    private void doUnbindService() {
        //Log.i(Consts.LOG_TAG, "PublishRouteActivity doUnbindService");

        if (mIsBound) {
            // Detach our existing connection.
            unbindService(mConnection);
            mIsBound = false;
        }
    }

    private void ShowLogin() {
        try {
            WaitingForActivity = true;
            WaitingForLogin = true;
            Intent loginIntent = new Intent(getBaseContext(), LoginActivity.class);
            startActivityForResult(loginIntent, LOGIN_ACTIVITY);
        } catch (Exception ex) {
            Log.e("Error on ShowLogin, ", ex);
        }
    }

    static class PhotoHandler extends Handler {
        private final WeakReference<SuggestPoiActivity> mThis;

        PhotoHandler(SuggestPoiActivity _this) {
            mThis = new WeakReference<>(_this);
        }

        @Override
        public void handleMessage(Message msg) {
            try {
                SuggestPoiActivity _this = mThis.get();
                if (_this != null) {
                    if (msg.what == 0) {
                        _this.photoError();
                    } else if (msg.what == 1) {
                        _this.photoTaken();
                    }
                }
            } catch (Exception ex) {
                Log.e("PhotoHandler.handleMessage Error: ", ex);
            }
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

                Images.add(new Photo(ImageSaver.LastPhotoUri.toString(), poiID, "POI", ""));

                sendBroadcast(new Intent(Intent.ACTION_MEDIA_SCANNER_SCAN_FILE, ImageSaver.LastPhotoUri));
                lastImageUri = null;
                ImageSaver.Clear();

                if ((buttonShowPhotos != null) && (Images.size() > 0)) {
                    buttonShowPhotos.setVisibility(View.VISIBLE);
                }

                Log.e("photoTaken(),  " + (buttonShowPhotos != null) + " . " + Images.size());
            }
        } catch (Exception ex) {
            Log.e("Error on photoTaken(),  ", ex);
        }
    }
}

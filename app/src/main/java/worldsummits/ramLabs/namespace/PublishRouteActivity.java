package worldsummits.ramLabs.namespace;

import android.app.AlertDialog;
import android.app.Dialog;
import android.app.ProgressDialog;
import android.content.ComponentName;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.ServiceConnection;
import android.os.Bundle;
import android.os.IBinder;
import android.view.KeyEvent;
import android.view.View;
import android.view.View.OnClickListener;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;

import butterknife.BindView;
import butterknife.ButterKnife;
import ramLabs.namespace.common.engines.RouteManager;
import ramLabs.namespace.common.engines.WorldSummitsAPI;
import ramLabs.namespace.common.engines.location.PointOfInterestMgr;
import ramLabs.namespace.common.entities.Route;
import ramLabs.namespace.common.helpers.InternetConnectionHelper;
import ramLabs.namespace.common.util.Log;
import ramLabs.namespace.common.util.UITools;
import worldsummits.ramLabs.namespace.customSpinner.SpinnerAdapter;
import worldsummits.ramLabs.namespace.customSpinner.SpinnerModel;
import worldsummits.ramLabs.namespace.mvp.views.activities.BaseActivity;
import worldsummits.ramLabs.namespace.services.ws_service.PublishStatusManager;
import worldsummits.ramLabs.namespace.services.ws_service.WSService;

public class PublishRouteActivity extends BaseActivity {

    private static final int GALLERY_ACTIVITY = 3;
    private static final int LOGIN_ACTIVITY = 4;

    public static Route WalkedRoute;
    public static boolean IsOnEdit = false;
    public static boolean Saved = false;
    private static boolean SaveOnExit = true;

    @BindView(R.id.buttonShowPhotos)
    Button buttonShowPhotos;
    @BindView(R.id.buttonRestore)
    Button buttonRestore;
    @BindView(R.id.editTextName)
    EditText editTextName;
    @BindView(R.id.spinnerDificulty)
    Spinner spinnerDificulty;
    @BindView(R.id.EditTextDescription)
    EditText editTextDescription;
    @BindView(R.id.buttonPublish)
    Button buttonPublish;
    @BindView(R.id.textView2)
    TextView textView2;

    private WSService mBoundService;
    private boolean mIsBound;

    ProgressDialog progress;


    /**************
     * Intialize Variables
     *************/
    private final ArrayList<SpinnerModel> CustomListViewValuesArr = new ArrayList<>();
    private boolean WaitingForActivity;
    private static boolean WaitingForLogin = false;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        //Thread.setDefaultUncaughtExceptionHandler(new ExceptionHandler(this));

        setContentView(R.layout.publishroute);
        ButterKnife.bind(this);

        if (!IsOnEdit) {
            buttonPublish.setOnClickListener(new OnClickListener() {
                public void onClick(View v) {

                    if (!editTextName.getText().toString().trim().equals("")) {
                        SaveRoute();
                        PublishRoute();
                    } else
                        Toast.makeText(PublishRouteActivity.this, getString(R.string.publishrouteactivity_fillname), Toast.LENGTH_LONG).show();
                }
            });
        } else
            buttonPublish.setVisibility(View.GONE);

        buttonRestore.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                RestoreRoute();
            }
        });

        // Set data in arraylist
        setListData();

        // Create custom adapter object ( see below SpinnerAdapter.java )
        SpinnerAdapter adapter = new SpinnerAdapter(this, R.layout.spinner_rows, CustomListViewValuesArr, getResources());

        // Set adapter to spinner
        spinnerDificulty.setAdapter(adapter);
    }

    /******
     * Function to set data in ArrayList
     *************/
    private void setListData() {

        // Now i have taken static values by loop.
        // For further inhancement we can take data by webservice / json / xml;

        String[] diffArray = getResources().getStringArray(R.array.route_dificulties_arrays);
        String[] diffDescArray = getResources().getStringArray(R.array.route_dificulties_arrays_desc);
        String[] diffImgArray = getResources().getStringArray(R.array.route_dificulties_arrays_images);

        for (int i = 0; i < diffArray.length; i++) {

            final SpinnerModel sched = new SpinnerModel();

            /******* Firstly take data in model object ******/
            sched.setName(diffArray[i]);
            sched.setImage(diffImgArray[i]);
            sched.setDesc(diffDescArray[i]);

            /******** Take Model Object in ArrayList **********/
            CustomListViewValuesArr.add(sched);
        }
    }

    private void SaveRoute() {
        if (!editTextName.getText().toString().trim().equals("")) {
            WalkedRoute.Name = editTextName.getText().toString().trim().replace("+", "");
        }
        WalkedRoute.Description = editTextDescription.getText().toString().trim();
        WalkedRoute.Dificulty = spinnerDificulty.getSelectedItemPosition();
        if (!IsOnEdit) {
            RouteManager.GetInstance().SaveRoute(WalkedRoute);
            SaveOnExit = false;
        }

        Saved = true;
    }

    private void RestoreRoute() {

        WalkedRoute = RouteManager.GetInstance().GetRoute(WalkedRoute.Id);

        editTextName.setText(WalkedRoute.Name);
        editTextName.setEnabled(WalkedRoute.UploadStep == 0);
        spinnerDificulty.setSelection(WalkedRoute.Dificulty);
        spinnerDificulty.setEnabled(WalkedRoute.UploadStep == 0);
        editTextDescription.setText(WalkedRoute.Description);
        editTextDescription.setEnabled(WalkedRoute.UploadStep == 0);

        if (WalkedRoute.Images.size() > 0) {
            buttonShowPhotos.setOnClickListener(new OnClickListener() {
                public void onClick(View v) {
                    WaitingForActivity = true;
                    RouteImagesActivity.Images = WalkedRoute.Images;

                    Intent routeImagesActivity = new Intent(getBaseContext(), RouteImagesActivity.class);
                    startActivityForResult(routeImagesActivity, GALLERY_ACTIVITY);
                }
            });
        }

        buttonShowPhotos.setEnabled(WalkedRoute.Images.size() > 0);
    }

    @Override
    public void onResume() {
        super.onResume();

        try {

            if (WaitingForLogin) {
                WaitingForLogin = false;

                if (WorldSummitsAPI.GetInstance().IsLogged()) {
                    PublishRoute();
                }

            } else if (!WaitingForActivity) {
                Saved = false;
                SaveOnExit = true;

                if ((!InternetConnectionHelper.isConnectedToInternet(this)) && (!IsOnEdit)) {
                    SaveOnExit = false; //Changed 3.1

                    AlertDialog alertDialog = new AlertDialog.Builder(this).create();
                    alertDialog.setTitle(getString(R.string.upload_route_title));
                    alertDialog.setMessage(getString(R.string.upload_route_connectionerror));
                    alertDialog.setIcon(R.drawable.icon);
                    alertDialog.setButton("OK", new DialogInterface.OnClickListener() {
                        public void onClick(DialogInterface dialog, int which) {
                            ShowRoutes();
                            finish();
                        }
                    });
                    alertDialog.setOnKeyListener(new Dialog.OnKeyListener() {
                        public boolean onKey(DialogInterface arg0, int keyCode,
                                             KeyEvent event) {
                            if (keyCode == KeyEvent.KEYCODE_BACK) {
                                UITools.DismissDialog(arg0);
                                ShowRoutes();
                                finish();
                            }
                            return true;
                        }
                    });
                    alertDialog.show();

                } else {
                    if (IsOnEdit) {
                        textView2.setText(getString(R.string.publishrouteactivity_rute_info));
                    }

                    RestoreRoute();
                }
            }

            WaitingForActivity = false;

        } catch (Exception ex) {
            //Log.e(TAG, "Error on onResume, err: " + ex.getMessage());
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        try {

            if (requestCode == GALLERY_ACTIVITY) {

                //Reset Images
                if (RouteImagesActivity.Images != null) {
                    WalkedRoute.Images = new ArrayList<>(RouteImagesActivity.Images);
                }

            }
        } catch (OutOfMemoryError ex) {
            Log.e("Error on onActivityResult: Error... OutOfMemoryError", ex);
        } catch (Exception ex) {
            Log.e("Error on onActivityResult(),  ", ex);
        }
    }

    @Override
    public void onPause() {
        try {
            super.onPause();

            if (SaveOnExit && !Saved)
                SaveRoute();
        } catch (Exception ex) {
            //Log.e(Consts.LOG_TAG, "Error on onPause, err: " + ex.getMessage());
        }
    }

    @Override
    protected void onStop() {
        try {
            super.onStop();
            doUnbindService();
            finish();
        } catch (Exception ex) {
            //Log.e(Consts.LOG_TAG, "Error on onStop, err: " + ex.getMessage());
        }
    }

    private void ShowRoutes() {
        try {
            Intent routesActivity = new Intent(getBaseContext(), RoutesActivity.class);
            startActivityForResult(routesActivity, 1);
        } catch (Exception ex) {
            //Log.e(TAG, "Error on ShowRoutes,  " + ex.getMessage());
        }
    }

    private void PublishRoute() {
        try {
            WorldSummitsAPI wsApi = WorldSummitsAPI.GetInstance();

            if (!wsApi.IsLogged()) {
                ShowLogin();
            } else {
                WSService.SetWsAPI(wsApi.Ticket, PublishStatusManager.GetInstance(), RouteManager.GetInstance(), PointOfInterestMgr.GetInstance());
                WSService.PublishRoute(WalkedRoute.Id);

                doBindService();

                ShowRoutes();
                finish();
            }
        } catch (Exception ex) {
            //Log.e(Consts.LOG_TAG, "Error on PublishRoute,  " + ex.getMessage());
        }
    }

    private void ShowLogin() {
        try {

            WaitingForLogin = true;
            Intent loginIntent = new Intent(getBaseContext(), LoginActivity.class);
            startActivityForResult(loginIntent, LOGIN_ACTIVITY);
        } catch (Exception ex) {
            //Log.e(TAG, "Error on ShowLogin,  " + ex.getMessage());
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

        bindService(new Intent(PublishRouteActivity.this,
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
}

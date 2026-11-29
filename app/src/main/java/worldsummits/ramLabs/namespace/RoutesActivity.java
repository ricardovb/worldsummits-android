package worldsummits.ramLabs.namespace;

import android.app.AlertDialog;
import android.app.Dialog;
import android.app.ListActivity;
import android.app.ProgressDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Message;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.View.OnClickListener;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.AdSize;
import com.google.android.gms.ads.AdView;

import java.lang.ref.WeakReference;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import ramLabs.namespace.common.engines.ExpansionsManager;
import ramLabs.namespace.common.engines.RouteManager;
import ramLabs.namespace.common.engines.RouteRecorder;
import ramLabs.namespace.common.engines.WorldSummitsAPI;
import ramLabs.namespace.common.engines.location.PointOfInterestMgr;
import ramLabs.namespace.common.entities.Route;
import ramLabs.namespace.common.util.ExceptionHandler;
import ramLabs.namespace.common.util.Metrics;
import ramLabs.namespace.common.util.UITools;
import worldsummits.ramLabs.namespace.services.ws_service.PublishStatusManager;
import worldsummits.ramLabs.namespace.services.ws_service.WSService;

//import android.util.Log;

public class RoutesActivity extends ListActivity {

    private ProgressDialog m_ProgressDialog = null;
    private ArrayList<Order> m_routes = null;
    private OrderAdapter m_adapter;

    private static boolean emailSendAvaliable = false;
    public static boolean StartUploadServiceAsked = false;

    private boolean waitingPublishActivity = false;

    public static boolean IsRunning = false;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Thread.setDefaultUncaughtExceptionHandler(new ExceptionHandler(this));

        setContentView(R.layout.routesactivity);

        findViewById(R.id.buttonDownloadRoutes).setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                ShowSearchRoutes();
            }
        });

        findViewById(R.id.buttonImportRoutes).setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                ShowImportRoutes();
            }
        });

        findViewById(R.id.buttonReloadRoutes).setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                WorldSummitsAPI.GetInstance().LoadFromLocal();
                reloadRoutes();
            }
        });

        ((CheckBox) findViewById(R.id.checkBox1)).setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                RoutesActivity.emailSendAvaliable = buttonView.isChecked();

                if (RoutesActivity.emailSendAvaliable)
                    Toast.makeText(RoutesActivity.this, getString(R.string.click_on_route_to_send), Toast.LENGTH_LONG).show();
            }
        });

        this.getListView().setBackgroundColor(Color.TRANSPARENT);
        this.getListView().setCacheColorHint(Color.TRANSPARENT);

        CreateAds();
    }

    private void reloadRoutes() {
        //Log.i(TAG,"RoutesActivity reloadRoutes");
        m_routes = new ArrayList<>();
        this.m_adapter = new OrderAdapter(this, R.layout.route_row, m_routes);
        setListAdapter(this.m_adapter);

        Runnable viewOrders = new Runnable() {
            public void run() {
                getOrders();
            }
        };

        Thread thread = new Thread(null, viewOrders, "MagentoBackground2");
        thread.start();
        if (m_ProgressDialog == null)
            m_ProgressDialog = ProgressDialog.show(RoutesActivity.this,
                    getString(R.string.expansions_activity_pleasewait), getString(R.string.expansions_activity_gettinginfo), true);
    }

    private final Runnable returnRes = new Runnable() {
        public void run() {

            m_adapter.clear();

            if (m_routes != null && m_routes.size() > 0) {
                m_adapter.notifyDataSetChanged();
                for (int i = 0; i < m_routes.size(); i++)
                    m_adapter.add(m_routes.get(i));
            }

            UITools.DismissDialog(m_ProgressDialog);

            m_adapter.notifyDataSetChanged();

            if (!WSService.IsRunning && PublishStatusManager.GetInstance().HasPendigUploads() && !StartUploadServiceAsked) {
                ShowStartUploadDialog();
                StartUploadServiceAsked = true;
            }

            if (m_routes.size() == 0) {
                findViewById(R.id.buttonReloadRoutes).setVisibility(View.VISIBLE);
            }
        }
    };

    private void getOrders() {
        try {

            while (!RouteManager.GetInstance().GetRoutesLoaded()) {
                Thread.sleep(300);
            }

            //Log.i(TAG, "Creating orders ... ");
            m_routes = new ArrayList<>();

            Route walkedRoute = null;
            if (RouteRecorder.GetInstance().IsRecording())
                walkedRoute = RouteRecorder.GetInstance().GetWalkedRoute();

            final Collection<Route> routes = RouteManager.GetInstance().GetRoutes();
            List<Route> sortedRoutes = new ArrayList<>();
            for (Route route : routes) {
                if (walkedRoute != null) {
                    if (!walkedRoute.Id.equals(route.Id))
                        sortedRoutes.add(route);
                } else
                    sortedRoutes.add(route);
            }

            Collections.sort(sortedRoutes, Route::compareTo);

            for (Route route : sortedRoutes) {
                Order o1 = new Order();
                o1.setOrderId(route.Id);
                o1.setOrderName(route.Name);

                if (route.HasDuration()) {
                    o1.setOrderStatus(new SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault()).format(route.StartMilis));
                } else {
                    o1.setOrderStatus("");
                }

                o1.IsActive = false;//route.IsActive;
                o1.IsUploaded = route.IsUploaded(); //Changed: 3.1
                o1.IsAvaliable = !WSService.IsRouteWaiting(route.Id);
                m_routes.add(o1);
            }

        } catch (Exception e) {
            // Log.e(TAG, "RoutesActivity.getOrders: " + e.getMessage());
        }
        runOnUiThread(returnRes);
    }

    private void ShowMsg() {
        Toast toast = Toast.makeText(this, getString(R.string.app_route_will_be_showed), Toast.LENGTH_LONG);
        toast.show();
    }

    private class OrderAdapter extends ArrayAdapter<Order> {

        private final ArrayList<Order> items;

        public OrderAdapter(Context context, int textViewResourceId, ArrayList<Order> items) {
            super(context, textViewResourceId, items);
            this.items = items;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            View v = convertView;

            try {
                if (v == null) {
                    LayoutInflater vi = (LayoutInflater) getSystemService(Context.LAYOUT_INFLATER_SERVICE);
                    v = vi.inflate(R.layout.route_row, null);
                }

                Order o = items.get(position);
                if (o != null) {
                    TextView tt = (TextView) v.findViewById(R.id.toptext);
                    TextView bt = (TextView) v.findViewById(R.id.bottomtext);
                    ImageView up = (ImageView) v.findViewById(R.id.upload);
                    CheckBox ch = (CheckBox) v.findViewById(R.id.checkBoxActive); //ROUTE FOLLOWER HACK
                    ProgressBar progressBarUp = (ProgressBar) v.findViewById(R.id.progressBarUp);

                    if (tt != null) {
                        tt.setTag(o.getOrderId());
                        tt.setText(o.getOrderName());
                    }

                    if (bt != null) {
                        if (!o.getOrderStatus().equals("")) {
                            bt.setText(o.getOrderStatus());
                            bt.setVisibility(View.VISIBLE);
                        } else
                            bt.setVisibility(View.GONE);
                    }

                    //Log.i(TAG, "Route " + o.getOrderName() + ", IsUploaded: " + o.IsUploaded);
                    if ((progressBarUp != null) && !o.IsAvaliable) {
                        progressBarUp.setVisibility(View.VISIBLE);
                    } else
                        progressBarUp.setVisibility(View.GONE);

                    if (up != null) {
                        up.setImageResource(R.drawable.button_upload);
                        if (!o.IsUploaded && o.IsAvaliable) {
                            //Log.i(TAG, "Drawing upload");
                            up.setTag(o.getOrderId());
                            up.setOnClickListener(new View.OnClickListener() {
                                public void onClick(View v) {
                                    ImageView up = (ImageView) v;
                                    ShowUploadRoute(up.getTag().toString());
                                }
                            });
                            up.setVisibility(View.VISIBLE);
                        } else if (o.IsUploaded && o.IsAvaliable) {
                            //Log.i(TAG, "Drawing upload");
                            up.setTag(o.getOrderId());
                            up.setImageResource(R.drawable.button_share);
                            up.setOnClickListener(new View.OnClickListener() {
                                public void onClick(View v) {
                                    ImageView up = (ImageView) v;
                                    ShowShareRoute(up.getTag().toString());
                                }
                            });
                            up.setVisibility(View.VISIBLE);
                        } else
                            up.setVisibility(View.GONE);
                    }

                    //ROUTE FOLLOWER HACK
                    if (ch != null) {
                        //Log.i(TAG, "Drawing check");
                        ch.setTag(o.getOrderId());
                        ch.setChecked(o.IsActive);
                        ch.setOnClickListener(new OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                RouteManager.GetInstance().SetActiveRoute(v.getTag().toString(), ((CheckBox) v).isChecked());
                                if (((CheckBox) v).isChecked())
                                    ShowMsg();

                                reloadRoutes();
                            }
                        });
                    }
                    //ROUTE FOLLOWER HACK

                    if (!o.IsAvaliable) {
                        //v.setEnabled(false); //Changed 3.1

                        v.setOnClickListener(new View.OnClickListener() {
                            public void onClick(View v) {
                                ShowCancelUploadDialog();
                            }
                        });

                        v.setBackgroundColor(Color.GRAY);
                    } else {
                        v.setEnabled(true);

                        if (o.IsActive)
                            v.setBackgroundColor(Color.BLUE);
                        else
                            v.setBackgroundColor(Color.TRANSPARENT);

                        v.setOnClickListener(new View.OnClickListener() {
                            public void onClick(View v) {

                                TextView tt = (TextView) v.findViewById(R.id.toptext);

                                if (RoutesActivity.emailSendAvaliable) {
                                    try {
                                        String name = "WorldSummits - Envio de ruta: " + tt.getText();

                                        String message = "RouteId: " + tt.getTag().toString();

                                        try {
                                            Route route = RouteManager.GetInstance().GetRoute(tt.getTag().toString());

                                            if (route.IsUploaded()) //Changed: 3.1
                                                return;

                                            message += " | Url: " + Consts.NAMESPACE + getString(R.string.app_uploads_url, WorldSummitsAPI.GetInstance().Ticket, route.Id, route.Waypoints.get(0).latitude, route.Waypoints.get(0).longitude);
                                            message += " | Json: " + route.Export();
                                        } catch (Exception ex) {
                                            message += "Error getting route json.";
                                        }

                                        Intent i = new Intent(Intent.ACTION_SEND);
                                        i.setType("message/rfc822");
                                        i.putExtra(Intent.EXTRA_EMAIL, new String[]{getString(R.string.email)});
                                        i.putExtra(Intent.EXTRA_SUBJECT, name);
                                        i.putExtra(Intent.EXTRA_TEXT, message);
                                        try {
                                            startActivity(Intent.createChooser(i, getString(R.string.contact_activity_intentname)));
                                        } catch (android.content.ActivityNotFoundException ex) {
                                            Toast.makeText(RoutesActivity.this, getString(R.string.noemailclients), Toast.LENGTH_SHORT).show();
                                        }
                                    } catch (Exception ex) {
                                        ////Log.e(TAG, "buttonListBack Error: " + ex.getMessage());
                                    }
                                } else {
                                    ShowViewRoute(tt.getTag().toString());
                                }
                            }
                        });
                    }
                }
            } catch (Exception ex) {
                //Log.e(TAG, "RoutesActivity.getView: " + ex.getMessage());
            }

            return v;
        }
    }

    private void ConnectWsApi() {
        Handler uploadsHandler = new PubMgrHandler(this);
        PublishStatusManager.GetInstance().ConnectUploadsHandler(uploadsHandler);
        WSService.SetWsAPI(WorldSummitsAPI.GetInstance().Ticket, PublishStatusManager.GetInstance(), RouteManager.GetInstance(), PointOfInterestMgr.GetInstance());
    }

    @Override
    protected void onResume() {
        super.onResume();
        try {
            IsRunning = true;

            ConnectWsApi();

            reloadRoutes();

            if (WSService.IsRunning && WSService.IsRecovering && !waitingPublishActivity) {
                ShowCancelUploadDialog();
                findViewById(R.id.checkBox1).setVisibility(View.VISIBLE);
            } else
                findViewById(R.id.checkBox1).setVisibility(View.GONE);

            waitingPublishActivity = false;

            if (adView != null)
                adView.resume();
        } catch (Exception ex) {
            //Log.e(TAG, "Error on onResume, err: " + ex.getMessage());
        }
    }

    @Override
    protected void onPause() {
        try {
            IsRunning = false;
            if (adView != null)
                adView.pause();
            super.onPause();
        } catch (Exception ex) {
            //Log.e(Consts.LOG_TAG, "Error on onPause, err: " + ex.getMessage());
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

    private void ShowSearchRoutes() {
        try {
            SearchRoutesActivity.SelectedRoute = null;
            SearchRoutesActivity.SettedLocation = null;
            Intent routesIntent = new Intent(getBaseContext(), SearchRoutesActivity.class);
            startActivityForResult(routesIntent, 1);
        } catch (Exception ex) {
            //Log.e(TAG, "Error on ShowRoutes,  " + ex.getMessage());
        }
    }

    private void ShowImportRoutes() {
        try {
            Intent importRouteActivity = new Intent(getBaseContext(), RoutesImporterActivity.class);
            startActivityForResult(importRouteActivity, 1);
        } catch (Exception ex) {
//				Log.e(Consts.LOG_TAG, "Error on ShowImportRoutes,  " + ex.getMessage());
        }
    }

    private void ShowStartUploadDialog() {
        new AlertDialog.Builder(this)
                .setIcon(R.drawable.icon)
                .setTitle(getString(R.string.app_name))
                .setMessage(getString(R.string.routes_activity_startpublish))
                .setPositiveButton(getString(android.R.string.yes), new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface dialog, int id) {
                        startService(new Intent(RoutesActivity.this, WSService.class));
                        reloadRoutes(); //Changed 3.1
                    }
                })
                .setNegativeButton(getString(android.R.string.no), new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface dialog, int id) {
                    }
                })
                .show();
    }

    private void ShowCancelUploadDialog() {
        new AlertDialog.Builder(this)
                .setIcon(R.drawable.icon)
                .setTitle(getString(R.string.app_name))
                .setMessage(getString(R.string.routes_activity_stoppublish))
                .setPositiveButton(getString(android.R.string.yes), new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface dialog, int id) {
                        try {
                            WSService.ClearWaitingRoutes(); //Changed 3.1
                            if (WSService.IsRunning)
                                WSService.forceStop();
                            reloadRoutes(); //Changed 3.1
                        } catch (Exception ex) {
                            //Log.e(Consts.LOG_TAG, "Error on ShowCancelUploadDialog btn yes,  " + ex.getMessage());
                        }
                    }
                })
                .setNegativeButton(getString(android.R.string.no), new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface dialog, int id) {
                    }
                })
                .setOnKeyListener(new Dialog.OnKeyListener() {
                    public boolean onKey(DialogInterface arg0, int keyCode,
                                         KeyEvent event) {
                        if (keyCode == KeyEvent.KEYCODE_BACK) {
                            finish();
                        }
                        return true;
                    }
                })
                .show();
    }

    private void ShowUploadRoute(String routeId) {
        try {
            //Toast.makeText(this, getString(R.string.app_main_msg_showing_upload_route), Toast.LENGTH_LONG).show();

            waitingPublishActivity = true;

            PublishRouteActivity.WalkedRoute = RouteManager.GetInstance().GetRoute(routeId);
            PublishRouteActivity.IsOnEdit = false;

            Intent uploadRouteActivity = new Intent(getBaseContext(), PublishRouteActivity.class);
            startActivityForResult(uploadRouteActivity, 1);
        } catch (Exception ex) {
            //Log.e(Consts.LOG_TAG, "Error on ShowUploadRoute,  " + ex.getMessage());
        }
    }

    private void ShowShareRoute(String routeId) {

        Route route = RouteManager.GetInstance().GetRoute(routeId);

        //Launch share dialog
        Intent share = new Intent(android.content.Intent.ACTION_SEND);
        share.setType("text/plain");
        share.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);

        // Add data to the intent, the receiving app will decide
        // what to do with it.
        share.putExtra(Intent.EXTRA_SUBJECT, route.Name);

        String shareRouteUrl = Consts.NAMESPACE + getString(R.string.app_route_url, Metrics.PrepareForUrl(route.Name), Metrics.PrepareForUrl(route.Id));
        if (shareRouteUrl.contains("&" + Consts.FROMAPP_PARAM))
            shareRouteUrl = shareRouteUrl.replace("&" + Consts.FROMAPP_PARAM, "");

        share.putExtra(Intent.EXTRA_TEXT, shareRouteUrl);

        startActivity(Intent.createChooser(share, getString(R.string.routes_activity_share)));
    }

    private void ShowViewRoute(String routeId) {
        try {
            RouteViewerActivity.TheRouteId = routeId;

            Intent routeViewerActivity = new Intent(getBaseContext(), RouteViewerActivity.class);
            startActivityForResult(routeViewerActivity, 2);
        } catch (Exception ex) {
            //Log.e(TAG, "Error on ShowUploadRoute,  " + ex.getMessage());
        }
    }

    private void UploadProgress(int what) {
        try {
            if (what == 1) {
                //Toast.makeText(RoutesActivity.this, "Upload complete!", Toast.LENGTH_SHORT).show();
                reloadRoutes();
            } else if (what == -1) {
                //Toast.makeText(RoutesActivity.this, "Upload canceled!", Toast.LENGTH_SHORT).show();
                reloadRoutes();
            }
        } catch (Exception ex) {
            //Log.e(TAG, "Error on UploadProgress,  " + ex.getMessage());
        }
    }

    static class PubMgrHandler extends Handler {
        private final WeakReference<RoutesActivity> mThis;

        PubMgrHandler(RoutesActivity _this) {
            mThis = new WeakReference<>(_this);
        }

        @Override
        public void handleMessage(Message msg) {
            RoutesActivity _this = mThis.get();
            if (_this != null) {
                _this.UploadProgress(msg.what);
            }
        }
    }
}

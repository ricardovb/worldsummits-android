package worldsummits.ramLabs.namespace;

import android.app.AlertDialog;
import android.app.Dialog;
import android.app.ListActivity;
import android.app.ProgressDialog;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Message;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.lang.ref.WeakReference;
import java.util.ArrayList;

import ramLabs.namespace.common.routeLoaders.RouteLoader;
import ramLabs.namespace.common.util.ExceptionHandler;
import ramLabs.namespace.common.util.Metrics;
import ramLabs.namespace.common.util.ResourcesTool;
import ramLabs.namespace.common.util.UITools;

//import android.util.Log;

public class RoutesImporterActivity extends ListActivity {

    private ProgressDialog m_ProgressDialog = null;
    private ArrayList<Order> m_orders = null;
    private OrderAdapter m_adapter;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Thread.setDefaultUncaughtExceptionHandler(new ExceptionHandler(this));

        setContentView(R.layout.routesimporteractivity);

        Metrics.LOG_TAG = Consts.LOG_TAG;

        this.getListView().setBackgroundColor(Color.TRANSPARENT);
        this.getListView().setCacheColorHint(Color.TRANSPARENT);

        findViewById(R.id.buttonRouteConverter).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                showRouteConverterOnGPlay();
            }
        });
    }

    private void ReloadOrders() {
        //Log.i(TAG,"RoutesImporterActivity ReloadOrders");
        m_orders = new ArrayList<>();
        this.m_adapter = new OrderAdapter(this, R.layout.route_row, m_orders);
        setListAdapter(this.m_adapter);

        Runnable viewOrders = new Runnable() {
            public void run() {
                getOrders();
            }
        };

        Thread thread = new Thread(null, viewOrders, "MagentoBackground2");
        thread.start();

        ShowProgress();
    }

    private void ShowProgress() {
        if (m_ProgressDialog == null)
            m_ProgressDialog = ProgressDialog.show(RoutesImporterActivity.this,
                    getString(R.string.expansions_activity_pleasewait), getString(R.string.expansions_activity_gettinginfo), true);
    }

    private void HideProgress() {
        UITools.DismissDialog(m_ProgressDialog);
    }

    private final Runnable returnRes = new Runnable() {
        public void run() {

            m_adapter.clear();

            if (m_orders != null && m_orders.size() > 0) {
                m_adapter.notifyDataSetChanged();
                for (int i = 0; i < m_orders.size(); i++)
                    m_adapter.add(m_orders.get(i));
            }

            HideProgress();

            m_adapter.notifyDataSetChanged();

        }
    };

    private void getOrders() {
        try {

            //Log.i(TAG, "Creating orders ... ");
            m_orders = new ArrayList<>();

            final String ROUTES_LOCATION = (new File(Environment.getExternalStorageDirectory(), getString(ResourcesTool.Instance.photo_folder))).getAbsolutePath();
            final File directory = new File(ROUTES_LOCATION);

            if (!directory.exists()) {
                directory.mkdirs();
            }

            for (File file : directory.listFiles()) {
                try {
                    if (file.isFile()) {
                        if (RouteLoader.CanImportFile(file.getAbsolutePath())) {
                            Order o1 = new Order();
                            o1.setOrderId(file.getAbsolutePath());
                            o1.setOrderName(file.getName());
                            o1.IsActive = false;
                            o1.IsUploaded = false;
                            o1.IsAvaliable = false;
                            m_orders.add(o1);
                        }
                    }
                } catch (Exception ex) {
//		 	        		Log.e(Consts.LOG_TAG, "Load file Error: " + ex.getMessage());
                }

                System.gc();
            }

        } catch (Exception e) {
//	              Log.e(Consts.LOG_TAG, "RoutesImporterActivity.getOrders: " + e.getMessage());
        }
        runOnUiThread(returnRes);
    }

    public void ShowMsg() {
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
                    v.findViewById(R.id.upload).setVisibility(View.GONE);
                    //v.findViewById(R.id.checkBoxActive).setVisibility(View.GONE);
                    v.findViewById(R.id.progressBarUp).setVisibility(View.GONE);

                    if (tt != null) {
                        tt.setTag(o.getOrderId());
                        tt.setText(o.getOrderName());
                        tt.setPadding(5, 15, 5, 15);
                    }

                    v.setOnClickListener(new View.OnClickListener() {
                        public void onClick(View v) {
                            TextView tt = (TextView) v.findViewById(R.id.toptext);
                            if (tt != null) {
                                ShowLoadMilisDialog(tt.getText().toString(), tt.getTag().toString());
                            }
                        }
                    });
                }
            } catch (Exception ex) {
                //Log.e(TAG, "RoutesImporterActivity.getView: " + ex.getMessage());
            }

            return v;
        }
    }

    private void ShowLoadMilisDialog(final String fileName, final String path) {
        try {
            new AlertDialog.Builder(this)
                    .setIcon(R.drawable.icon)
                    .setTitle(getString(R.string.app_loadmilisdialog_title, fileName))
                    .setMessage(getString(R.string.app_loadmilisdialog_text))
                    .setPositiveButton(getString(R.string.app_loadmilisdialog_milis), new DialogInterface.OnClickListener() {

                        public void onClick(DialogInterface dialog, int id) {
                            ShowProgress();

                            RouteLoader.LoadRouteAtPath(path, true, new RouteImporterHandler(RoutesImporterActivity.this));
                            UITools.DismissDialog(dialog);
                        }

                    })
                    .setNegativeButton(getString(R.string.app_loadmilisdialog_skip), new DialogInterface.OnClickListener() {

                        public void onClick(DialogInterface dialog, int id) {
                            ShowProgress();

                            RouteLoader.LoadRouteAtPath(path, false, new RouteImporterHandler(RoutesImporterActivity.this));
                            UITools.DismissDialog(dialog);
                        }

                    })
                    .setOnKeyListener(new Dialog.OnKeyListener() { //Changed 3.1
                        public boolean onKey(DialogInterface arg0, int keyCode,
                                             KeyEvent event) {
                            if (keyCode == KeyEvent.KEYCODE_BACK) {
                                UITools.DismissDialog(arg0);
                            }

                            return true;
                        }
                    })
                    .show();
        } catch (Exception ex) {
//				Log.e(TAG, "ShowLoadMilisDialog Error: " + ex.getMessage());
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        try {
            ReloadOrders();
        } catch (Exception ex) {
            //Log.e(TAG, "Error on onResume, err: " + ex.getMessage());
        }
    }

    @Override
    protected void onPause() {
        try {
            super.onPause();
        } catch (Exception ex) {
            //Log.e(Consts.LOG_TAG, "Error on onPause, err: " + ex.getMessage());
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
    }

    private void ShowSuccesMsg() {
        Toast toast = Toast.makeText(this, getString(R.string.app_route_imported), Toast.LENGTH_LONG);
        toast.show();
    }

    private void ShowErrorMsg() {
        if (RouteLoader.ErrorMsg.equals("")) {
            Toast toast = Toast.makeText(this, getString(R.string.app_route_not_imported), Toast.LENGTH_LONG);
            toast.show();
        } else {
            Toast toast = Toast.makeText(this, RouteLoader.ErrorMsg, Toast.LENGTH_LONG);
            toast.show();
        }
    }

    private void showRouteConverterOnGPlay() {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=routeconverter.ramLabs.namespace")));
        } catch (ActivityNotFoundException anfe) {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("http://play.google.com/store/apps/details?id=routeconverter.ramLabs.namespace")));
        }
    }

    static class RouteImporterHandler extends Handler {
        private final WeakReference<RoutesImporterActivity> mThis;

        RouteImporterHandler(RoutesImporterActivity _this) {
            mThis = new WeakReference<>(_this);
        }

        @Override
        public void handleMessage(Message msg) {
            RoutesImporterActivity _this = mThis.get();
            if (_this != null) {

                _this.HideProgress();

                if (msg.what == 1)
                    _this.ShowSuccesMsg();
                else
                    _this.ShowErrorMsg();
            }
        }
    }
}

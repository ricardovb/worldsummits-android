package worldsummits.ramLabs.namespace;

import android.app.ListActivity;
import android.app.ProgressDialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.CompoundButton.OnCheckedChangeListener;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.AdSize;
import com.google.android.gms.ads.AdView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;

import ramLabs.namespace.common.arEngine.ArEngine;
import ramLabs.namespace.common.engines.ExpansionsManager;
import ramLabs.namespace.common.engines.location.PointOfInterestMgr;
import ramLabs.namespace.common.entities.PointOfInterest;
import ramLabs.namespace.common.helpers.PoiBitmapsHelper;
import ramLabs.namespace.common.util.LocationTools;
import ramLabs.namespace.common.util.Metrics;
import ramLabs.namespace.common.util.ResourcesTool;
import ramLabs.namespace.common.util.UITools;

public class PoiListActivity extends ListActivity {

    private ProgressDialog m_ProgressDialog = null;
    private ArrayList<Order> m_orders = null;
    private OrderAdapter m_adapter;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.poilistactivity);

        ////Log.i(TAG,"PoiListActivity onCreate");

        Metrics.PACKAGE = Consts.PACKAGE;

        InitResourcesTool();

        this.getListView().setBackgroundColor(Color.TRANSPARENT);
        this.getListView().setCacheColorHint(Color.TRANSPARENT);

        CreateAds();
    }

    private void ReloadOrders() {
        ////Log.i(TAG,"PoiListActivity ReloadOrders");
        m_orders = new ArrayList<>();
        this.m_adapter = new OrderAdapter(this, R.layout.poi_row, m_orders);
        setListAdapter(this.m_adapter);

        Runnable viewOrders = new Runnable() {
            public void run() {
                getOrders();
            }
        };

        Thread thread = new Thread(null, viewOrders, "MagentoBackground");
        thread.start();
        m_ProgressDialog = ProgressDialog.show(PoiListActivity.this,
                getString(R.string.expansions_activity_pleasewait), getString(R.string.expansions_activity_gettinginfo), true);
    }

    private final Runnable returnRes = new Runnable() {
        public void run() {

            m_adapter.clear();

            if (m_orders != null && m_orders.size() > 0) {
                m_adapter.notifyDataSetChanged();
                for (int i = 0; i < m_orders.size(); i++)
                    m_adapter.add(m_orders.get(i));
            }

            UITools.DismissDialog(m_ProgressDialog);
            m_adapter.notifyDataSetChanged();
        }
    };

    private void getOrders() {
        try {

            ////Log.i(TAG, "Creating orders ... ");
            m_orders = new ArrayList<>();

            PointOfInterestMgr poiMgr = PointOfInterestMgr.GetInstance();

            while (!(poiMgr.LoadFinished || poiMgr.LoadCancelled)) {
                Thread.sleep(300);
            }

            if (poiMgr.LoadFinished) {

                List<PointOfInterest> areaPois = poiMgr.GetAllAreaPois();

                final HashMap <String, Double> distancesMap = new HashMap<>();
                double distance;

                for (PointOfInterest poi : areaPois) {
                    distance = LocationTools.Distance(poiMgr.AreaLocation.getLatitude(), poiMgr.AreaLocation.getLongitude(), poi.latitude, poi.longitude, 'K');
                    distancesMap.put(poi.Id, distance);
                }

                Collections.sort(areaPois, new Comparator<PointOfInterest>() {
                    @Override
                    public int compare(PointOfInterest lhs, PointOfInterest rhs) {
                        return distancesMap.get(lhs.Id).compareTo(distancesMap.get(rhs.Id));
                    }
                });

                for (PointOfInterest poi : areaPois) {
                    Order o1 = new Order();
                    o1.setOrderId(poi.Id);
                    o1.setOrderName(poi.GetName());
                    o1.setOrderStatus(getString(R.string.app_customview_distancetxt, Metrics.distanceToString(distancesMap.get(poi.Id))));
                    o1.setIcon(PoiBitmapsHelper.GetResouceFromType(poi.Type, 0, poi.Ascended, true));
                    o1.IsAvaliable = ArEngine.SelectedPointId.equals(poi.Id);
                    o1.IsActive = ArEngine.IsVisiblePoint(poi.Id);

                    m_orders.add(o1);
                }
            }

        } catch (Exception e) {
//	            	Log.e(Consts.LOG_TAG, "PoiListActivity.getOrders: " + e.getMessage());
        }
        runOnUiThread(returnRes);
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
                    v = vi.inflate(R.layout.poi_row, null);
                    v.setBackgroundColor(Color.TRANSPARENT);
                }

                final Order o = items.get(position);
                if (o != null) {
                    ImageView ic = v.findViewById(R.id.icon);
                    TextView tt = v.findViewById(R.id.toptext);
                    TextView bt = v.findViewById(R.id.bottomtext);
                    CheckBox ch = v.findViewById(R.id.checkBoxActive);

                    if (ic != null) {
                        ic.setImageResource(o.getIcon());
                    }
                    if ((tt != null) && (bt != null)) {
                        tt.setTag(o.getOrderId());
                        tt.setText(o.getOrderName());
                    }
                    if (bt != null) {
                        bt.setText(o.getOrderStatus());
                    }

                    if (!o.IsActive) {
                        if (ch != null) {
                            ch.setEnabled(false);
                            ch.setChecked(false);
                        }

                        v.setBackgroundColor(Color.LTGRAY);
                        if (ArEngine.overPoint != null) {
                            if (ArEngine.overPoint.Id.equals(o.getOrderId()))
                                v.setBackgroundColor(Color.rgb(99, 207, 84));
                        }
                    } else {
                        if (o.IsAvaliable)
                            v.setBackgroundColor(Color.BLUE);
                        else
                            v.setBackgroundColor(Color.TRANSPARENT);

                        if (ch != null) {
                            ch.setTag(o.getOrderId());
                            ch.setEnabled(true);
                            ch.setChecked(o.IsAvaliable);
                            ch.setOnCheckedChangeListener(new OnCheckedChangeListener() {
                                public void onCheckedChanged(CompoundButton checkboxView, boolean isChecked) {
                                    if (checkboxView.getTag().toString().equals(o.getOrderId())) {
                                        if (isChecked) {
                                            ArEngine.SelectedPointId = checkboxView.getTag().toString();
                                            ReloadOrders();
                                        } else {
                                            ArEngine.SelectedPointId = "";
                                        }
                                    }
                                }
                            });
                        }
                    }

                    v.setOnClickListener(new View.OnClickListener() {
                        public void onClick(View v) {
                            TextView tt = (TextView) v.findViewById(R.id.toptext);
                            ShowPointInfo(tt.getTag().toString());
                        }
                    });

                }
            } catch (Exception ex) {
//						Log.e(Consts.LOG_TAG, "PoiListActivity.getView: " + ex.getMessage());
            }

            return v;
        }
    }

    private void ShowPointInfo(String poiId) {
        try {
            Toast.makeText(this, getString(R.string.app_main_msg_showing_poi_info), Toast.LENGTH_LONG).show();

            PointOfInterest poi = PointOfInterestMgr.GetInstance().GetPointOfInterest(poiId);

            if (poi != null) {
                PointInfoActivity.PoiToShow = poi;
                Intent pointInfoIntent = new Intent(getBaseContext(), PointInfoActivity.class);
                startActivityForResult(pointInfoIntent, 0);
            }
        } catch (Exception ex) {
            //Log.e(TAG, "Error on ShowPointInfo,  " + ex.getMessage());
        }
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (adView != null)
            adView.resume();

        ReloadOrders();
    }

    protected void onDestroy() {
        try {
            if (adView != null)
                adView.destroy();

            super.onDestroy();

            ////Log.i(TAG,"PoiListActivity onDestroy");

            unbindDrawables(findViewById(R.id.RootView));
            System.gc();
        } catch (Exception ex) {
            //Log.e(TAG, "Error on onDestroy, err: " + ex.getMessage());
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

    @Override
    public void onPause() {
        if (adView != null)
            adView.pause();
        super.onPause();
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

    private void InitResourcesTool() {
        ResourcesTool.Init(R.drawable.icon,
                R.drawable.downarrow,
                R.drawable.downarrowred,
                R.drawable.downarrowblue,
                R.drawable.downarrowlightblue,
                R.drawable.refugiocuidado,
                R.drawable.refugiolibre,
                R.drawable.vivaccubierto,
                R.drawable.vivac,
                R.drawable.fuente,
                R.drawable.accomplished,
                R.drawable.danger,
                R.drawable.parking,
                R.drawable.camping,
                R.drawable.mountain,
                R.drawable.collado,
                R.drawable.mirador,
                R.drawable.puente,
                R.drawable.cruce,
                R.drawable.info,
                R.drawable.compass,
                R.drawable.zoom_slider,
                R.drawable.zoom_in,
                R.drawable.zoom_pointer,
                R.drawable.menubutton,
                R.drawable.camera,
                R.drawable.mapa,
                R.drawable.adjustarrows,
                R.drawable.adjust,
                R.drawable.adjustsetted,
                R.drawable.saveadjust,
                R.drawable.canceladjust,
                R.drawable.resetadjust,
                R.drawable.rotate_screen,
                -1,
                -1,
                R.drawable.poilist,
                R.drawable.search_poi,
                R.string.app_name,
                R.string.app_cust_panel_view_altitudetxt,
                R.string.app_main_photo_folder,
                -1,
                -1,
                -1,
                -1,
                -1,
                R.string.app_cust_panel_view_calibratingtxt,
                R.string.app_cust_panel_view_calibratehelptxt);
    }
}

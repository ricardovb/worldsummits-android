package worldsummits.ramLabs.namespace;

import android.app.AlertDialog;
import android.app.ListActivity;
import android.app.ProgressDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.AdSize;
import com.google.android.gms.ads.AdView;

import java.util.ArrayList;
import java.util.Date;

import ramLabs.namespace.common.engines.AscendedPoisManager;
import ramLabs.namespace.common.engines.ExpansionsManager;
import ramLabs.namespace.common.entities.Ascent;
import ramLabs.namespace.common.util.UITools;

public class AscentsActivity extends ListActivity {

    private ProgressDialog m_ProgressDialog = null;
    private ArrayList<Order> m_orders = null;
    private OrderAdapter m_adapter;

    private boolean dialogIsOpen = false;
    private String deletingOrderId = "";

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.ascentsactivity);

        this.getListView().setBackgroundColor(Color.TRANSPARENT);
        this.getListView().setCacheColorHint(Color.TRANSPARENT);

        CreateAds();
    }

    private void ReloadAscents() {
        ////Log.i(TAG,"AscentsActivity ReloadOrders");
        m_orders = new ArrayList<>();
        this.m_adapter = new OrderAdapter(this, R.layout.ascent_row, m_orders);
        setListAdapter(this.m_adapter);

        Runnable viewOrders = new Runnable() {
            public void run() {
                getOrders();
            }
        };

        Thread thread = new Thread(null, viewOrders, "MagentoBackground");
        thread.start();
        m_ProgressDialog = ProgressDialog.show(AscentsActivity.this,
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

            for (Ascent ascent : AscendedPoisManager.GetInstance().PendingAscents) {
                Order o1 = new Order();
                o1.setOrderId(ascent.Id);
                o1.setOrderName(ascent.Name);
                o1.setOrderStatus(getString(R.string.ascents_ascent_date, new Date(ascent.Milis)));
                m_orders.add(o1);
            }

        } catch (Exception e) {
            ////Log.e(TAG, "AscentsActivity.getOrders: " + e.getMessage());
        }
        runOnUiThread(returnRes);
    }

    private void ShowConfirmDelete(String orderId) {
        deletingOrderId = orderId;

        new AlertDialog.Builder(this)
                .setIcon(R.drawable.icon)
                .setTitle(getString(R.string.routes_activity_confirmdelete_title))
                .setMessage(getString(R.string.routes_activity_confirmdelete_msg, AscendedPoisManager.GetInstance().GetPendingAscent(orderId).Name))
                .setPositiveButton(getString(android.R.string.yes), new DialogInterface.OnClickListener() {

                    public void onClick(DialogInterface dialog, int id) {
                        AscendedPoisManager.GetInstance().RemovePendingAscent(deletingOrderId);
                        dialogIsOpen = false;

                        ReloadAscents();
                    }

                })
                .setNegativeButton(getString(android.R.string.no), new DialogInterface.OnClickListener() {

                    public void onClick(DialogInterface dialog, int id) {
                        dialogIsOpen = false;
                    }

                })
                .show();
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
                    v = vi.inflate(R.layout.ascent_row, parent);
                }

                Order o = items.get(position);
                if (o != null) {
                    TextView tt = (TextView) v.findViewById(R.id.toptext);
                    TextView bt = (TextView) v.findViewById(R.id.bottomtext);
                    ImageView ic = (ImageView) v.findViewById(R.id.trash);

                    if (tt != null) {
                        tt.setTag(o.getOrderId());
                        tt.setText(o.getOrderName());
                    }
                    if (bt != null) {
                        bt.setText(o.getOrderStatus());
                    }

                    if (ic != null) {
                        ic.setTag(o.getOrderId());
                        ic.setOnClickListener(new View.OnClickListener() {
                            public void onClick(View v) {
                                if (!dialogIsOpen) {
                                    ImageView ic = (ImageView) v;
                                    ShowConfirmDelete(ic.getTag().toString());
                                }
                            }
                        });
                    }

                    v.setOnClickListener(new View.OnClickListener() {
                        public void onClick(View v) {

                            TextView tt = (TextView) v.findViewById(R.id.toptext);

                            Ascent ascent = AscendedPoisManager.GetInstance().GetPendingAscent(tt.getTag().toString());

                            ShowRegisterAscent(ascent);

                        }
                    });
                }
            } catch (Exception ex) {
                ////Log.e(TAG, "AscentsActivity.getView: " + ex.getMessage());
            }

            return v;
        }
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (adView != null)
            adView.resume();

        ReloadAscents();
    }

    @Override
    public void onDestroy() {
        if (adView != null)
            adView.destroy();
        super.onDestroy();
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

    private void ShowRegisterAscent(Ascent ascent) {
        try {
            Toast.makeText(this, getString(R.string.app_main_msg_showing_registerascent), Toast.LENGTH_LONG).show();

            RegisterAscentActivity.currentAscent = ascent;

            Intent registerAscentActivity = new Intent(getBaseContext(), RegisterAscentActivity.class);
            startActivityForResult(registerAscentActivity, 1);
        } catch (Exception ex) {
            //Log.e(TAG, "Error on ShowPointInfo,  " + ex.getMessage());
        }
    }
}

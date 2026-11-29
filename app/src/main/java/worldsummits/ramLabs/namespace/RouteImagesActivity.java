package worldsummits.ramLabs.namespace;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ListView;

import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.AdSize;
import com.google.android.gms.ads.AdView;

import java.util.List;

import ramLabs.namespace.common.engines.ExpansionsManager;
import ramLabs.namespace.common.engines.RouteManager;
import ramLabs.namespace.common.entities.Photo;
import ramLabs.namespace.common.util.Log;
import ramLabs.namespace.common.util.Metrics;
import worldsummits.ramLabs.namespace.mvp.views.activities.BaseActivity;
import worldsummits.ramLabs.namespace.mvp.views.adapters.ImageAdapter;
import worldsummits.ramLabs.namespace.mvp.views.adapters.ImageAdapter.ViewHolder;

public class RouteImagesActivity extends BaseActivity {

    public static List<Photo> Images;

    private ListView imageList;

    private ImageAdapter adapter;

    private boolean dialogIsOpen = false;
    private View deleteView = null;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.routeimages_activity);

        Metrics.PACKAGE = Consts.PACKAGE;

        CreateAds();

        System.gc();
    }

    private void ReloadImages() {

        if (Images == null)
            finish();

        if (Images.size() < 1)
            finish();

        //Now setup our string array for downloading pics
        String[] mImgsPaths = new String[Images.size()];

        int i = 0;

        for (Photo image : Images) //Changed: 3.1
        {
            mImgsPaths[i] = image.Path;
            i++;
        }

        imageList = (ListView) findViewById(R.id.photoGallery);
        imageList.setBackgroundColor(Color.TRANSPARENT);
        imageList.setCacheColorHint(Color.TRANSPARENT);
        adapter = new ImageAdapter(this, mImgsPaths);
        imageList.setAdapter(adapter);
    }

    private void removeImage (String path) {

        Photo imageToRemove = null;

        for (Photo image : Images)
        {
            if (image.Path.equals(path)) {
                imageToRemove = image;
                break;
            }
        }

        if (imageToRemove != null) {
            Images.remove(imageToRemove);
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        try {
            ReloadImages();

            if (adView != null)
                adView.resume();
        } catch (Exception ex) {
            Log.e("Error on onResume, err: " + ex.getMessage());
        }
    }

    @Override
    public void onDestroy() {
        adapter.imageLoader.stopThread();
        imageList.setAdapter(null);

        if (adView != null)
            adView.destroy();

        super.onDestroy();
    }

    public void ShowConfirmDelete(View v) {
        if (!dialogIsOpen) {
            deleteView = v;

            new AlertDialog.Builder(this)
                    .setIcon(R.drawable.icon)
                    .setTitle(getString(R.string.routes_images_activity_confirmdelete_title))
                    .setMessage(getString(R.string.routes_images_activity_confirmdelete_msg))
                    .setPositiveButton(getString(android.R.string.yes), new DialogInterface.OnClickListener() {

                        public void onClick(DialogInterface dialog, int id) {
                            //Log.i(Consts.LOG_TAG, "Remove: " + ((ViewHolder)deleteView.getTag()).path);
                            if (RouteManager.GetInstance().RemoveRoutePhoto(((ViewHolder) deleteView.getTag()).path)) {
                                sendBroadcast(new Intent(Intent.ACTION_MEDIA_SCANNER_SCAN_FILE, Uri.parse(((ViewHolder) deleteView.getTag()).path)));
                            }

                            removeImage (((ViewHolder)deleteView.getTag()).path);
                            ReloadImages();

                            dialogIsOpen = false;
                        }

                    })
                    .setNegativeButton(getString(android.R.string.no), new DialogInterface.OnClickListener() {

                        public void onClick(DialogInterface dialog, int id) {
                            dialogIsOpen = false;
                        }

                    })
                    .show();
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
}

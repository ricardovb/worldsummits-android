package worldsummits.ramLabs.namespace;

import android.app.AlertDialog;
import android.app.Dialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.AsyncTask;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Message;
import android.os.SystemClock;
import android.preference.PreferenceManager;
import android.view.KeyEvent;
import android.view.View;
import android.view.View.OnClickListener;
import android.widget.ImageButton;
import android.widget.TextView;

import java.lang.ref.WeakReference;

import ramLabs.namespace.common.engines.GetFmmNewsTask;
import ramLabs.namespace.common.util.UITools;
import worldsummits.ramLabs.namespace.mvp.views.activities.BaseActivity;

public class FmmServicesActivity extends BaseActivity implements OnClickListener {

    private GetFmmNewsTask getNewsTask;

    private Handler mHandler;
    private Runnable mTimerTask;

    private int newsIdx = 0;
    private int newsSecs = 0;
    private int lastNewsClickedIdx = 0;

    private static String ParteDeAccidente = "http://worldsummits.fmm.es/";
    private static String Formacion = "http://worldsummits.fmm.es/index.php/cursos-de-montana.html";
    private static String Altitud = "http://fmm.electura.es/altitud/";
    private static String Facebook = "https://www.facebook.com/federacionmadrilenamontanismo";
    private static String Twitter = "https://twitter.com/FedMadMontana";

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_fmm_services);

        LoadFmmSettings();

        // attach event handler to dash buttons
        findViewById(R.id.dashboard_button_accidente).setOnClickListener(this);
        findViewById(R.id.dashboard_button_formacion).setOnClickListener(this);
        findViewById(R.id.dashboard_button_altitud).setOnClickListener(this);
        findViewById(R.id.dashboard_button_redessociales).setOnClickListener(this);
    }

    @Override
    public void onClick(View v) {
        switch (v.getId()) {
            case R.id.dashboard_button_accidente:
                ShowUrl(ParteDeAccidente);
                break;
            case R.id.dashboard_button_formacion:
                ShowUrl(Formacion);
                break;
            case R.id.dashboard_button_altitud:
                ShowUrl(Altitud);
                break;
            case R.id.dashboard_button_redessociales:
                ShowRedesSociales();
                break;
            default:
                break;
        }
    }

    private void ShowUrl(String url) {
        try {
            Intent i = new Intent(Intent.ACTION_VIEW);
            i.setData(Uri.parse(url));
            startActivity(i);
        } catch (Exception ex) {
//			 Log.e(Consts.LOG_TAG, "Error on ShowRedesSociales,  " + ex.getMessage());
        }
    }

    private void ShowRedesSociales() {
        try {
            // Create custom dialog object
            final Dialog dialog = new Dialog(this);
            dialog.setCanceledOnTouchOutside(false);
            // Include dialog.xml file
            dialog.setContentView(R.layout.dialog);
            // Set dialog title
            dialog.setTitle(getString(R.string.fmm_redessociales));

            dialog.show();

            ImageButton fButton = (ImageButton) dialog.findViewById(R.id.imageButtonF);
            // if decline button is clicked, close the custom dialog
            fButton.setOnClickListener(new OnClickListener() {
                @Override
                public void onClick(View v) {
                    ShowUrl(Facebook);
                    UITools.DismissDialog(dialog);
                }
            });

            ImageButton tButton = (ImageButton) dialog.findViewById(R.id.imageButtonT);
            // if decline button is clicked, close the custom dialog
            tButton.setOnClickListener(new OnClickListener() {
                @Override
                public void onClick(View v) {
                    ShowUrl(Twitter);
                    UITools.DismissDialog(dialog);
                }
            });
        } catch (Exception ex) {
            //Log.e(TAG, "Error on ShowRedesSociales,  " + ex.getMessage());
        }
    }

    @Override
    public void onResume() {
        super.onResume();

        UpdateFmmNews();
    }

    @Override
    public void onPause() {
        super.onPause();

        if (getNewsTask != null)
            getNewsTask.cancel(true);

        DisableTimer();
    }

    private void UpdateFmmNews() {
        try {
            if (GetFmmNewsTask.LastResult == null) {
                ((TextView) findViewById(R.id.textViewNews)).setText(getString(R.string.expansions_activity_gettinginfo));
                GetFmmNewsTaskHandler newsHandler = new GetFmmNewsTaskHandler(this);
                getNewsTask = new GetFmmNewsTask(newsHandler);
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.HONEYCOMB) {
                    getNewsTask.executeOnExecutor(AsyncTask.THREAD_POOL_EXECUTOR, (Void) null);
                } else {
                    getNewsTask.execute((Void) null);
                }
            } else {
                EnableTimer();
            }
        } catch (Exception ex) {
            //Log.e("DEBUG", "UpdateFmmNews handleMessage error: " + ex.getMessage());
        }
    }

    static class GetFmmNewsTaskHandler extends Handler {
        private final WeakReference<FmmServicesActivity> mThis;

        GetFmmNewsTaskHandler(FmmServicesActivity _this) {
            mThis = new WeakReference<>(_this);
        }

        @Override
        public void handleMessage(Message msg) {
            try {
                FmmServicesActivity _this = mThis.get();
                if (_this != null) {

                    if (msg.what == 0) {
//		        		 Log.e("DEBUG", "GetFmmNewsTaskHandler handleMessage msg.what == 0.");
                        _this.SetNewUrls();
                        _this.EnableTimer();
                    } else if (msg.what == -1) {
//		        		 Log.e("DEBUG", "GetFmmNewsTaskHandler handleMessage msg.what == -1.");
                        _this.StatusResultFailed();
                    }
                }
            } catch (Exception ex) {
                //Log.e("DEBUG", "GetFmmNewsTaskHandler handleMessage error: " + ex.getMessage());
            }
        }
    }

    private void StatusResultFailed() {
        ((TextView) findViewById(R.id.textViewNews)).setText("Sin conexión...");
    }

    private void SetNewUrls() {
        boolean hasChanges = false;

        if ((!GetFmmNewsTask.ParteDeAccidente.isEmpty()) && (!ParteDeAccidente.equals(GetFmmNewsTask.ParteDeAccidente))) {
            ParteDeAccidente = GetFmmNewsTask.ParteDeAccidente;
            hasChanges = true;
        }

        if ((!GetFmmNewsTask.Formacion.isEmpty()) && (!Formacion.equals(GetFmmNewsTask.Formacion))) {
            Formacion = GetFmmNewsTask.Formacion;
            hasChanges = true;
        }

        if ((!GetFmmNewsTask.Altitud.isEmpty()) && (!Altitud.equals(GetFmmNewsTask.Altitud))) {
            Altitud = GetFmmNewsTask.Altitud;
            hasChanges = true;
        }

        if ((!GetFmmNewsTask.Facebook.isEmpty()) && (!Facebook.equals(GetFmmNewsTask.Facebook))) {
            Facebook = GetFmmNewsTask.Facebook;
            hasChanges = true;
        }

        if ((!GetFmmNewsTask.Twitter.isEmpty()) && (!Twitter.equals(GetFmmNewsTask.Twitter))) {
            Twitter = GetFmmNewsTask.Twitter;
            hasChanges = true;
        }

        if (hasChanges)
            SaveFmmSettings();
    }

    private void SaveFmmSettings() {
        try {
            SharedPreferences sharedPrefs = PreferenceManager.getDefaultSharedPreferences(getApplicationContext());
            SharedPreferences.Editor editor = sharedPrefs.edit();

            editor.putString("ParteDeAccidente", ParteDeAccidente);
            editor.putString("Formacion", Formacion);
            editor.putString("Altitud", Altitud);
            editor.putString("Facebook", Facebook);
            editor.putString("Twitter", Twitter);

            editor.apply();
        } catch (Exception ex) {
            //Log.e(TAG, "SaveFmmSettings Error: " + ex.getMessage());
        }
    }

    private void LoadFmmSettings() {
        // Load preferences
        try {
            SharedPreferences sharedPrefs = PreferenceManager.getDefaultSharedPreferences(getApplicationContext());
            ParteDeAccidente = sharedPrefs.getString("ParteDeAccidente", ParteDeAccidente);
            Formacion = sharedPrefs.getString("Formacion", Formacion);
            Altitud = sharedPrefs.getString("Altitud", Altitud);
            Facebook = sharedPrefs.getString("Facebook", Facebook);
            Twitter = sharedPrefs.getString("Twitter", Twitter);
        } catch (Exception ex) {
            //Log.e(TAG, "LoadFmmSettings Error: " + ex.getMessage());
        }
    }

    private void EnableTimer() {
//    	Log.i("DEBUG", "FmmServicesActivity EnableTimer");

        //Create timer
        if ((mTimerTask == null) && (GetFmmNewsTask.LastResult != null)) {
            if (GetFmmNewsTask.LastResult.News.size() > 0) {
                mHandler = new Handler();

                newsIdx = 0;
                newsSecs = 0;

                ((TextView) findViewById(R.id.textViewNews)).setText(GetFmmNewsTask.LastResult.News.get(0).Text);

                findViewById(R.id.textViewNews).setOnClickListener(new View.OnClickListener() {

                    @Override
                    public void onClick(View v) {
                        ShowNewsDialog(newsIdx);
                    }

                });

                // Prepares view updates
                mTimerTask = new Runnable() {
                    public void run() {
                        try {
                            if (newsSecs > 4) {
                                newsIdx = (newsIdx + 1) % GetFmmNewsTask.LastResult.News.size();
                                newsSecs = 0;
                                ((TextView) findViewById(R.id.textViewNews)).setText(GetFmmNewsTask.LastResult.News.get(newsIdx).Text);
                            } else
                                newsSecs++;

                            mHandler.postAtTime(this, SystemClock.uptimeMillis() + 1000);
                        } catch (Exception ex) {
//						    	Log.e("DEBUG", "Error on mTimerTask,  " + ex.getMessage());
                        }
                    }
                };

                mTimerTask.run();
            } else
                StatusResultFailed();
        }
    }

    private void DisableTimer() {
        //Log.i(TAG, "TrackerActivity DisableTimer");
        if (mTimerTask != null) {
            mHandler.removeCallbacks(mTimerTask);
            mTimerTask = null;
        }
    }

    private void ShowNewsDialog(int idx) {
        lastNewsClickedIdx = idx;
        new AlertDialog.Builder(this)
                .setTitle(GetFmmNewsTask.LastResult.News.get(lastNewsClickedIdx).Text)
                .setMessage(GetFmmNewsTask.LastResult.News.get(lastNewsClickedIdx).Description.replaceAll("&nbsp;", " "))
                .setPositiveButton("Ver noticia", new DialogInterface.OnClickListener() {

                    public void onClick(DialogInterface dialog, int id) {
                        ShowUrl(GetFmmNewsTask.LastResult.News.get(lastNewsClickedIdx).Link);
                    }

                })
                .setNegativeButton("Cerrar", new DialogInterface.OnClickListener() {

                    public void onClick(DialogInterface dialog, int id) {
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
    }
}

package worldsummits.ramLabs.namespace;

import android.app.Application;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.StrictMode;
import android.preference.PreferenceManager;

import com.google.android.gms.analytics.GoogleAnalytics;
import com.google.android.gms.analytics.Tracker;
import com.karumi.dexter.Dexter;

import java.util.Calendar;

import ramLabs.namespace.common.engines.ExpansionsManager;
import ramLabs.namespace.common.engines.WorldSummitsAPI;
import ramLabs.namespace.common.engines.location.PointOfInterestMgr;
import ramLabs.namespace.common.util.AndroidUtils;
import ramLabs.namespace.common.util.Log;
import ramLabs.namespace.common.util.Metrics;
import ramLabs.namespace.common.util.ResourcesTool;

public class WSApplication extends Application {
    public static Context AppContext = null;
    public static SharedPreferences AppSharedPrefs = null;
    private static WSApplication _thisApplication;
    private static long startupMillis = 0;

    public static WSApplication getApplication() {
        return _thisApplication;
    }

    public static long getStartupMillis ()
    {
        return startupMillis;
    }

    private Tracker mTracker;

    @Override
    public void onCreate() {
        super.onCreate();

        _thisApplication = this;
        startupMillis = Calendar.getInstance().getTimeInMillis();

        Metrics.PACKAGE = Consts.PACKAGE;
        Metrics.LOG_TAG = Consts.LOG_TAG;

        //Avoid FileUriExposedException ... From https://stackoverflow.com/questions/38200282/android-os-fileuriexposedexception-file-storage-emulated-0-test-txt-exposed
        StrictMode.VmPolicy.Builder builder = new StrictMode.VmPolicy.Builder();
        StrictMode.setVmPolicy(builder.build());

        // Initialize the singletons so their instances
        // are bound to the application process.
        initSingletons();

        initDexter();
    }

    private void initSingletons() {
        // Initialize requiered WorldSummits engines
        AppContext = getApplicationContext();
        AppSharedPrefs = PreferenceManager.getDefaultSharedPreferences(AppContext);

        InitResourcesTool();

        Log.Prepare();
        Log.i("WSApplication Starting!!");

        WorldSummitsAPI.GetInstance();
        ExpansionsManager.getInstance(null);
        PointOfInterestMgr.GetInstance();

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
                R.drawable.batterysave,
                R.drawable.batterysave_enabled,
                R.drawable.poilist,
                R.drawable.search_poi,
                R.string.app_name,
                R.string.app_cust_panel_view_altitudetxt,
                R.string.app_main_photo_folder,
                R.string.routenavigatoractivity_distance,
                R.string.routenavigatoractivity_continuewalking,
                R.string.routenavigatoractivity_turnleft,
                R.string.routenavigatoractivity_turnright,
                R.string.routenavigatoractivity_routestart,
                R.string.app_cust_panel_view_calibratingtxt,
                R.string.app_cust_panel_view_calibratehelptxt);
    }

    @Override
    public void onTerminate() {
        super.onTerminate();
        Log.i("WSApplication Stopping!!");
    }

    private void initDexter() {
        if (AndroidUtils.mustCheckPermissions())
            Dexter.initialize(this);
    }

    /**
     * Gets the default {@link Tracker} for this {@link Application}.
     *
     * @return tracker
     */
    synchronized public Tracker getDefaultTracker() {
        if (mTracker == null) {
            GoogleAnalytics analytics = GoogleAnalytics.getInstance(this);
            // To enable debug logging use: adb shell setprop log.tag.GAv4 DEBUG
            mTracker = analytics.newTracker(R.xml.global_tracker);
        }
        return mTracker;
    }
}
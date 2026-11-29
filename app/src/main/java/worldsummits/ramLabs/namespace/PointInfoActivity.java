package worldsummits.ramLabs.namespace;

import android.os.Bundle;

import ramLabs.namespace.common.entities.PointOfInterest;
//import android.util.Log;

public class PointInfoActivity extends WebActivity {

    public static PointOfInterest PoiToShow;

    @Override
    public void loadUrl() {
        // Load a page
        Bundle extras = getIntent().getExtras();
        if (extras != null)
            webView.loadUrl(Consts.NAMESPACE + getString(R.string.app_poi_url, extras.getString("ascentdedPoiName"), extras.getString("ascentdedPoiId")));
        else
            webView.loadUrl(Consts.NAMESPACE + getString(R.string.app_poi_url, PoiToShow.Name, PoiToShow.Id));
    }
}

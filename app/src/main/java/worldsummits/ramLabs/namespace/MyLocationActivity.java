package worldsummits.ramLabs.namespace;

import android.location.Location;
import android.os.Bundle;
import android.view.View;
import android.view.View.OnClickListener;
import android.widget.EditText;

import ramLabs.namespace.common.engines.LocationEngine;
import worldsummits.ramLabs.namespace.mvp.views.activities.BaseActivity;

public class MyLocationActivity extends BaseActivity {

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.mylocation_activity);

        if (LocationEngine.Location != null) {
            if (LocationEngine.CoordinateType) {
                ((EditText) findViewById(R.id.editTextLat)).setText(Location.convert(LocationEngine.Location.getLatitude(), Location.FORMAT_SECONDS));
                ((EditText) findViewById(R.id.editTextLon)).setText(Location.convert(LocationEngine.Location.getLongitude(), Location.FORMAT_SECONDS));
            } else {
                ((EditText) findViewById(R.id.editTextLat)).setText(((Double) LocationEngine.Location.getLatitude()).toString());
                ((EditText) findViewById(R.id.editTextLon)).setText(((Double) LocationEngine.Location.getLongitude()).toString());
            }

            ((EditText) findViewById(R.id.editTextAlt)).setText(((Integer) (int) LocationEngine.Location.getAltitude()).toString());
        } else {
            ((EditText) findViewById(R.id.editTextLat)).setText(getString(R.string.app_main_location_notavaliable));
            ((EditText) findViewById(R.id.editTextLon)).setText(getString(R.string.app_main_location_notavaliable));
            ((EditText) findViewById(R.id.editTextAlt)).setText(getString(R.string.app_main_location_notavaliable));
        }

        findViewById(R.id.buttonRefreshBack).setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                finish();
            }
        });
    }

}

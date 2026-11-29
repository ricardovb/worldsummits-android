package worldsummits.ramLabs.namespace;

import android.location.Location;
import android.os.Bundle;
import android.view.View;
import android.view.View.OnClickListener;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import butterknife.BindView;
import butterknife.ButterKnife;
import ramLabs.namespace.common.engines.LocationEngine;
import ramLabs.namespace.common.util.UITools;
import worldsummits.ramLabs.namespace.mvp.views.activities.BaseActivity;

//import android.util.Log;

public class SetLocationManualActivity extends BaseActivity {

    public static Location Location;
    @BindView(R.id.editTextSetLat)
    EditText editTextSetLat;
    @BindView(R.id.editTextSetLon)
    EditText editTextSetLon;
    @BindView(R.id.editTextSetAlt)
    EditText editTextSetAlt;
    @BindView(R.id.buttonSetLocationOnError)
    Button buttonSetLocationOnError;
    @BindView(R.id.buttonSetLocBack)
    Button buttonSetLocBack;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.setlocation_manual_activity);
        ButterKnife.bind(this);

        if (LocationEngine.CoordinateType) {
            editTextSetLat.setText(android.location.Location.convert(Double.parseDouble(getString(R.string.app_main_location_deflocation_lat)), android.location.Location.FORMAT_SECONDS));
            editTextSetLon.setText(android.location.Location.convert(Double.parseDouble(getString(R.string.app_main_location_deflocation_long)), android.location.Location.FORMAT_SECONDS));
        } else {
            editTextSetLat.setText(getString(R.string.app_main_location_deflocation_lat));
            editTextSetLon.setText(getString(R.string.app_main_location_deflocation_long));
        }

        editTextSetAlt.setText(getString(R.string.app_main_location_deflocation_alt));

        buttonSetLocationOnError.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {

                try {
                    Location tmpLoc = new Location("");

                    try {
                        if (LocationEngine.CoordinateType) {
                            tmpLoc.setLatitude(android.location.Location.convert(editTextSetLat.getText().toString().replace(",", ".")));
                        } else {
                            tmpLoc.setLatitude(Double.parseDouble(editTextSetLat.getText().toString().replace(",", ".")));
                        }
                    } catch (Exception ex) {
                        UITools.Alert(SetLocationManualActivity.this, getString(R.string.app_main_location_seterror_title), getString(R.string.app_main_location_seterror_lat));
                        return;
                    }

                    try {
                        if (LocationEngine.CoordinateType) {
                            tmpLoc.setLongitude(android.location.Location.convert(editTextSetLon.getText().toString().replace(",", ".")));
                        } else {
                            tmpLoc.setLongitude(Double.parseDouble(editTextSetLon.getText().toString().replace(",", ".")));
                        }
                    } catch (Exception ex) {
                        UITools.Alert(SetLocationManualActivity.this, getString(R.string.app_main_location_seterror_title), getString(R.string.app_main_location_seterror_long));
                        return;
                    }

                    try {
                        tmpLoc.setAltitude(Double.parseDouble(editTextSetAlt.getText().toString().replace(",", ".")));
                    } catch (Exception ex) {
                        UITools.Alert(SetLocationManualActivity.this, getString(R.string.app_main_location_seterror_title), getString(R.string.app_main_location_seterror_alt));
                        return;
                    }

                    Toast.makeText(SetLocationManualActivity.this, getString(R.string.app_main_msg_preparing_view), Toast.LENGTH_LONG).show();
                    Location = tmpLoc;
                    finish();
                } catch (Exception ex) {
                    //Log.e(TAG, "buttonSetLocationOnError Error: " + ex.getMessage());
                    UITools.Alert(SetLocationManualActivity.this, getString(R.string.app_main_location_seterror_title), getString(R.string.app_main_location_seterror));
                }
            }
        });

        buttonSetLocBack.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                finish();
            }
        });
    }
}

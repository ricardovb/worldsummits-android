package worldsummits.ramLabs.namespace;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.view.View;
import android.view.View.OnClickListener;
import android.widget.CheckBox;

import worldsummits.ramLabs.namespace.mvp.views.activities.BaseActivity;

////import android.util.Log;

public class DisclaimerActivity extends BaseActivity {

    ////private static final String TAG = "CimasEspana";

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.disclaimer);

        findViewById(R.id.buttonContinue).setOnClickListener(new OnClickListener() {
            public void onClick(View v) {

                try {
                    try {
                        boolean showDisclaimer = ((CheckBox) findViewById(R.id.checkShowDisclaimerAgain)).isChecked();

                        SharedPreferences sharedPrefs = PreferenceManager.getDefaultSharedPreferences(getApplicationContext());
                        SharedPreferences.Editor editor = sharedPrefs.edit();
                        editor.putBoolean("mustShowDisclaimer", showDisclaimer);
                        editor.apply();

                        ////Log.i(TAG, "MustShowDisclaimer saved: " + showDisclaimer);
                    } catch (Exception ex) {
                        ////Log.e(TAG, "buttonContinue save settings Error: " + ex.getMessage());
                    }

                    setResult(RESULT_OK, getIntent());
                    finish();
                } catch (Exception ex) {
                    ////Log.e(TAG, "buttonContinue Error: " + ex.getMessage());
                }

            }
        });

        findViewById(R.id.buttonSettings).setOnClickListener(new OnClickListener() {
            public void onClick(View v) {

                try {
                    Intent settingsIntent = new Intent(getBaseContext(), SettingsActivity.class);
                    startActivityForResult(settingsIntent, 1);
                } catch (Exception ex) {
                    ////Log.e(TAG, "buttonSettings Error: " + ex.getMessage());
                }

            }
        });

    }

}

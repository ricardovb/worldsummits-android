package worldsummits.ramLabs.namespace;

import android.app.Activity;
import android.os.Bundle;
import android.preference.PreferenceActivity;
import android.view.Menu;
import android.view.MenuItem;

public class TrackerSettingsActivity extends PreferenceActivity {

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        addPreferencesFromResource(R.xml.trackerpreferences);
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        menu.add(Menu.NONE, 0, 0, getString(R.string.settings_activity_btnsave));
        menu.add(Menu.NONE, 1, 1, getString(R.string.back));
        return super.onCreateOptionsMenu(menu);
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        switch (item.getItemId()) {
            case 0:
                setResult(Activity.RESULT_OK);
                finish();
                return true;
            case 1:
                setResult(Activity.RESULT_CANCELED);
                finish();
                return true;
        }
        return false;
    }
}

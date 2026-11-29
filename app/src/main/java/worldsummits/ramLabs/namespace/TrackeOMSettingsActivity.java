package worldsummits.ramLabs.namespace;

import android.app.Activity;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.preference.ListPreference;
import android.preference.PreferenceActivity;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import java.util.HashMap;
import java.util.Locale;

import ramLabs.namespace.common.offlineMaps.OfflineMapsMgr;
import ramLabs.namespace.common.util.Log;

public class TrackeOMSettingsActivity extends PreferenceActivity {

    // Preference Keys
    public static final String KEY_PREF_MAPTYPE = "offlineMaps_MapType";
    public static final String KEY_PREF_MAPQUALITY = "offlineMaps_MapQuality";

    public static HashMap<String, String> AvailableMaps;

    private String selectedMapType;
    private String selectedMapQuality;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        try {
            super.onCreate(savedInstanceState);
            addPreferencesFromResource(R.xml.trackerompreferences);

            // Get default values
            selectedMapType = OfflineMapsMgr.GetSelectedMapType();
            selectedMapQuality = "MEDIUM";

            LoadFromLocal();

            setOfflineMaps_MapType((ListPreference)findPreference(KEY_PREF_MAPTYPE));
            setOfflineMaps_MapQuality((ListPreference)findPreference(KEY_PREF_MAPQUALITY));

            setContentView(R.layout.offlinemaps_settings);

            ShowSize();

            Button buttonRemoveAll = ((Button) findViewById(R.id.btnRemoveAll));
            buttonRemoveAll.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    OfflineMapsMgr.GetInstance().RemoveAllMaps();
                    ShowSize();
                }
            });
        } catch (Exception ex) {
            Log.e("TrackeOMSettingsActivity.onCreate Error: ", ex);
        }
    }

    private void setOfflineMaps_MapType(ListPreference pref) {

        if ((pref == null) || AvailableMaps == null)
        {
            return;
        }

        pref.setOnPreferenceChangeListener((preference, newValue) -> {
            selectedMapType = (String) newValue;
            SaveOnLocal();
            OfflineMapsMgr.SetSelectedMapType(selectedMapType, selectedMapQuality);
            return true;
        });

        String[] keyArray = AvailableMaps.keySet().toArray(new String[0]);
        String[] valArray = AvailableMaps.values().toArray(new String[0]);

        pref.setEntries(valArray);
        pref.setEntryValues(keyArray);

        final String selectedKey = OfflineMapsMgr.GetSelectedMapType();

        for (int i = 0; i < keyArray.length; i++) {
            if(selectedKey.equals(keyArray[i])) {
                pref.setValueIndex(i);
                return;
            }
        }
    }

    private void setOfflineMaps_MapQuality(ListPreference pref) {

        if (pref == null)
        {
            return;
        }

        pref.setOnPreferenceChangeListener((preference, newValue) -> {
            selectedMapQuality = (String) newValue;
            SaveOnLocal();
            OfflineMapsMgr.SetSelectedMapType(selectedMapType, selectedMapQuality);
            return true;
        });
    }

    private void ShowSize() {
        ((TextView) findViewById(R.id.textSize)).setText(getBaseContext().getString(R.string.app_om_dirsize, String.format(Locale.getDefault(), "%.1f", ((float) OfflineMapsMgr.GetInstance().GetSizeInBytes() / 1048576))));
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

    @Override
    protected void onDestroy() {
        super.onDestroy();

        if (AvailableMaps != null) {
            AvailableMaps.clear();
            AvailableMaps = null;
        }
    }

    private void SaveOnLocal() {
        try {
            SharedPreferences.Editor editor = WSApplication.AppSharedPrefs.edit();

            editor.putString(KEY_PREF_MAPTYPE, selectedMapType);
            editor.putString(KEY_PREF_MAPQUALITY, selectedMapQuality);

            editor.apply();
        } catch (Exception ex) {
            Log.e("SaveOnLocal Error: ", ex);
        }
    }

    public void LoadFromLocal() {
        try {
            selectedMapType = WSApplication.AppSharedPrefs.getString(KEY_PREF_MAPTYPE, selectedMapType);
            selectedMapQuality = WSApplication.AppSharedPrefs.getString(KEY_PREF_MAPQUALITY, selectedMapQuality);
        } catch (Exception ex) {
            Log.e("LoadFromLocal Error: ", ex);
        }
    }
}

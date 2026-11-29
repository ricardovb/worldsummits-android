package ramLabs.namespace.common.engines;

import android.content.SharedPreferences;
import android.os.AsyncTask;
import android.os.Handler;
import android.os.Message;
import android.preference.PreferenceManager;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.List;

import ramLabs.namespace.common.entities.Ascent;
import ramLabs.namespace.common.util.ArrayTools;
import worldsummits.ramLabs.namespace.WSApplication;

public class AscendedPoisManager {

    private GetAscentsHandler getAscentsHandler;

    private List<String> AscendedPointIds = new ArrayList<>();
    private long _last_AscendedPointIds_Refresh = 0;

    public List<Ascent> PendingAscents;

    private static AscendedPoisManager _instance = null;

    private AscendedPoisManager() {
        LoadFromLocal();
    }

    public static AscendedPoisManager GetInstance() {
        if (_instance == null)
            _instance = new AscendedPoisManager();

        return _instance;
    }

    public void Refresh(String ticket) {
        try {
            if ((_last_AscendedPointIds_Refresh + 3600000) < Calendar.getInstance().getTimeInMillis()) {
                if ((ticket != null) && (!ticket.equals(""))) {
                    if (getAscentsHandler == null)
                        getAscentsHandler = new GetAscentsHandler(this);

                    GetAscentsTask getAscentsTask = new GetAscentsTask(ticket, getAscentsHandler);
                    getAscentsTask.executeOnExecutor(AsyncTask.THREAD_POOL_EXECUTOR);
                }
            }

        } catch (Exception ex) {
            //Log.e(TAG, "Error on ReloadAscendedPoints,  " + ex.getMessage());
        }
    }

    public boolean IsPoiAscended(String poiId) {
        return AscendedPointIds != null && AscendedPointIds.contains(poiId);

    }

    private void SetAscendedPoints() {
        try {
            if (GetAscentsTask.AscendedPointIds != null) {
                AscendedPointIds = GetAscentsTask.AscendedPointIds;
                _last_AscendedPointIds_Refresh = Calendar.getInstance().getTimeInMillis();
                GetAscentsTask.AscendedPointIds = null;
                getAscentsHandler = null;

                SaveOnLocal();
            }
        } catch (Exception ex) {
            //Log.e(TAG, "Error on SetAscendedPoints,  " + ex.getMessage());
        }
    }

    public void Clear() {
        _last_AscendedPointIds_Refresh = 0;
    }

    private void LoadFromLocal() {
        try {
            SharedPreferences sharedPrefs = PreferenceManager.getDefaultSharedPreferences(WSApplication.AppContext);

            AscendedPointIds = new ArrayList<>(Arrays.asList(ArrayTools.loadArray(sharedPrefs, "ascendedPointIds")));

            PendingAscents = new ArrayList<>();
            List<String> jsonAscents = new ArrayList<>(Arrays.asList(ArrayTools.loadArray(sharedPrefs, "pendingAscents")));

            for (String jsonAscent : jsonAscents) {
                Ascent ascent = Ascent.Import(jsonAscent);
                if (ascent != null)
                    PendingAscents.add(ascent);
            }
        } catch (Exception ex) {
            //Log.e(TAG, "LoadFromLocal Error: " + ex.getMessage());
        }
    }

    private void SaveOnLocal() {
        try {
            SharedPreferences sharedPrefs = PreferenceManager.getDefaultSharedPreferences(WSApplication.AppContext);
            SharedPreferences.Editor editor = sharedPrefs.edit();

            ArrayTools.SaveArray(editor, AscendedPointIds.toArray(new String[AscendedPointIds.size()]), "ascendedPointIds");

            editor.apply();
        } catch (Exception ex) {
            //Log.e(TAG, "SaveOnLocal Error: " + ex.getMessage());
        }
    }

    static class GetAscentsHandler extends Handler {
        private final WeakReference<AscendedPoisManager> mThis;

        GetAscentsHandler(AscendedPoisManager _this) {
            mThis = new WeakReference<>(_this);
        }

        @Override
        public void handleMessage(Message msg) {
            try {
                AscendedPoisManager _this = mThis.get();
                if (_this != null) {

                    if (msg.what == 0) {
                        _this.SetAscendedPoints();
                    }

                }
            } catch (Exception ex) {
                //Log.e(TAG, "GetAscentsHandler handleMessage error: " + ex.getMessage());
            }
        }
    }

    public boolean AddPendingAscent(Ascent ascent) //Changed: 3.1
    {
        try {
            for (Ascent tmpAscent : PendingAscents) {
                if (tmpAscent.Id.equals(ascent.Id))
                    return false;

                if (tmpAscent.PointId.equals(ascent.PointId)) //Changed: 3.1
                {
                    if ((tmpAscent.Milis + 1800000) > ascent.Milis) // Look if passed at least 30 mins
                        return false;
                }
            }

            final String jsonAscent = ascent.Export();
            if (!jsonAscent.equals("")) {
                PendingAscents.add(ascent);

                SharedPreferences sharedPrefs = PreferenceManager.getDefaultSharedPreferences(WSApplication.AppContext);

                List<String> jsonPendingAscents = new ArrayList<>(Arrays.asList(ArrayTools.loadArray(sharedPrefs, "pendingAscents")));

                jsonPendingAscents.add(ascent.Export());

                SharedPreferences.Editor editor = sharedPrefs.edit();
                ArrayTools.SaveArray(editor, jsonPendingAscents.toArray(new String[jsonPendingAscents.size()]), "pendingAscents");
                editor.apply();

                return true;
            }
        } catch (Exception ex) {
            //Log.e(TAG, "AddPendingAscent Error: " + ex.getMessage());
        }

        return false;
    }

    public void RemovePendingAscent(String ascentId) {
        try {
            Ascent foundAscent = null;

            for (Ascent tmpAscent : PendingAscents) {
                if (tmpAscent.Id.equals(ascentId)) {
                    foundAscent = tmpAscent;
                    break;
                }
            }

            if (foundAscent != null) {
                String oldJsonAscent = "";

                SharedPreferences sharedPrefs = PreferenceManager.getDefaultSharedPreferences(WSApplication.AppContext);
                List<String> jsonPendingAscents = new ArrayList<>(Arrays.asList(ArrayTools.loadArray(sharedPrefs, "pendingAscents")));

                for (String tmpJsonAscent : jsonPendingAscents) {
                    final Ascent tmpAscent2 = Ascent.Import(tmpJsonAscent);
                    if ((tmpAscent2 != null) && tmpAscent2.Id.equals(foundAscent.Id)) {
                        oldJsonAscent = tmpJsonAscent;
                        break;
                    }
                }

                if (!oldJsonAscent.equals("")) {
                    jsonPendingAscents.remove(oldJsonAscent);

                    SharedPreferences.Editor editor = sharedPrefs.edit();
                    ArrayTools.SaveArray(editor, jsonPendingAscents.toArray(new String[jsonPendingAscents.size()]), "pendingAscents");
                    editor.apply();

                    PendingAscents.remove(foundAscent);
                }

                System.gc();
            }
        } catch (Exception ex) {
            //Log.e(TAG, "RemovePendingAscent Error: " + ex.getMessage());
        }
    }

    public Ascent GetPendingAscent(String ascentId) {
        try {
            for (Ascent tmpAscent : PendingAscents) {
                if (tmpAscent.Id.equals(ascentId)) {
                    return tmpAscent;
                }
            }
        } catch (Exception ex) {
            //Log.e(TAG, "GetPendingAscent Error: " + ex.getMessage());
        }

        return null;
    }
}

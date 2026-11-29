package ramLabs.namespace.common.engines;

import android.content.SharedPreferences;
import android.os.AsyncTask;
import android.os.Handler;
import android.os.Message;

import java.lang.ref.WeakReference;
import java.util.Calendar;

import ramLabs.namespace.common.billing.Inventory;
import ramLabs.namespace.common.billing.SkuDetails;
import ramLabs.namespace.common.engines.location.PointOfInterestMgr;
import ramLabs.namespace.common.entities.UserExpansion;
import ramLabs.namespace.common.util.Log;
import ramLabs.namespace.common.util.Metrics;
import worldsummits.ramLabs.namespace.WSApplication;

public class ExpansionsManager {

    private long _lastExpansions_Refresh = 0;
    private GetExpansionsHandler getExpansionsHandler;

    private static ExpansionsManager _instance = null;

    //public String RefugesTag = "android.test.purchased";
    public final String WSProTag = Metrics.PACKAGE + ".wspro";
    public final String QuarterSufix = "_trimestral";
    public final String AnnualSufix = "_year";

    public String WSProPrice = "";
    public String WSProQuarterPrice = "";
    public String WSProAnnualPrice = "";

    private boolean WSProAvalible = false;
    private boolean WSProQuarterAvalible = false;
    private boolean WSProAnnualAvalible = false;
    private long WSProMilis = 0;

    public final String RefugesTag = Metrics.PACKAGE + ".refuges";
    private boolean RefugesAvalible = false;
    private long RefugesMilis = 0;

    public final String NoAdsTag = Metrics.PACKAGE + ".noads";
    private boolean NoAdsAvalible = false;
    private long NoAdsMilis = 0;

    public final String EmergencyReturnTag = Metrics.PACKAGE + ".emergencyreturn";
    private boolean EmergencyReturnAvalible = false;
    private long EmergencyReturnMilis = 0;

    private long IsFederatedFMMMilis = 0;

    private Handler _wsApiHandler;

    private ExpansionsManager() {
        loadFromLocal();
    }

    public static ExpansionsManager getInstance(Handler wsApiHandler) {
        if (_instance == null)
            _instance = new ExpansionsManager();

        if (wsApiHandler != null)
            _instance._wsApiHandler = wsApiHandler;

        return _instance;
    }

    public void refresh(String ticket) {
        try {
            if ((_lastExpansions_Refresh + 1800000) < Calendar.getInstance().getTimeInMillis()) {
                if ((ticket != null) && (!ticket.equals(""))) {
                    if (getExpansionsHandler == null)
                        getExpansionsHandler = new GetExpansionsHandler(this);

                    GetExpansionsTask getExpansionsTask = new GetExpansionsTask(ticket, getExpansionsHandler);
                    getExpansionsTask.executeOnExecutor(AsyncTask.THREAD_POOL_EXECUTOR);
                }
            }
        } catch (Exception ex) {
            Log.e("Error on ReloadUserExpansions,  ", ex);
        }
    }

    public void clear() {
        _lastExpansions_Refresh = 0;
    }

    private void setUserExpansions(UserExpansion[] userExpansions) {
        try {
            if (userExpansions != null) {
                _lastExpansions_Refresh = Calendar.getInstance().getTimeInMillis();

                for (UserExpansion uExpansion : userExpansions) {
                    setAvaliable(uExpansion.Tag, uExpansion.Milis);
                }

                saveMilisOnLocal();

                if (_wsApiHandler != null)
                    _wsApiHandler.sendEmptyMessage(10);
            }
        } catch (Exception ex) {
            Log.e("Error on setUserExpansions,  ", ex);
        }
    }

    static class GetExpansionsHandler extends Handler {
        private final WeakReference<ExpansionsManager> mThis;

        GetExpansionsHandler(ExpansionsManager _this) {
            mThis = new WeakReference<>(_this);
        }

        @Override
        public void handleMessage(Message msg) {
            try {
                ExpansionsManager _this = mThis.get();
                if (_this != null) {
                    if ((msg.what == 0) && (msg.getData() != null) && (msg.getData().containsKey("userExpansions"))) {
                        _this.setUserExpansions((UserExpansion[]) msg.getData().getSerializable("userExpansions"));
                    }
                }
            } catch (Exception ex) {
                Log.e("GetExpansionsHandler handleMessage error: ", ex);
            }
        }
    }

    public String getBoughtExpansions() {
        String json = "";

        if (WSProAnnualAvalible) {
            json += "wspro_year|";
        } else if (WSProQuarterAvalible) {
            json += "wspro_trimestral|";
        } else if (WSProAvalible) {
            json += "wspro|";
        }

        if (RefugesAvalible)
            json += "refuges|";

        if (NoAdsAvalible)
            json += "noads|";

        if (EmergencyReturnAvalible)
            json += "emergencyreturn";
        else if (!json.isEmpty())
            json = json.substring(0, json.length() - 1);

        return json;
    }

    public boolean isWSProActive() {
        return WSProAvalible || (isRefugesActive() && isNoAdsActive() && isEmergencyReturnActive()) || WSProMilis > Calendar.getInstance().getTimeInMillis();
    }

    private boolean isWSProActive2() {
        return WSProAvalible || WSProMilis > Calendar.getInstance().getTimeInMillis();
    }

    public boolean isRefugesActive() {
        return RefugesAvalible || isWSProActive2() || RefugesMilis > Calendar.getInstance().getTimeInMillis();
    }

    public boolean isNoAdsActive() {
        return NoAdsAvalible || isWSProActive2() || NoAdsMilis > Calendar.getInstance().getTimeInMillis();
    }

    public boolean isEmergencyReturnActive() {
        return EmergencyReturnAvalible || isWSProActive2() || EmergencyReturnMilis > Calendar.getInstance().getTimeInMillis();
    }

    public boolean isFederatedFMM() {
        return IsFederatedFMMMilis > Calendar.getInstance().getTimeInMillis();
    }

    public boolean isTypeAvaliable(int type, boolean isSuggested) {
        return (type == 0) || isSuggested || isRefugesActive();
    }

    public void setAvaliableExpansions(Inventory inv) {
        setAvaliable(WSProTag, inv.hasPurchase(WSProTag)
                || inv.hasPurchase(WSProTag + AnnualSufix)
                || inv.hasPurchase(WSProTag + QuarterSufix));

        WSProAnnualAvalible = WSProAnnualAvalible || inv.hasPurchase(WSProTag + AnnualSufix);
        WSProQuarterAvalible = WSProQuarterAvalible || inv.hasPurchase(WSProTag + QuarterSufix);

        setAvaliable(RefugesTag, inv.hasPurchase(RefugesTag));
        setAvaliable(NoAdsTag, inv.hasPurchase(NoAdsTag));
        setAvaliable(EmergencyReturnTag, inv.hasPurchase(EmergencyReturnTag));

        SkuDetails wsProDetails = inv.getSkuDetails(WSProTag);
        if ((wsProDetails != null)
                && (wsProDetails.getPrice() != null)
                && (!wsProDetails.getPrice().isEmpty())) {
            WSProPrice = wsProDetails.getPrice();
        }

        SkuDetails wsProQuarterDetails = inv.getSkuDetails(WSProTag + QuarterSufix);
        if ((wsProQuarterDetails != null)
                && (wsProQuarterDetails.getPrice() != null)
                && (!wsProQuarterDetails.getPrice().isEmpty())) {
            WSProQuarterPrice = wsProQuarterDetails.getPrice();
        }

        SkuDetails wsProAnnualDetails = inv.getSkuDetails(WSProTag + AnnualSufix);
        if ((wsProAnnualDetails != null)
                && (wsProAnnualDetails.getPrice() != null)
                && (!wsProAnnualDetails.getPrice().isEmpty())) {
            WSProAnnualPrice = wsProAnnualDetails.getPrice();
        }
    }

    public void setAvaliable(String tag, boolean avaliable) {
//		Log.i("PointOfInterestMgr.setAvaliable, tag: " + tag + ", avaliable: " + avaliable);

        if (tag.startsWith(WSProTag)) {
//			Log.i("PointOfInterestMgr.setAvaliable, WS PRO active!!");
            WSProAvalible = avaliable;

            WSProAnnualAvalible = WSProAnnualAvalible || tag.endsWith(AnnualSufix);
            WSProQuarterAvalible = WSProQuarterAvalible || tag.endsWith(QuarterSufix);

            saveOnLocal();
        } else if (tag.equals(RefugesTag)) {
//			Log.i("PointOfInterestMgr.setAvaliable, Refuges active!!");
            RefugesAvalible = avaliable;
            saveOnLocal();
        } else if (tag.equals(NoAdsTag)) {
//			Log.i("PointOfInterestMgr.setAvaliable, NoAds active!!");
            NoAdsAvalible = avaliable;
            saveOnLocal();
        } else if (tag.equals(EmergencyReturnTag)) {
//			Log.i("PointOfInterestMgr.setAvaliable, EmergencyReturn active!!");
            EmergencyReturnAvalible = avaliable;
            saveOnLocal();
        }
    }

    private void setAvaliable(String tag, long milis) {
//		Log.i("PointOfInterestMgr.setAvaliable, tag: " + tag + ", milis: " + milis);

        if (tag.equals(WSProTag)) {
//			Log.i("PointOfInterestMgr.setAvaliable, WS PRO active!!");
            WSProMilis = milis;
        } else if (tag.equals(RefugesTag)) {
//			Log.i("PointOfInterestMgr.setAvaliable, Refuges active!!");
            RefugesMilis = milis;
        } else if (tag.equals(NoAdsTag)) {
//			Log.i("PointOfInterestMgr.setAvaliable, NoAds active!!");
            NoAdsMilis = milis;
        } else if (tag.equals(EmergencyReturnTag)) {
//			Log.i("PointOfInterestMgr.setAvaliable, EmergencyReturn active!!");
            EmergencyReturnMilis = milis;
        } else if (tag.equals("IsFederatedFMM")) {
//			Log.i("PointOfInterestMgr.setAvaliable, isFederatedFMM active!!");
            IsFederatedFMMMilis = milis;
        }
    }

    public boolean isSubscriptionTag(String tag) {
        return tag.endsWith(AnnualSufix) || tag.endsWith(QuarterSufix);
    }

    private void loadFromLocal() {
        WSProAvalible = WSApplication.AppSharedPrefs.getBoolean("wSProAvalible", false);
        WSProMilis = WSApplication.AppSharedPrefs.getLong("wSProMilis", WSProMilis);
        WSProAnnualAvalible = WSApplication.AppSharedPrefs.getBoolean("wSProAnnualAvalible", false);
        WSProQuarterAvalible = WSApplication.AppSharedPrefs.getBoolean("wSProQuarterAvalible", false);

        RefugesAvalible = WSApplication.AppSharedPrefs.getBoolean("refugesAvalible", false);
        RefugesMilis = WSApplication.AppSharedPrefs.getLong("refugesMilis", RefugesMilis);

        NoAdsAvalible = WSApplication.AppSharedPrefs.getBoolean("noAdsAvalible", false);
        NoAdsMilis = WSApplication.AppSharedPrefs.getLong("noAdsMilis", NoAdsMilis);

        EmergencyReturnAvalible = WSApplication.AppSharedPrefs.getBoolean("emergencyReturnAvalible", false);
        EmergencyReturnMilis = WSApplication.AppSharedPrefs.getLong("emergencyReturnMilis", EmergencyReturnMilis);

        IsFederatedFMMMilis = WSApplication.AppSharedPrefs.getLong("isFederatedFMMMilis", IsFederatedFMMMilis);
    }

    private void saveOnLocal() {
        // Save preferences
        try {
            SharedPreferences.Editor editor = WSApplication.AppSharedPrefs.edit();

            editor.putBoolean("wSProAvalible", WSProAvalible);
            editor.putBoolean("wSProAnnualAvalible", WSProAnnualAvalible);
            editor.putBoolean("wSProQuarterAvalible", WSProQuarterAvalible);

            editor.putBoolean("refugesAvalible", RefugesAvalible);
            editor.putBoolean("noAdsAvalible", NoAdsAvalible);
            editor.putBoolean("emergencyReturnAvalible", EmergencyReturnAvalible);

            editor.apply();

            if (PointOfInterestMgr.GetInstance() != null)
                PointOfInterestMgr.GetInstance().ResetAreaPois();

//    		Log.i("Expansions settings saved ...");
        } catch (Exception ex) {
            Log.e("SaveExpansionSettings Error: ", ex);
        }
    }

    private void saveMilisOnLocal() {
        // Save preferences
        try {
            SharedPreferences.Editor editor = WSApplication.AppSharedPrefs.edit();

            editor.putLong("wSProMilis", WSProMilis);
            editor.putLong("refugesMilis", RefugesMilis);
            editor.putLong("noAdsMilis", NoAdsMilis);
            editor.putLong("emergencyReturnMilis", EmergencyReturnMilis);
            editor.putLong("isFederatedFMMMilis", IsFederatedFMMMilis);

            editor.apply();

            if (PointOfInterestMgr.GetInstance() != null)
                PointOfInterestMgr.GetInstance().ResetAreaPois();

//    		Log.i("saveMilisOnLocal: Expansions settings saved ...");
        } catch (Exception ex) {
            Log.e("SaveExpansionSettings Error: ", ex);
        }
    }
}

package ramLabs.namespace.common.engines;

import android.location.Location;
import android.os.AsyncTask;
import android.os.Handler;
import android.util.DisplayMetrics;

import org.json.JSONObject;
import org.ksoap2.SoapEnvelope;
import org.ksoap2.serialization.PropertyInfo;
import org.ksoap2.serialization.SoapObject;
import org.ksoap2.serialization.SoapSerializationEnvelope;
import org.ksoap2.transport.HttpTransportSE;

import ramLabs.namespace.common.util.LocationTools;
import ramLabs.namespace.common.util.Metrics;
import worldsummits.ramLabs.namespace.Consts;

//import android.util.Log;

public class GetLatestVersionTask extends AsyncTask<Void, Void, Boolean> {
    private final String METHOD_NAME = "GetAppLatestVersionV2";

    private final String _ticket;
    private final String _langCode;
    private final String _version;
    private final String _extraJsonData;
    private final Handler _mHandler;

    public static boolean MustUpdate = false;
    public static String ShowUrl = "";
    public static int MaxRequestSec = -1;
    public static int HeaderHeight = 280;
    public static int HeaderTop = 0;
    public static boolean ShowAfterLoad = true;

    public GetLatestVersionTask(String ticket, String langCode, String version, String extraJsonData, Handler mHandler) {
        super();
        _ticket = ticket;
        _langCode = langCode;
        _version = version;
        _extraJsonData = extraJsonData;
        _mHandler = mHandler;
        ShowUrl = "";
    }

    @Override
    protected Boolean doInBackground(Void... params) {

        Thread.currentThread().setName("GetLatestVersionTask");

        Boolean mustUpdate = false;

        try {

            SoapObject Request = new SoapObject(Consts.NAMESPACE, METHOD_NAME);

            PropertyInfo pi = new PropertyInfo();
            pi.setName("json_ticket");
            pi.setValue(_ticket);
            pi.setType(String.class);
            Request.addProperty(pi);

            PropertyInfo p3 = new PropertyInfo();
            p3.setName("langCode");
            p3.setValue(_langCode);
            p3.setType(String.class);
            Request.addProperty(p3);

            PropertyInfo p4 = new PropertyInfo();
            p4.setName("version");
            p4.setValue(_version);
            p4.setType(String.class);
            Request.addProperty(p4);

            PropertyInfo p5 = new PropertyInfo();
            p5.setName("extra");
            p5.setValue(_extraJsonData);
            p5.setType(String.class);
            Request.addProperty(p5);

            SoapSerializationEnvelope envelope = new SoapSerializationEnvelope(SoapEnvelope.VER11);
            envelope.dotNet = true;
            envelope.setOutputSoapObject(Request);

            HttpTransportSE httpTransport = new HttpTransportSE(Consts.SERVICE_URL);

            try {
                httpTransport.call(Consts.NAMESPACE + METHOD_NAME, envelope);
                String response = envelope.getResponse().toString();
                if (response.equals("true"))
                    mustUpdate = true;
                else if (response.startsWith("{")) {
                    JSONObject json = new JSONObject(response);

                    ShowUrl = json.getString("Url");
                    MaxRequestSec = json.getInt("T");
                    HeaderHeight = json.getInt("H");
                    HeaderTop = json.getInt("MT");
                    ShowAfterLoad = json.getBoolean("SL");
                    Metrics.SendAppVersionInterval = json.getInt("WM") * 60000;
                }
            } catch (Exception ex) {
                //Log.e(Consts.LOG_TAG, "Error on GetLatestVersionTask call exception,  " + ex.getMessage());
                mustUpdate = false;
                ShowUrl = "";
                MaxRequestSec = -1;
            }

        } catch (Exception ex) {
            //Log.e(Consts.LOG_TAG, "Error on GetLatestVersionTask2.doInBackground, err: "+ ex.getMessage());
            mustUpdate = false;
        }

        return mustUpdate;
    }

    @Override
    protected void onPostExecute(Boolean mustUpdate) {
        try {
            System.gc();

            MustUpdate = mustUpdate;
            _mHandler.sendEmptyMessage(0);

        } catch (Exception ex) {
            //Log.e(Consts.LOG_TAG, "Error on GetLatestVersionTask2.onPostExecute, err: "+ ex.getMessage());
            _mHandler.sendEmptyMessage(-1);
        }
    }

    public static String GetExtraData(Location loc, String sBoughtExpansions, String device, DisplayMetrics displayMetrics, String deviceUniqueId, int versionCode, int resumeCount) {
        HeaderHeight = (int) (displayMetrics.heightPixels * 0.3f);
        return "{\"Loc\":" + LocationTools.LocationToJson(loc) + ",\"Be\":\"" + sBoughtExpansions + "\",\"Dev\":\"" + device + "\",\"W\":\"" + displayMetrics.widthPixels + "\",\"H\":\"" + displayMetrics.heightPixels + "\",\"ID\":\"" + deviceUniqueId + "\",\"VC\":\"" + versionCode + "\",\"Rc\":\"" + resumeCount + "\"}";
    }
}
package ramLabs.namespace.common.engines;

import android.os.AsyncTask;
import android.os.Handler;

import org.ksoap2.SoapEnvelope;
import org.ksoap2.serialization.PropertyInfo;
import org.ksoap2.serialization.SoapObject;
import org.ksoap2.serialization.SoapSerializationEnvelope;
import org.ksoap2.transport.HttpTransportSE;

import java.util.ArrayList;
import java.util.List;

import worldsummits.ramLabs.namespace.Consts;
//import android.util.Log;

class GetAscentsTask extends AsyncTask<Void, Void, List<String>> {

    private final String METHOD_NAME = "GetUserAscendedPoints";

    private final String _ticket;
    private final Handler _mHandler;

    public static List<String> AscendedPointIds;

    public GetAscentsTask(String ticket, Handler mHandler) {
        super();
        _ticket = ticket;
        _mHandler = mHandler;
    }

    @Override
    protected List<String> doInBackground(Void... params) {

        Thread.currentThread().setName("GetAscentsTask");

        List<String> ascendedPointIds = null;

        try {

            SoapObject Request = new SoapObject(Consts.NAMESPACE, METHOD_NAME);

            PropertyInfo pi = new PropertyInfo();
            pi.setName("json_ticket");
            pi.setValue(_ticket);
            pi.setType(String.class);
            Request.addProperty(pi);

            SoapSerializationEnvelope envelope = new SoapSerializationEnvelope(SoapEnvelope.VER11);
            envelope.dotNet = true;
            envelope.setOutputSoapObject(Request);

            HttpTransportSE httpTransport = new HttpTransportSE(Consts.SERVICE_URL);

            try {
                httpTransport.call(Consts.NAMESPACE + METHOD_NAME, envelope);
                SoapObject response = (SoapObject) envelope.getResponse();

                if (response != null) {
                    //Log.i(TAG, "GetAscendedPoints result: " + response.getPropertyCount());

                    ascendedPointIds = new ArrayList<>();

                    for (int i = 0; i < response.getPropertyCount(); i++) {
                        SoapObject poiObj = (SoapObject) response.getProperty(i);
                        ascendedPointIds.add(poiObj.getProperty("Id").toString());
                    }
                }

            } catch (Exception ex) {
                //Log.e(Consts.LOG_TAG, "Error on GetAscendedPoints call exception,  " + ex.getMessage());
            }

        } catch (Exception ex) {
            //Log.e(Consts.LOG_TAG, "Error on GetAscendedPoints2.doInBackground, err: "+ ex.getMessage());
        }

        return ascendedPointIds;
    }

    @Override
    protected void onPostExecute(List<String> ascendedPointIds) {
        try {
            if (ascendedPointIds == null) {
                _mHandler.sendEmptyMessage(-1);
                return;
            }

            System.gc();
            _mHandler.sendEmptyMessage(0);

            AscendedPointIds = ascendedPointIds;

        } catch (Exception ex) {
            //Log.e(Consts.LOG_TAG, "Error on GetAscendedPoints2.onPostExecute, err: "+ ex.getMessage());
            _mHandler.sendEmptyMessage(-1);
        }
    }
}
package ramLabs.namespace.common.engines;

import android.os.AsyncTask;

import org.ksoap2.SoapEnvelope;
import org.ksoap2.serialization.PropertyInfo;
import org.ksoap2.serialization.SoapObject;
import org.ksoap2.serialization.SoapSerializationEnvelope;
import org.ksoap2.transport.HttpTransportSE;

import java.util.HashMap;

import ramLabs.namespace.common.util.Base64;
import ramLabs.namespace.common.util.FileTools;
import ramLabs.namespace.common.util.Log;
import worldsummits.ramLabs.namespace.Consts;

class WsServiceBaseTask extends AsyncTask<Void, Void, String> {

    public interface IWsServiceCallback {
        void onDataReceived(String jsonData);
        void onError(String msg);
    }

    private final String _methodName;
    private final HashMap<String, String> _propMap;
    private final IWsServiceCallback _callback;

    WsServiceBaseTask(String methodName, HashMap<String, String> propMap, IWsServiceCallback callback) {
        super();
        _methodName = methodName;
        _propMap = propMap;
        _callback = callback;
    }

    @Override
    protected String doInBackground(Void... params) {

        Thread.currentThread().setName("WsServiceBaseTask");

        try {

            SoapObject Request = new SoapObject(Consts.NAMESPACE, _methodName);

            // Add parameters to request
            for (String propName : _propMap.keySet())
            {
                PropertyInfo pi = new PropertyInfo();
                pi.setName(propName);
                pi.setValue(_propMap.get(propName));
                pi.setType(String.class);
                Request.addProperty(pi);
            }

            // Set .Net service config
            SoapSerializationEnvelope envelope = new SoapSerializationEnvelope(SoapEnvelope.VER11);
            envelope.dotNet = true;
            envelope.setOutputSoapObject(Request);

            // Perform request
            HttpTransportSE httpTransport = new HttpTransportSE(Consts.SERVICE_URL);

            try {
                httpTransport.call(Consts.NAMESPACE + _methodName, envelope);

                // Return unzipped response
                final String zippedResponseStr = envelope.getResponse().toString();
                final byte[] zippedResponse = Base64.decode(zippedResponseStr);
                return FileTools.unZip(zippedResponse);

            } catch (Exception ex) {
                Log.e("Error on WsServiceBaseTask call exception during call to " + _methodName + ",  ", ex);
            }

        } catch (Exception ex) {
            Log.e("Error on WsServiceBaseTask.doInBackground during call to " + _methodName + ", err: ", ex);
        }

        return "";
    }

    @Override
    protected void onPostExecute(String jsonResponse) {
        try {
            if (jsonResponse.isEmpty()) {
                _callback.onError("No data received.");
                return;
            }

            System.gc();
            _callback.onDataReceived(jsonResponse);

        } catch (Exception ex) {
            //Log.e(Consts.LOG_TAG, "Error on WsServiceBaseTask.onPostExecute during call to " + _methodName + ", err: "+ ex.getMessage());
            _callback.onError(ex.getMessage());
        }
    }
}
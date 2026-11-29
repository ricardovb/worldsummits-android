package ramLabs.namespace.common.engines;

import android.os.AsyncTask;
import android.os.Bundle;
import android.os.Handler;
import android.os.Message;

import org.ksoap2.SoapEnvelope;
import org.ksoap2.serialization.PropertyInfo;
import org.ksoap2.serialization.SoapObject;
import org.ksoap2.serialization.SoapSerializationEnvelope;
import org.ksoap2.transport.HttpTransportSE;

import java.util.ArrayList;
import java.util.List;

import ramLabs.namespace.common.entities.UserExpansion;
import ramLabs.namespace.common.util.Log;
import worldsummits.ramLabs.namespace.Consts;

class GetExpansionsTask extends AsyncTask<Void, Void, List<UserExpansion>> {

    private final String METHOD_NAME = "GetUserExpansions";
    private final String _ticket;
    private final Handler _mHandler;

    public GetExpansionsTask(String ticket, Handler mHandler) {
        super();
        _ticket = ticket;
        _mHandler = mHandler;
    }

    @Override
    protected List<UserExpansion> doInBackground(Void... params) {

        Thread.currentThread().setName("GetExpansionsTask");

        List<UserExpansion> userExpansions = null;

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

                    Log.d("GetExpansionsTask result: " + response.getPropertyCount());

                    userExpansions = new ArrayList<>();

                    for (int i = 0; i < response.getPropertyCount(); i++) {
                        SoapObject poiObj = (SoapObject) response.getProperty(i);

                        UserExpansion uExpansion = new UserExpansion();
                        uExpansion.Tag = poiObj.getProperty("Tag").toString();
                        uExpansion.Milis = Long.parseLong(poiObj.getProperty("Milis").toString());

                        userExpansions.add(uExpansion);
                    }

//	                //ONLY TEST
//                    UserExpansion proExpansion = new UserExpansion();
//                    proExpansion.Tag = "ramlabs.namespace.worldsummits.wspro";
//                    proExpansion.Milis = 1555152456327L;
//                    userExpansions.add(proExpansion);
//
//                    UserExpansion fmmExpansion = new UserExpansion();
//                    fmmExpansion.Tag = "IsFederatedFMM";
//                    fmmExpansion.Milis = 1555152456327L;
//                    userExpansions.add(fmmExpansion);
//	                //ONLY TEST
                }

            } catch (Exception ex) {
                userExpansions = null;
                Log.e("Error on GetExpansionsTask call exception", ex);
            }

        } catch (Exception ex) {
            userExpansions = null;
            Log.e("Error on GetExpansionsTask.doInBackground", ex);
        }

        return userExpansions;
    }

    @Override
    protected void onPostExecute(List<UserExpansion> userExpansions) {
        try {
            if (userExpansions == null) {
                _mHandler.sendEmptyMessage(-1);
                return;
            }

            System.gc();

            Message msg = new Message();
            msg.what = 0;
            Bundle bundle = new Bundle();

            UserExpansion[] aUExpansions = new UserExpansion[userExpansions.size()];
            userExpansions.toArray(aUExpansions);

            bundle.putSerializable("userExpansions", aUExpansions);
            msg.setData(bundle);
            _mHandler.sendMessage(msg);

        } catch (Exception ex) {
            Log.e("Error on GetExpansionsTask.onPostExecute", ex);
            _mHandler.sendEmptyMessage(-1);
        }
    }
}
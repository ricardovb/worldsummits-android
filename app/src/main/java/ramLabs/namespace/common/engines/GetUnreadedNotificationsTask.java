package ramLabs.namespace.common.engines;

import android.os.AsyncTask;
import android.os.Handler;

import org.ksoap2.SoapEnvelope;
import org.ksoap2.serialization.PropertyInfo;
import org.ksoap2.serialization.SoapObject;
import org.ksoap2.serialization.SoapSerializationEnvelope;
import org.ksoap2.transport.HttpTransportSE;

import worldsummits.ramLabs.namespace.Consts;
//import android.util.Log;

class GetUnreadedNotificationsTask extends AsyncTask<Void, Void, Integer> {

    private final String METHOD_NAME = "GetUserUnreadedNotificationsCount";

    private final String _ticket;
    private final Handler _mHandler;

    public static int UnreadedNotificationsCount = -2;

    public GetUnreadedNotificationsTask(String ticket, Handler mHandler) {
        super();
        _ticket = ticket;
        _mHandler = mHandler;
    }

    @Override
    protected Integer doInBackground(Void... params) {

        Thread.currentThread().setName("GetUnreadedNotificationsTask");

        int unreadedNotificationsCount;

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
                unreadedNotificationsCount = Integer.parseInt(envelope.getResponse().toString());
            } catch (Exception ex) {
                //Log.e(Consts.LOG_TAG, "Error on GetUnreadedNotificationsTask call exception,  " + ex.getMessage());
                unreadedNotificationsCount = -3;
            }

        } catch (Exception ex) {
            //Log.e(Consts.LOG_TAG, "Error on GetUnreadedNotificationsTask2.doInBackground, err: "+ ex.getMessage());
            unreadedNotificationsCount = -4;
        }

        return unreadedNotificationsCount;
    }

    @Override
    protected void onPostExecute(Integer unreadedNotificationsCount) {
        try {
            System.gc();

            UnreadedNotificationsCount = unreadedNotificationsCount;
            _mHandler.sendEmptyMessage(0);

        } catch (Exception ex) {
            //Log.e(Consts.LOG_TAG, "Error on GetUnreadedNotificationsTask2.onPostExecute, err: "+ ex.getMessage());
            _mHandler.sendEmptyMessage(-1);
        }
    }
}
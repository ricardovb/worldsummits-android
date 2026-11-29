package worldsummits.ramLabs.namespace.services.ws_service.publishtasks;

import android.os.AsyncTask;
import android.os.Handler;

import org.ksoap2.SoapEnvelope;
import org.ksoap2.serialization.PropertyInfo;
import org.ksoap2.serialization.SoapObject;
import org.ksoap2.serialization.SoapSerializationEnvelope;
import org.ksoap2.transport.HttpTransportSE;

import ramLabs.namespace.common.entities.PointOfInterest;
import worldsummits.ramLabs.namespace.Consts;
//import android.util.Log;

public class PublishPoiTask extends AsyncTask<Void, Void, Boolean> {

    private final String NAMESPACE = "http://worldsummits.net/";
    private String URL = "http://worldsummits.net/Service.asmx";

    private final String _ticket;
    private final PointOfInterest _poi;
    private final Handler _mHandler;

    private int numCalls = 0;
    private int totalCalls = 1;
    private int tries = 0;

    private boolean retrying = false;

    public PublishPoiTask(String ticket, PointOfInterest poi, Handler mHandler) {
        super();
        _ticket = ticket;
        _poi = poi;
        _mHandler = mHandler;
        URL = Consts.SERVICE_URL;
    }

    @Override
    protected Boolean doInBackground(Void... params) {
        Thread.currentThread().setName("PublishPoiTask");
        return UploadPoi();
    }

    private void Success() {
        numCalls++;
        retrying = false;
        tries = 0;
    }

    private void Retry() {
        retrying = true;
        tries++;
    }

    @Override
    protected void onProgressUpdate(Void... values) {
        if (!isCancelled()) {
            if (!retrying)
                _mHandler.sendEmptyMessage((int) (((float) numCalls / (float) totalCalls) * 99f));
            else
                _mHandler.sendEmptyMessage(-3);
        }
    }

    @Override
    protected void onPostExecute(Boolean published) {
        try {
            System.gc();

            if (published)
                _mHandler.sendEmptyMessage(100);
            else
                _mHandler.sendEmptyMessage(-1);

        } catch (Exception ex) {
//				Log.e(Consts.LOG_TAG, "Error on PublishPhotoTask.onPostExecute, err: "+ ex.getMessage());
            _mHandler.sendEmptyMessage(-2);
        }
    }

    private Boolean UploadPoi() {
        int uploadStep = 0;
        boolean uploaded = false;

        totalCalls = 1;

        while ((!uploaded) && (tries < 5) && (!isCancelled())) {
            switch (uploadStep) {
                case 0:
                    if (BeginUploadPoi() > -1) {
                        uploadStep = 1;

                        Success();
                        publishProgress();
                    } else
                        Retry();

                    break;


                default:
                    uploaded = true;
            }
        }

        return uploaded;
    }

    private int BeginUploadPoi() {
        int status;

        try {

            final String METHOD_NAME = "SuggestPoi";
            String SOAP_ACTION = NAMESPACE + METHOD_NAME;

            SoapObject Request = new SoapObject(NAMESPACE, METHOD_NAME);

            PropertyInfo pi = new PropertyInfo();
            pi.setName("json_ticket");
            pi.setValue(_ticket);
            pi.setType(String.class);
            Request.addProperty(pi);

            PropertyInfo p3 = new PropertyInfo();
            p3.setName("json_poi");
            p3.setValue(_poi.Export().toString());
            p3.setType(String.class);
            Request.addProperty(p3);

            SoapSerializationEnvelope envelope = new SoapSerializationEnvelope(SoapEnvelope.VER11);
            envelope.dotNet = true;
            envelope.setOutputSoapObject(Request);

            HttpTransportSE httpTransport = new HttpTransportSE(URL);

            try {
                httpTransport.call(SOAP_ACTION, envelope);
                status = Integer.parseInt(envelope.getResponse().toString());
            } catch (Exception ex) {
//	            	Log.e(Consts.LOG_TAG, "Error on BeginUploadImage call exception,  " + ex.getMessage());
                status = -1;
            }

        } catch (Exception ex) {
//				Log.e(Consts.LOG_TAG, "Error on BeginUploadImage.doInBackground, err: "+ ex.getMessage());
            status = -1;
        }

        return status;
    }
}
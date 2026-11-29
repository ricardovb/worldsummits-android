package worldsummits.ramLabs.namespace.services.ws_service.publishtasks;

import android.os.AsyncTask;
import android.os.Handler;

import org.ksoap2.SoapEnvelope;
import org.ksoap2.serialization.PropertyInfo;
import org.ksoap2.serialization.SoapObject;
import org.ksoap2.serialization.SoapSerializationEnvelope;
import org.ksoap2.transport.HttpTransportSE;

import ramLabs.namespace.common.util.FileTools;
import worldsummits.ramLabs.namespace.Consts;
//import android.util.Log;

public class PublishPhotoTask extends AsyncTask<Void, Void, Boolean> {

    private final String NAMESPACE = "http://worldsummits.net/";
    private String URL = "http://worldsummits.net/Service.asmx";

    private final String _ticket;
    private final String _path;
    private final String _id;
    private final String _relationType;
    private final String _description;
    private final Handler _mHandler;

    private int numCalls = 0;
    private int totalCalls = 1;
    private int tries = 0;

    private boolean retrying = false;

    public PublishPhotoTask(String ticket, String path, String id, String relationType, String description, Handler mHandler) {
        super();
        _ticket = ticket;
        _path = path;
        _mHandler = mHandler;
        _id = id;
        _relationType = relationType;
        _description = description;
        URL = Consts.SERVICE_URL;
    }

    @Override
    protected Boolean doInBackground(Void... params) {
        Thread.currentThread().setName("PublishPhotoTask");

        return UploadPhoto();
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

    private Boolean UploadPhoto() {
        int uploadStep = 0;
        final int chunkSize = (1024 * 16);
        boolean uploaded = false;
        int sendedBytes = 0;
        String imageBytes = FileTools.getImageBytes(_path.replace("file://", ""));
        if (imageBytes.equals("")) {
            System.gc();
            imageBytes = FileTools.getImageBytes(_path.replace("file://", ""));
            if (imageBytes.equals(""))
                return false;
        }

        totalCalls = 3 + (imageBytes.length() / chunkSize);

        while ((!uploaded) && (tries < 5) && (!isCancelled())) {
            switch (uploadStep) {
                case 0:
                    final int imageStatus = BeginUploadImage();
//						Log.i(Consts.LOG_TAG, "PublishPhotoTask.BeginUploadImage, imageStatus: "+ imageStatus);

                    if (imageStatus > -1) {
                        uploadStep = 1;

                        if (imageStatus == 1)
                            uploadStep = 3;

                        Success();
                        publishProgress();
                    } else
                        Retry();

                    break;

                case 1:

                    int end = sendedBytes + chunkSize;
                    if (end > imageBytes.length())
                        end = imageBytes.length();

                    if (SendImageData(imageBytes.substring(sendedBytes, end))) {
                        if (end == imageBytes.length())
                            uploadStep = 2;

                        sendedBytes = end;

                        Success();
                        publishProgress();
                    } else
                        Retry();

                    break;

                case 2:
                    if (EndUploadImage()) {
                        uploadStep = 3;

                        Success();
                        System.gc();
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

    private int BeginUploadImage() {
        int status;

        try {

            final String METHOD_NAME = "BeginUploadImage";
            String SOAP_ACTION = NAMESPACE + METHOD_NAME;

            SoapObject Request = new SoapObject(NAMESPACE, METHOD_NAME);

            PropertyInfo pi = new PropertyInfo();
            pi.setName("json_ticket");
            pi.setValue(_ticket);
            pi.setType(String.class);
            Request.addProperty(pi);

            PropertyInfo p3 = new PropertyInfo();
            p3.setName("path");
            p3.setValue(_path);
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

    private Boolean SendImageData(String data) {
        Boolean dataSended;

        try {

            final String METHOD_NAME = "SendImageData";
            String SOAP_ACTION = NAMESPACE + METHOD_NAME;

            SoapObject Request = new SoapObject(NAMESPACE, METHOD_NAME);

            PropertyInfo pi = new PropertyInfo();
            pi.setName("json_ticket");
            pi.setValue(_ticket);
            pi.setType(String.class);
            Request.addProperty(pi);

            PropertyInfo p3 = new PropertyInfo();
            p3.setName("path");
            p3.setValue(_path);
            p3.setType(String.class);
            Request.addProperty(p3);

            PropertyInfo p4 = new PropertyInfo();
            p4.setName("data");
            p4.setValue(data);
            p4.setType(String.class);
            Request.addProperty(p4);

            SoapSerializationEnvelope envelope = new SoapSerializationEnvelope(SoapEnvelope.VER11);
            envelope.dotNet = true;
            envelope.setOutputSoapObject(Request);

            HttpTransportSE httpTransport = new HttpTransportSE(URL);

            try {
                httpTransport.call(SOAP_ACTION, envelope);
                dataSended = envelope.getResponse().toString().equals("true");
            } catch (Exception ex) {
//	            	Log.e(Consts.LOG_TAG, "Error on SendRouteWaypoints call exception,  " + ex.getMessage());
                dataSended = false;
            }

        } catch (Exception ex) {
//				Log.e(Consts.LOG_TAG, "Error on SendRouteWaypoints.doInBackground, err: "+ ex.getMessage());
            dataSended = false;
        }

        return dataSended;
    }

    private Boolean EndUploadImage() {
        Boolean published;

        try {

            final String METHOD_NAME = "EndUploadImage";
            String SOAP_ACTION = NAMESPACE + METHOD_NAME;

            SoapObject Request = new SoapObject(NAMESPACE, METHOD_NAME);

            PropertyInfo pi = new PropertyInfo();
            pi.setName("json_ticket");
            pi.setValue(_ticket);
            pi.setType(String.class);
            Request.addProperty(pi);

            PropertyInfo p3 = new PropertyInfo();
            p3.setName("id");
            p3.setValue(_id);
            p3.setType(String.class);
            Request.addProperty(p3);

            PropertyInfo p4 = new PropertyInfo();
            p4.setName("relationType");
            p4.setValue(_relationType);
            p4.setType(String.class);
            Request.addProperty(p4);

            PropertyInfo p5 = new PropertyInfo();
            p5.setName("path");
            p5.setValue(_path);
            p5.setType(String.class);
            Request.addProperty(p5);

            PropertyInfo p6 = new PropertyInfo();
            p6.setName("description");
            p6.setValue(_description);
            p6.setType(String.class);
            Request.addProperty(p6);

            SoapSerializationEnvelope envelope = new SoapSerializationEnvelope(SoapEnvelope.VER11);
            envelope.dotNet = true;
            envelope.setOutputSoapObject(Request);

            HttpTransportSE httpTransport = new HttpTransportSE(URL);

            try {
                httpTransport.call(SOAP_ACTION, envelope);
                published = envelope.getResponse().toString().equals("true");
            } catch (Exception ex) {
//	            	Log.e(Consts.LOG_TAG, "Error on EndUploadImage call exception,  " + ex.getMessage());
                published = false;
            }

        } catch (Exception ex) {
//				Log.e(Consts.LOG_TAG, "Error on EndUploadImage.doInBackground, err: "+ ex.getMessage());
            published = false;
        }

        return published;
    }
}
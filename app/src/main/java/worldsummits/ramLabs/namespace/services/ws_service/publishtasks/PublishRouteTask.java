package worldsummits.ramLabs.namespace.services.ws_service.publishtasks;

import android.os.AsyncTask;
import android.os.Handler;

import org.ksoap2.SoapEnvelope;
import org.ksoap2.serialization.PropertyInfo;
import org.ksoap2.serialization.SoapObject;
import org.ksoap2.serialization.SoapSerializationEnvelope;
import org.ksoap2.transport.HttpTransportSE;

import java.util.Date;

import ramLabs.namespace.common.entities.Route;
import ramLabs.namespace.common.util.Metrics;
import worldsummits.ramLabs.namespace.Consts;
//import android.util.Log;

public class PublishRouteTask extends AsyncTask<Void, Void, Boolean> {

    private final String NAMESPACE = "http://worldsummits.net/";
    private String URL = "http://worldsummits.net/Service.asmx";

    private final String _ticket;
    private final Route _route;
    private final Handler _mHandler;

    private int numCalls = 0;
    private int totalCalls = 1;
    private int tries = 0;

    private boolean retrying = false;

    public PublishRouteTask(String ticket, Route route, Handler mHandler) {
        super();
        _ticket = ticket;
        _route = route;
        _mHandler = mHandler;
        URL = Consts.SERVICE_URL;
    }

    @Override
    protected Boolean doInBackground(Void... params) {
        Thread.currentThread().setName("PublishRouteTask");
        try {
            totalCalls = 4 + (int) Math.floor(_route.Waypoints.size() / 250);

            while ((_route.UploadStep != 4) && (tries < 5) && (!isCancelled())) {
                switch (_route.UploadStep) {
                    case 0:
                        if (StartRoute()) {
                            _route.UploadStep = 1;

                            Success();
                            publishProgress();
                        } else
                            Retry();

                        break;

                    case 1:

                        if (_route.RouteAscentId.equals("") && (_route.HasDuration())) {
                            _route.RouteAscentId = StartRouteAscent();

                            if (!_route.RouteAscentId.equals("")) {
                                _route.UploadStep = 2;

                                Success();
                                publishProgress();
                            } else
                                Retry();
                        } else {
                            _route.UploadStep = 2;

                            Success();
                            publishProgress();
                        }

                        break;

                    case 2:

                        final int result = SendRouteWaypoints();

//							Log.i(Consts.LOG_TAG, "PublishRouteTask SendRouteWaypoints: " + result);

                        if (result > 0) {
                            if (_route.WaypointsSended())
                                _route.UploadStep = 3;

                            Success();
                            publishProgress();
                        } else if (result < 0) {
                            _route.SetRouteAsUploaded();

                            Success();
                            publishProgress();
                        } else
                            Retry();

                        break;

                    case 3:
                        if (CommitRoute()) {
                            _route.SetRouteAsUploaded();

                            Success();
                            publishProgress();
                        } else
                            Retry();

                        break;

                    default: {
                        _route.SetRouteAsUploaded();
                    }
                }
            }

        } catch (Exception ex) {
//				Log.e(Consts.LOG_TAG, "Error on PublishRouteTask.doInBackground, err: "+ ex.getMessage());
        }

        return _route.UploadStep == 4;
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
//				Log.e(Consts.LOG_TAG, "Error on PublishRouteTask.onPostExecute, err: "+ ex.getMessage());
            _mHandler.sendEmptyMessage(-2);
        }
    }

    private Boolean StartRoute() {
        Boolean published;

        try {

            final String METHOD_NAME = "StartRoute";
            String SOAP_ACTION = NAMESPACE + METHOD_NAME;

            SoapObject Request = new SoapObject(NAMESPACE, METHOD_NAME);

            PropertyInfo pi = new PropertyInfo();
            pi.setName("json_ticket");
            pi.setValue(_ticket);
            pi.setType(String.class);
            Request.addProperty(pi);

            PropertyInfo p3 = new PropertyInfo();
            p3.setName("routeId");
            p3.setValue(_route.Id);
            p3.setType(String.class);
            Request.addProperty(p3);

            PropertyInfo p4 = new PropertyInfo();
            p4.setName("routeName");
            p4.setValue(_route.Name);
            p4.setType(String.class);
            Request.addProperty(p4);

            SoapSerializationEnvelope envelope = new SoapSerializationEnvelope(SoapEnvelope.VER11);
            envelope.dotNet = true;
            envelope.setOutputSoapObject(Request);

            HttpTransportSE httpTransport = new HttpTransportSE(URL);

            try {
                httpTransport.call(SOAP_ACTION, envelope);
                published = envelope.getResponse().toString().equals("true");
            } catch (Exception ex) {
//	            	Log.e(Consts.LOG_TAG, "Error on StartRoute call exception,  " + ex.getMessage());
                published = false;
            }

        } catch (Exception ex) {
//				Log.e(Consts.LOG_TAG, "Error on StartRoute.doInBackground, err: "+ ex.getMessage());
            published = false;
        }

        return published;
    }

    private String StartRouteAscent() {
        String routeAscentId;

        try {

            final String METHOD_NAME = "StartRouteAscent";
            String SOAP_ACTION = NAMESPACE + METHOD_NAME;

            SoapObject Request = new SoapObject(NAMESPACE, METHOD_NAME);

            PropertyInfo pi = new PropertyInfo();
            pi.setName("json_ticket");
            pi.setValue(_ticket);
            pi.setType(String.class);
            Request.addProperty(pi);

            PropertyInfo p3 = new PropertyInfo();
            p3.setName("routeId");
            p3.setValue(_route.Id);
            p3.setType(String.class);
            Request.addProperty(p3);

            PropertyInfo p4 = new PropertyInfo();
            p4.setName("startDateMilis");
            p4.setValue(Metrics.WS_DateFormat.format(new Date(_route.StartMilis)));
            p4.setType(String.class);
            Request.addProperty(p4);

            SoapSerializationEnvelope envelope = new SoapSerializationEnvelope(SoapEnvelope.VER11);
            envelope.dotNet = true;
            envelope.setOutputSoapObject(Request);

            HttpTransportSE httpTransport = new HttpTransportSE(URL);

            try {
                httpTransport.call(SOAP_ACTION, envelope);
                routeAscentId = envelope.getResponse().toString();
            } catch (Exception ex) {
//	            	Log.e(Consts.LOG_TAG, "Error on StartRoute call exception,  " + ex.getMessage());
                routeAscentId = "";
            }

        } catch (Exception ex) {
//				Log.e(Consts.LOG_TAG, "Error on StartRoute.doInBackground, err: "+ ex.getMessage());
            routeAscentId = "";
        }

        return routeAscentId;
    }

    private int SendRouteWaypoints() {
        int WaypointsAdded;

        try {

            final String METHOD_NAME = "AddRouteWaypoints";
            String SOAP_ACTION = NAMESPACE + METHOD_NAME;

            SoapObject Request = new SoapObject(NAMESPACE, METHOD_NAME);

            PropertyInfo pi = new PropertyInfo();
            pi.setName("json_ticket");
            pi.setValue(_ticket);
            pi.setType(String.class);
            Request.addProperty(pi);

            PropertyInfo p3 = new PropertyInfo();
            p3.setName("routeId");
            p3.setValue(_route.Id);
            p3.setType(String.class);
            Request.addProperty(p3);

            PropertyInfo p4 = new PropertyInfo();
            p4.setName("jsWaypoints");
            p4.setValue(_route.ExportNextWaypoints());
            p4.setType(String.class);
            Request.addProperty(p4);

            PropertyInfo prai = new PropertyInfo();
            prai.setName("routeAscentId");
            prai.setValue(_route.RouteAscentId);
            prai.setType(String.class);
            Request.addProperty(prai);

            SoapSerializationEnvelope envelope = new SoapSerializationEnvelope(SoapEnvelope.VER11);
            envelope.dotNet = true;
            envelope.setOutputSoapObject(Request);

            HttpTransportSE httpTransport = new HttpTransportSE(URL);

            try {
                httpTransport.call(SOAP_ACTION, envelope);
                WaypointsAdded = Integer.parseInt(envelope.getResponse().toString());
            } catch (Exception ex) {
//	            	Log.e(Consts.LOG_TAG, "Error on SendRouteWaypoints call exception,  " + ex.getMessage());
                WaypointsAdded = 0;
            }

        } catch (Exception ex) {
//				Log.e(Consts.LOG_TAG, "Error on SendRouteWaypoints.doInBackground, err: "+ ex.getMessage());
            WaypointsAdded = 0;
        }

        return WaypointsAdded;
    }

    private Boolean CommitRoute() {
        Boolean published;

        try {

            final String METHOD_NAME = "CommitRoute";
            String SOAP_ACTION = NAMESPACE + METHOD_NAME;

            SoapObject Request = new SoapObject(NAMESPACE, METHOD_NAME);

            PropertyInfo pi = new PropertyInfo();
            pi.setName("json_ticket");
            pi.setValue(_ticket);
            pi.setType(String.class);
            Request.addProperty(pi);

            PropertyInfo p3 = new PropertyInfo();
            p3.setName("routeId");
            p3.setValue(_route.Id);
            p3.setType(String.class);
            Request.addProperty(p3);

            PropertyInfo p4 = new PropertyInfo();
            p4.setName("routeDescription");
            p4.setValue(_route.Description);
            p4.setType(String.class);
            Request.addProperty(p4);

            PropertyInfo p5 = new PropertyInfo();
            p5.setName("jsonParameters");
            p5.setValue(_route.GetWSJsonParammeters());
            p5.setType(String.class);
            Request.addProperty(p5);

            SoapSerializationEnvelope envelope = new SoapSerializationEnvelope(SoapEnvelope.VER11);
            envelope.dotNet = true;
            envelope.setOutputSoapObject(Request);

            HttpTransportSE httpTransport = new HttpTransportSE(URL);

            try {
                httpTransport.call(SOAP_ACTION, envelope);
                published = envelope.getResponse().toString().equals("true");
            } catch (Exception ex) {
//	            	Log.e(Consts.LOG_TAG, "Error on CommitRoute call exception,  " + ex.getMessage());
                published = false;
            }

        } catch (Exception ex) {
//				Log.e(Consts.LOG_TAG, "Error on CommitRoute.doInBackground, err: "+ ex.getMessage());
            published = false;
        }

        return published;
    }
}
package ramLabs.namespace.common.arEngine.orientation;

import android.hardware.GeomagneticField;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.location.Location;
import android.os.AsyncTask;
import android.os.Handler;

import ramLabs.namespace.common.util.Devices;
//import android.util.Log;

public class OrientationEngine implements SensorEventListener {

    private static OrientationEngine _instance;

    private UpdateOrientationTask _updateOrientationTask;
    private Handler _updatedHandler;
    private GeomagneticField _geoField;

    private Orientation _orientation = new Orientation();
    private Orientation _savedOrientation = new Orientation();
    private Orientation _adjOrientation = new Orientation();

    //Sensor values smoothing
    private float[] aValues = new float[3];
    private float[] mValues = new float[3];
    private final float[] atendency = new float[3];
    private final float[] mtendency = new float[3];


    private boolean _isOnManualAdjust = false;
    public static boolean WorkInProgress = false;
    private boolean _isStopped = false;

    //Changed: 3.0 Calibration Mode
    private static boolean IsFirstOrientation = true;
    public static boolean IsOnCalibrateMode = true;
    public static int Bearing = 0;
    public static final int numSlots = 18;
    public static final boolean[] TouchedBearings = new boolean[numSlots];
    public static int Heading = 0;
    public static final boolean[] TouchedHeadings = new boolean[numSlots];
    public static int Gliding = 0;
    public static final boolean[] TouchedGlidings = new boolean[numSlots];
    //Changed: 3.0 End

    public static OrientationEngine GetInstance() {
        if (_instance == null) {
            _instance = new OrientationEngine();
        }

        return _instance;
    }

    public void onSensorChanged(SensorEvent event) {

        if (event.sensor.getType() == Sensor.TYPE_ROTATION_VECTOR) //added for 3.8
        {
            if (!WorkInProgress) {
                processOrientationValues(OrientationUtils.calculateOrientationForRotationVector(event.values.clone()));
            }

        } else {

            if (event.sensor.getType() == Sensor.TYPE_ACCELEROMETER)
                aValues = OrientationUtils.lowPass(event.values.clone(), atendency, aValues, 0.3f);

            if (event.sensor.getType() == Sensor.TYPE_MAGNETIC_FIELD)
                mValues = OrientationUtils.lowPass(event.values.clone(), mtendency, mValues, 1f);

            if (!WorkInProgress) {
                processOrientationValues(OrientationUtils.calculateOrientation(aValues, mValues));
            }
        }

    }

    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        ////Log.i(TAG, "onAccuracyChanged sensor: " + sensor.getName() + ", acuracy: " + accuracy);
    }

    private void processOrientationValues(float[] values){

            if (!WorkInProgress && !_isStopped) {
                WorkInProgress = true;

//				  Log.i(Consts.LOG_TAG, Calendar.getInstance().getTimeInMillis() + " - " + "UpdateOrientation processOrientationValues START");

                try {

                    if (IsOnCalibrateMode) {

                        if (!IsFirstOrientation) {
                            Bearing = (int) (((values[0] + 360.0)) % 360.0);
                            TouchedBearings[Bearing / (360 / numSlots)] = true;

                            Heading = (int) (((values[1] + 360.0)) % 360.0);
                            TouchedHeadings[Heading / (360 / numSlots)] = true;

                            Gliding = (int) (((values[2] + 360.0)) % 360.0);
                            TouchedGlidings[Gliding / (360 / numSlots)] = true;
                        } else {
                            for (int i = 0; i < numSlots; i++) {
                                TouchedBearings[i] = false;
                                TouchedHeadings[i] = false;
                                TouchedGlidings[i] = false;
                            }
                        }

                        IsFirstOrientation = false;
                        WorkInProgress = false;

                        _updatedHandler.sendEmptyMessage(0);

                    } else {

                        if (!_isOnManualAdjust) {

                            values[0] += _adjOrientation.Bearing;
                            values[1] += _adjOrientation.Heading;
                            values[2] += _adjOrientation.Gliding;

                        } else {

                            values[0] += _savedOrientation.Bearing;
                            values[1] += _savedOrientation.Heading;
                            values[2] += _savedOrientation.Gliding;
                        }

                        final float tmpBearing = (((values[0] + 360.0f) + _geoField.getDeclination()) % 360.0f); //Declination tested on Cerro San pedro
                        final Orientation orientation = new Orientation(tmpBearing, values[1], values[2]);

                        OrientationEngine.GetInstance().SetOrientation(orientation);

                        _updateOrientationTask = new UpdateOrientationTask(orientation, _updatedHandler);
                        _updateOrientationTask.executeOnExecutor(AsyncTask.THREAD_POOL_EXECUTOR);
                    }

                } catch (Exception ex) {
                    //Log.e(TAG, "Error on UpdateOrientation 2,  " + ex.toString());
                    WorkInProgress = false;
                }
            }
//		  else
//			  Log.i(Consts.LOG_TAG, Calendar.getInstance().getTimeInMillis() + " - " + "UpdateOrientation DISCARTED..");
    }

    public void Start(Handler handler, Location location) {
        if (location == null) {
            return;
        }

        OrientationUtils.IsSamsungBuggedDevice = Devices.isSamsungBuggedDevice();

        _isStopped = false;
        _geoField = new GeomagneticField(Double.valueOf(location.getLatitude()).floatValue(),
                Double.valueOf(location.getLongitude()).floatValue(),
                Double.valueOf(location.getAltitude()).floatValue(),
                System.currentTimeMillis());

        _updatedHandler = handler;
    }

    public void Stop() {
//		Log.i(Consts.LOG_TAG, Calendar.getInstance().getTimeInMillis() + " - " + "Orientation STOP");

        if (_updateOrientationTask != null) {
            _updateOrientationTask.cancel(true);
            _updateOrientationTask = null;
            System.gc();
        }

        WorkInProgress = false;
        _isStopped = true;
    }

    public void StartManualAdjust() {
        _isOnManualAdjust = true;
        _savedOrientation = new Orientation(_adjOrientation.Bearing, _adjOrientation.Heading, _adjOrientation.Gliding);
    }

    public void CancelManualAdjust() {
        _isOnManualAdjust = false;
    }

    public void SaveManualAdjust() {
        _adjOrientation = new Orientation(_savedOrientation.Bearing, _savedOrientation.Heading, _savedOrientation.Gliding);
        _savedOrientation = new Orientation();
        _isOnManualAdjust = false;
    }

    public void ResetManualAdjust() {
        _savedOrientation = new Orientation();
        _adjOrientation = new Orientation();
        _isOnManualAdjust = false;
    }

    public void ManualAdjust(int x, int y) {
        _savedOrientation.Bearing += x;
        _savedOrientation.Heading += y;
    }

    private synchronized void SetOrientation(Orientation orientation) {
        _orientation = orientation;
    }

    public Orientation getOrientation() {
        return _orientation;
    }

    public Orientation GetOrientationAdjust() {
        return _savedOrientation;
    }

    public boolean IsOnManualAdjust() {
        return _isOnManualAdjust;
    }
}

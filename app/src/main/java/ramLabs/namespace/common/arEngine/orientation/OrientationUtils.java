package ramLabs.namespace.common.arEngine.orientation;

import android.hardware.SensorManager;

import ramLabs.namespace.common.arEngine.entities.ArWayPoint;
import ramLabs.namespace.common.util.Metrics;

public class OrientationUtils {

    /*
     * time smoothing constant for low-pass filter
     * 0 = a = 1 ; a smaller value basically means more smoothing
     * See: http://en.wikipedia.org/wiki/Low-pass_filter#Discrete-time_realization
    */
    private static final float ALPHA = 0.075f;

    public static boolean IsSamsungBuggedDevice = false;

    public static float[] calculateOrientation(float[] aValues, float[] mValues) {
        float[] values = new float[3];
        float[] R = new float[9];
        float[] outR = new float[9];

        SensorManager.getRotationMatrix(R, null, aValues, mValues);

        SensorManager.remapCoordinateSystem(R,
                SensorManager.AXIS_X,
                SensorManager.AXIS_Z,
                outR);

        SensorManager.getOrientation(outR, values);

        // Convert from Radians to Degrees.
        values[0] = (float) Math.toDegrees(values[0]);
        values[1] = (float) Math.toDegrees(values[1]);
        values[2] = (float) Math.toDegrees(values[2]);

        return values;
    }

    public static float[] calculateOrientationForRotationVector(float[] mValues) { // Added for 3.8
        float[] R = new float[9];
        float[] outR = new float[9];

        if (IsSamsungBuggedDevice && mValues.length > 4) {

            // On some Samsung devices SensorManager.getRotationMatrixFromVector
            // appears to throw an exception if rotation vector has length > 4.
            // For the purposes of this class the first 4 values of the
            // rotation vector are sufficient (see crbug.com/335298 for details).

            float[] mTruncatedRotationVector = new float[4];
            System.arraycopy(mValues, 0, mTruncatedRotationVector, 0, 4);
            SensorManager.getRotationMatrixFromVector(R, mTruncatedRotationVector);

        } else {

            SensorManager.getRotationMatrixFromVector(R, mValues);
        }


        SensorManager.remapCoordinateSystem(R,
                SensorManager.AXIS_X,
                SensorManager.AXIS_Z,
                outR);
        SensorManager.getOrientation(outR, mValues);

        // Convert from Radians to Degrees.
        mValues[0] = (float) Math.toDegrees(mValues[0]);
        mValues[1] = (float) Math.toDegrees(mValues[1]);
        mValues[2] = (float) Math.toDegrees(mValues[2]);

//	      mValues[0] = (float) Math.toDegrees(mValues[0]);
//	      final float swap = (float) Math.toDegrees(mValues[1]);
//	      mValues[1] = -(float) Math.toDegrees(mValues[2]) + 90;
//	      mValues[2] = -swap - 90;

        return mValues;
    }

    /**
     * @see http://en.wikipedia.org/wiki/Low-pass_filter#Algorithmic_implementation
     * @see http://developer.android.com/reference/android/hardware/Sensor.html#TYPE_ACCELEROMETER
     */
    public static float[] lowPass(float[] input, float[] tendency, float[] output, float ratio) {
        if (output == null) return input;

        float currTend;
        float currAlpha;

        for (int i = 0; i < input.length; i++) {
            currTend = input[i] - output[i];
            currAlpha = ALPHA;

            if (currTend > 0) {
                if ((tendency[i] > 0) && (currTend > tendency[i]))
                    currAlpha = 0.30f;
            } else if (currTend < 0) {
                if ((tendency[i] < 0) && (currTend < tendency[i]))
                    currAlpha = 0.30f;
            }

            tendency[i] = currTend;
            output[i] = output[i] + currAlpha * currTend * ratio;

            //Log.i(Consts.LOG_TAG, "onSensorChanged lowPass.. currAlpha: " + currAlpha);

        }

        return output;
    }

    public static ArWayPoint calculateArData(ArWayPoint wayPoint, Orientation orientation, float floor) {

        final float hCameraAngle = Metrics.HCameraAngle / (Metrics.ZoomRatio * 2);
        final float vCameraAngle = Metrics.VCameraAngle / Metrics.ZoomRatio;
        final int centerX = Metrics.Width / 2;

        wayPoint.drawY = (floor - ((wayPoint.heading / vCameraAngle) * Metrics.Height));

        if (wayPoint.bearing > orientation.Bearing) //tmpbear= 345, wabear= 354, bearing360= 705, 351
        {
            final float bearing360 = (orientation.Bearing + 360);

            if ((bearing360 - wayPoint.bearing) < 180) {
                wayPoint.drawX = ((centerX - ((bearing360 - wayPoint.bearing) / hCameraAngle) * centerX));
            } else {
                wayPoint.drawX = ((((wayPoint.bearing - orientation.Bearing) / hCameraAngle) * centerX) + centerX);
            }

        } else {

            if ((orientation.Bearing - wayPoint.bearing) < 180) {
                wayPoint.drawX = (centerX - (((orientation.Bearing - wayPoint.bearing) / hCameraAngle) * centerX));
            } else {
                wayPoint.drawX = centerX + (((360 - (orientation.Bearing - wayPoint.bearing)) / hCameraAngle) * centerX);
            }
        }

        return wayPoint;
    }
}
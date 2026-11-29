package ramLabs.namespace.common.views;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Paint.Style;
import android.util.AttributeSet;
import android.view.View;

import ramLabs.namespace.common.arEngine.orientation.OrientationEngine;
import ramLabs.namespace.common.util.Metrics;
import ramLabs.namespace.common.util.UITools;


public class CompassView extends View {

    public float _heading = 0;
    private float rBearing = 0;
    private float cX = 0;

    private static Paint _txtpincel;
    public static String OverPointTxt = "";

    public CompassView(Context context) {
        super(context);
        InstantiateIt();
    }

    public CompassView(Context context, AttributeSet attrs) {
        super(context, attrs);
        InstantiateIt();
    }

    private void InstantiateIt() {
        try {
            _txtpincel = new Paint(Paint.ANTI_ALIAS_FLAG);
            _txtpincel.setColor(Color.WHITE);
            _txtpincel.setStrokeWidth(2 * Metrics.Density);
            _txtpincel.setStyle(Style.FILL_AND_STROKE);
            _txtpincel.setTextSize(UITools.TextSize);
        } catch (Exception ex) {
            ////Log.e(TAG, "Error on InstantiateIt: " + ex.getMessage());
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        try {
//			Log.i(Consts.LOG_TAG, Calendar.getInstance().getTimeInMillis() + " - CustomPanelView.onDraw... ");

            canvas.save();

            if ((!OrientationEngine.IsOnCalibrateMode) && (!CustomPanelView.ShowAdjust)) {
                if (Metrics.ShowCompass) {
                    if (cX == 0)
                        cX = (float) (canvas.getWidth() / (Metrics.ButtonControlSize / 1.5)) / 2f;

                    final float aX = (float) Math.cos(rBearing) * cX + cX;
                    final float aY = (float) Math.sin(rBearing) * cX + cX;

                    _txtpincel.setStrokeWidth(2 * Metrics.Density);
                    canvas.drawLine(cX, cX, aX, aY, _txtpincel);
                }

                if (!OverPointTxt.isEmpty()) {
                    _txtpincel.setColor(Color.argb(75, 105, 159, 39));
                    canvas.drawCircle((float) (canvas.getWidth() / 2), (float) ((canvas.getHeight() * 1.5) - (Math.sin(Math.toRadians(_heading)) * (canvas.getHeight() / 2))), (float) (canvas.getHeight() / 2), _txtpincel);
                    _txtpincel.setColor(Color.argb(255, 200, 200, 200));
                    _txtpincel.setStyle(Style.STROKE);
                    canvas.drawCircle((float) (canvas.getWidth() / 2), (float) ((canvas.getHeight() * 1.5) - (Math.sin(Math.toRadians(_heading)) * (canvas.getHeight() / 2))), (float) (canvas.getHeight() / 2), _txtpincel);
                    _txtpincel.setStyle(Style.FILL_AND_STROKE);
                    canvas.drawText(OverPointTxt, (float) (canvas.getWidth() / 2) - (_txtpincel.measureText(OverPointTxt) / 2), (float) ((canvas.getHeight() * 1.25) - (Math.sin(Math.toRadians(_heading)) * (canvas.getHeight() / 2))), _txtpincel);
                }
            }
        } catch (Exception ex) {
            //Log.e("Error on CustomPanelViewCompass.onDraw: " + ex.getMessage());
        }
    }

    public void SetBearing(float bearing, float heading) {
        try {
            rBearing = (float) Math.toRadians(bearing - 90);
            _heading = heading;

            this.invalidate();
        } catch (Exception ex) {
            //Log.e("Error on CustomPanelViewCompass.SetBearing: " + ex.getMessage());
        }
    }
}



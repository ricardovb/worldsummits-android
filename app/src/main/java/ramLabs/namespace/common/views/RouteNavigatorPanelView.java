package ramLabs.namespace.common.views;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Paint.Style;
import android.util.AttributeSet;
import android.view.View;

import java.util.Locale;

import ramLabs.namespace.common.arEngine.orientation.OrientationEngine;
import ramLabs.namespace.common.util.Metrics;
import ramLabs.namespace.common.util.ResourcesTool;
import ramLabs.namespace.common.util.UITools;
import ramLabs.namespace.common.util.image.ImageUtils;

//import android.util.Log;

public class RouteNavigatorPanelView extends View {

    public static final int bottonControlSize = 10;

    private String _comment = "";

    private Bitmap _compassBitmap;
    private Bitmap _batteryBitmap;
    private Bitmap _mapBitmap;

    private static Paint _txtpincel;
    private static Paint _pincelFloor;

    private double _walkDistanceLeft;

    public RouteNavigatorPanelView(Context context) {
        super(context);
        InstantiateIt();
    }

    public RouteNavigatorPanelView(Context context, AttributeSet attrs) {
        super(context, attrs);
        InstantiateIt();
    }

    private void InstantiateIt() {
        try {
            _txtpincel = new Paint(Paint.ANTI_ALIAS_FLAG);
            _txtpincel.setColor(Color.WHITE);
            _txtpincel.setStrokeWidth(1);
            _txtpincel.setStyle(Style.FILL_AND_STROKE);
            _txtpincel.setTextSize(UITools.TextSize);

            _pincelFloor = new Paint(Paint.ANTI_ALIAS_FLAG);
            _pincelFloor.setColor(Color.rgb(200, 200, 200));
            _pincelFloor.setStrokeWidth(Metrics.Density);
            _pincelFloor.setStyle(Style.STROKE);
        } catch (Exception ex) {
            ////Log.e(TAG, "Error on InstantiateIt: " + ex.getMessage());
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        try {
            canvas.save();

            OrientationEngine.IsOnCalibrateMode = false;

            _pincelFloor.setColor(Color.rgb(200, 200, 200));
            _pincelFloor.setStrokeWidth(1);
            canvas.drawCircle(canvas.getWidth() / 2, canvas.getHeight() / 2, 17 * Metrics.Density, _pincelFloor);

            if (Metrics.ShowCompass) {
                if (_compassBitmap == null) {
                    Bitmap mBitmap = ImageUtils.decodeResource(getResources(), ResourcesTool.Instance.compass);
                    _compassBitmap = Bitmap.createScaledBitmap(mBitmap, (int) (canvas.getWidth() / (Metrics.ButtonControlSize / 1.5)), (int) (canvas.getWidth() / (Metrics.ButtonControlSize / 1.5)), false);
                    mBitmap.recycle();
                    System.gc();
                }
                canvas.drawBitmap(_compassBitmap, 0, 0, _txtpincel);
            }

            if (!_comment.isEmpty()) {
                //Draw comment
                canvas.drawText(_comment, canvas.getWidth() * 0.03f, canvas.getHeight() * 0.06f, _txtpincel);
            } else {
                //Draw altitude
                final String distanceTxt = getContext().getString(ResourcesTool.Instance.routenavigatoractivity_distance, String.format(Locale.getDefault(), "%.3f", _walkDistanceLeft));

                _txtpincel.setTextSize(UITools.TextSize * 1.3f);
                canvas.drawText(distanceTxt, canvas.getWidth() * 0.03f, canvas.getHeight() * 0.06f, _txtpincel);
            }

            //Draw map button
            if (_mapBitmap == null) {
                Bitmap mBitmap = ImageUtils.decodeResource(getResources(), ResourcesTool.Instance.mapa);
                _mapBitmap = Bitmap.createScaledBitmap(mBitmap, canvas.getWidth() / bottonControlSize, canvas.getWidth() / bottonControlSize, false);
                mBitmap.recycle();
                System.gc();
            }
            canvas.drawBitmap(_mapBitmap, 0, canvas.getHeight() - (canvas.getWidth() / bottonControlSize), _txtpincel);

            //Draw battery button
            if (_batteryBitmap != null) {
                canvas.drawBitmap(_batteryBitmap, canvas.getWidth() - (canvas.getWidth() / bottonControlSize), canvas.getHeight() - (canvas.getWidth() / bottonControlSize), _txtpincel);
            }
        } catch (OutOfMemoryError e) {
//	        Log.e(Metrics.LOG_TAG, "Error on CustomPanelView2.onDraw OutOfMemoryError", e);
        } catch (Exception ex) {
            ////Log.e(TAG, "Error on CustomPanelView2.onDraw: " + ex.getMessage());
        }
    }

    public void SetBatterySaveEnabled(boolean enabled) {
        try {
            Bitmap mBitmap;

            //Draw battery button
            if (enabled)
                mBitmap = ImageUtils.decodeResource(getResources(), ResourcesTool.Instance.batterysave_enabled);
            else
                mBitmap = ImageUtils.decodeResource(getResources(), ResourcesTool.Instance.batterysave);

            _batteryBitmap = Bitmap.createScaledBitmap(mBitmap, Metrics.Width / bottonControlSize, Metrics.Width / bottonControlSize, false);
            mBitmap.recycle();
            System.gc();
        } catch (Exception ex) {
            ////Log.e(TAG, "Main Error: " + ex.getMessage());
        }
    }

    public void SetWalkDistanceLeft(double walkDistanceLeft) {
        try {
            _comment = "";
            _walkDistanceLeft = walkDistanceLeft;

            invalidate();
        } catch (Exception ex) {
            //Log.e(TAG, "Error on SetBearing: " + ex.getMessage());
        }
    }

    public void Destroy() {
        if (_mapBitmap != null) {
            _mapBitmap.recycle();
            _mapBitmap = null;
        }

        if (_compassBitmap != null) {
            _compassBitmap.recycle();
            _compassBitmap = null;
        }

        if (_batteryBitmap != null) {
            _batteryBitmap.recycle();
            _batteryBitmap = null;
        }
    }
}



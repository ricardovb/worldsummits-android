package ramLabs.namespace.common.views;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

import java.util.Calendar;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

import ramLabs.namespace.common.entities.Route;
import ramLabs.namespace.common.entities.WayPoint;
import ramLabs.namespace.common.helpers.PoiBitmapsHelper;
import ramLabs.namespace.common.util.LocationTools;
import ramLabs.namespace.common.util.Log;
import ramLabs.namespace.common.util.Metrics;
import ramLabs.namespace.common.util.image.ImageUtils;
import worldsummits.ramLabs.namespace.R;


public class PlotView extends View {

    private static final int REDRAW_MILIS = 100;

    private Route _route = null;

    private int _width;
    private int _height;


    // Variables used while drawing, declared here for better draw performance
    // -----------------------------------------------------------------------

    Paint _paint;

    private Bitmap plotBitmap;
    private Bitmap bMidPanel;

    private long mLastRedrawMilis;

    private final ReadWriteLock readWriteLock = new ReentrantReadWriteLock();
    private final Lock readLock = readWriteLock.readLock();
    private final Lock writeLock = readWriteLock.writeLock();

    public PlotView(Context context) {
        super(context);
        InstantiateIt(context);
    }

    public PlotView(Context context, AttributeSet attrs) {
        super(context, attrs);
        InstantiateIt(context);
    }

    private void InstantiateIt(Context context) {
        try {

            _paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        } catch (Exception ex) {
            Log.e("Error on InstantiateIt: " + ex.getMessage());
        }
    }

    public void destroy()
    {
        writeLock.lock();
        try
        {
            if (plotBitmap != null) {
                plotBitmap.recycle();
                plotBitmap = null;
            }
        }
        finally
        {
            writeLock.unlock();
        }

        if (bMidPanel != null) {
            bMidPanel.recycle();
            bMidPanel = null;
        }
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec);

        final int width = getMeasuredWidth();
        final int height = getMeasuredHeight();
        Log.d("PlotView.onMeasure(), width: " + width + ", height: " + height);

        setMeasuredDimension(width, height);
        setSize(width, height);
        updateView();
    }

    @Override
    protected void onDraw(Canvas canvas)
    {
        super.onDraw(canvas);

        readLock.lock();
        try
        {
            if (plotBitmap != null)
            {
                canvas.save();

                canvas.drawBitmap(plotBitmap, 0, 0, null);

                canvas.restore();
            }
        }
        finally
        {
            readLock.unlock();
        }
    }

    public void updateView() {

        final long now = Calendar.getInstance().getTimeInMillis();

        if (mLastRedrawMilis + REDRAW_MILIS < now)
        {
            mLastRedrawMilis = now;
            redraw();
        }
    }

    private void redraw()
    {
        writeLock.lock();

        try
        {
            if (_width == 0 || _height == 0 || _route == null)
            {
                mLastRedrawMilis = 0;
                return;
            }

            //Log.d("PlotView.onDraw()...");

            _paint.setStrokeWidth(1);
            _paint.setStyle(Paint.Style.FILL_AND_STROKE);
            _paint.setTextSize(10 * Metrics.Density);
            _paint.setColor(Color.GRAY);
            
            //Create a new image bitmap and attach a brand new canvas to it
            final float altDespX = (float) _width * 0.05f;
            final float altDesp = altDespX + 25;
            final float altDespY = (float) _height * 0.05f;
            final float altInY = (((float) _height) * 0.9f);
            final float altIconSize = 28 * Metrics.Density;

            if (plotBitmap == null) {
                plotBitmap = Bitmap.createBitmap(_width, _height, Bitmap.Config.ARGB_8888);
            } else {
                plotBitmap.eraseColor(Color.TRANSPARENT);
            }

            Canvas plotCanvas = new Canvas(plotBitmap);

            if (bMidPanel == null)
                bMidPanel = Bitmap.createScaledBitmap(ImageUtils.decodeResource(getResources(), R.drawable.panel_mid), _width, _height, false);

            //Draw the image bitmap into the canvas
            plotCanvas.drawBitmap(bMidPanel, 0, 0, null);


            final double minDistance = Route.GetGraphMinDistance(_route);

            double lastDistance = 0;
            double scaleX = (((float) _width - 25) * 0.9f) / (float) minDistance;

            final int altMin = _route.MinAltitude;
            final int altDiference = Route.GetGraphAltDiference(_route);

            double scaleY = altInY / (float) (altDiference);

            int step = 25;
            while (step * 2 < altDiference / 5)
                step *= 2;

            final int baseAlt = Math.round(altMin / step) * step;

            for (int i = baseAlt - (step * 2); i < baseAlt + (step * ((altDiference / step) + 1)); i += step) {

                _paint.setColor(Color.GRAY);
                if (i % (step * 2) == 0) {
                    _paint.setColor(Color.WHITE);
                    plotCanvas.drawText("" + i, altDespX, (float) (altInY - ((float) (i - altMin) * scaleY)) + altDespY + 5, _paint);
                    _paint.setColor(Color.LTGRAY);
                }

                plotCanvas.drawLine(altDesp, (float) (altInY - ((float) (i - altMin) * scaleY)) + altDespY, (((float) _width) * 0.9f) + altDespX, (float) (altInY - ((float) (i - altMin) * scaleY)) + altDespY, _paint);
            }

            _paint.setColor(Color.GRAY);
            _paint.setAlpha(255);

            //Draws route.Waypoints
            WayPoint prevWayPoint = null;
            float altX = altDespX + 25, altY = altInY + altDespY, prevAltX = altX, prevAltY = altY;
            double distance;
            
            for (WayPoint wayPoint : _route.Waypoints)
            {
                if (prevWayPoint != null)
                {
                    distance = LocationTools.Distance(wayPoint.latitude, wayPoint.longitude, prevWayPoint.latitude, prevWayPoint.longitude, 'K');

                    _paint.setColor(Metrics.GetDesnivelColor(wayPoint.altitude - prevWayPoint.altitude, distance));

                    altX = (float) ((lastDistance + distance) * scaleX) + altDesp;
                    altY = (float) (altInY - ((float) (wayPoint.altitude - altMin) * scaleY)) + altDespY;

                    _paint.setStrokeWidth(3 * Metrics.Density);
                    plotCanvas.drawLine(prevAltX, prevAltY, altX, altY, _paint);

                    lastDistance += distance;
                }
                else if (wayPoint != null)
                {
                    altY = (float) (altInY - ((float) (wayPoint.altitude - altMin) * scaleY)) + altDespY;
                }

                if (wayPoint.PointInfo != null)
                {
                    plotCanvas.drawBitmap(PoiBitmapsHelper.GetBitmap(wayPoint.PointInfo.Type, wayPoint.PointInfo.Ascended, (int) (altIconSize * 0.7f), 0, true), (float) ((lastDistance) * scaleX) + altDesp - (altIconSize / 2), (float) (altInY - ((float) (wayPoint.altitude - altMin) * scaleY)) + altDespY - (altIconSize / 2), _paint);
                }

                prevAltX = altX;
                prevAltY = altY;

                prevWayPoint = wayPoint;
            }
            
            //Log.d("PlotView.onDraw()... end");

            invalidate();
            System.gc();

        } catch (OutOfMemoryError ex) {
            Log.e("Error on PlotView.onDraw(): Error... OutOfMemoryError: ", ex);
        } catch (Exception ex) {
            Log.e("Error on PlotView.onDraw(),  ", ex);
        } finally {
            writeLock.unlock();
        }
    }

    public void setSize(int width, int height) {
        _width = width;
        _height = height;
    }

    public void setRoute(Route route) {
        _route = route;
    }
}



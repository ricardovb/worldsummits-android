package ramLabs.namespace.common.arEngine.views;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

import ramLabs.namespace.common.arEngine.orientation.OrientationEngine;
import ramLabs.namespace.common.util.Log;
import ramLabs.namespace.common.util.Metrics;

public class ARLayerDrawer extends SurfaceView implements Runnable {

    private Thread t = null;
    private final SurfaceHolder holder;
    private boolean isStarted = false;
    private boolean isSurfaceReady = false;
    private boolean drawLayersEnabled = false;

    private List<ARLayer> layers;

    private final OrientationEngine engine;

//    private long mTotal;
//    private int mFrameCount;
//    private long mLastProfile;
//    private String mLastTime = "0";

    public ARLayerDrawer(Context context) {
        super(context);
        holder = getHolder();
        layers = new ArrayList<>();

        engine = OrientationEngine.GetInstance();
    }

    @Override
    public void run() {
        try {

            Canvas c;

            while (isSurfaceReady) {

                if (!holder.getSurface().isValid()) {
                    continue;
                }

                c = holder.lockCanvas();
                //            long start = System.nanoTime();
                drawOnCanvas(c);
                //            long end = System.nanoTime();
                //
                //            mFrameCount++;
                //            mTotal += (end - start) / 1000 / 1000;
                //
                //            Log.i("Draw Time: " + mLastTime);
                //
                //            if (SystemClock.elapsedRealtime() - mLastProfile > 1000) {
                //                mLastTime = Float.toString(mTotal / (float) mFrameCount);
                //                mTotal = 0;
                //                mFrameCount = 0;
                //                mLastProfile = SystemClock.elapsedRealtime();
                //            }

                holder.unlockCanvasAndPost(c);

            }

        } catch (Exception ex) {
            Log.e("Error on ARLayerDrawer.run: ", ex);
        }
    }

    private void drawOnCanvas(Canvas canvas) {

        canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR);

        if (drawLayersEnabled && (!OrientationEngine.IsOnCalibrateMode) && (engine.getOrientation() != null)) {

            canvas.rotate(-((float) engine.getOrientation().GetFinalGliding()) + Metrics.SettedScreenOrientation, Metrics.CenterX, Metrics.CenterY);

            for (ARLayer layer : layers) {
                layer.drawOnCanvas(canvas);
            }
        }

//			Log.i(Consts.LOG_TAG, Calendar.getInstance().getTimeInMillis() + " - CustomView.onDraw... FINISH");
    }

    public void start() {
        if (!isStarted) {
            isStarted = true;
            resume();
        }
    }

    public void resume() {
        if (isStarted) {
            isSurfaceReady = true;
            t = new Thread(this);
            t.start();
        }
    }

    public void pause() {
        isSurfaceReady = false;
        while (t != null) {
            try {
                t.join();
            } catch (InterruptedException ignored) {
            }
            break;
        }
        t = null;
    }

    public void destroy() {

        if (layers != null) {
            for (ARLayer layer : layers) {
                layer.destroy();
            }

            layers.clear();
            layers = null;
        }

    }

    public void addLayer(ARLayer layer) {
        if (layer != null) {
            layers.add(layer);
        }
    }

    public void addLayer(ARLayer layer, int index) {
        if (layer != null) {
            layers.add(index, layer);
        }
    }

    public boolean isDrawLayersEnabled() {
        return drawLayersEnabled;
    }

    public void setDrawLayersEnabled(boolean drawLayersEnabled) {
        this.drawLayersEnabled = drawLayersEnabled;
    }
}
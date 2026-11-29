package ramLabs.namespace.common.arEngine.views;

import android.graphics.Canvas;
import android.graphics.Paint;

import ramLabs.namespace.common.arEngine.ArEngine;
import ramLabs.namespace.common.arEngine.entities.ArPointOfInterest;
import ramLabs.namespace.common.util.Metrics;

public class PoisLayer implements ARLayer {

    private final Paint pincelLine;

    public PoisLayer() {

        pincelLine = new Paint(Paint.ANTI_ALIAS_FLAG);
        pincelLine.setStrokeWidth(3 * Metrics.Density);
        pincelLine.setStyle(Paint.Style.STROKE);

    }

    @Override
    public void drawOnCanvas(Canvas canvas) {

        if (ArEngine.TargetedPoints != null) {
            for (ArPointOfInterest poi : ArEngine.TargetedPoints) {
                poi.onDraw(canvas, pincelLine);
            }
        }
    }

    @Override
    public void destroy() {

    }
}

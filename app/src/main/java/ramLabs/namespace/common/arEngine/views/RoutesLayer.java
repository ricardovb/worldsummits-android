package ramLabs.namespace.common.arEngine.views;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;

import ramLabs.namespace.common.arEngine.ArEngine;
import ramLabs.namespace.common.arEngine.entities.ArRoute;
import ramLabs.namespace.common.util.Metrics;
import ramLabs.namespace.common.util.UITools;

public class RoutesLayer implements ARLayer {

    private Paint bckpincel = null;
    private Paint pincel3 = null;
    private Paint pincelLine = null;

    public RoutesLayer() {

        bckpincel = new Paint(Paint.ANTI_ALIAS_FLAG);
        bckpincel.setColor(Color.BLACK);
        bckpincel.setStrokeWidth(Metrics.Density);
        bckpincel.setStyle(Paint.Style.FILL_AND_STROKE);

        pincel3 = new Paint(Paint.ANTI_ALIAS_FLAG);
        pincel3.setColor(Color.WHITE);
        pincel3.setStrokeWidth(Metrics.Density);
        pincel3.setStyle(Paint.Style.FILL_AND_STROKE);
        pincel3.setTextSize(UITools.TextSize);

        pincelLine = new Paint(Paint.ANTI_ALIAS_FLAG);
        pincelLine.setStrokeWidth(3 * Metrics.Density);
        pincelLine.setStyle(Paint.Style.STROKE);

    }

    @Override
    public void drawOnCanvas(Canvas canvas) {
        if ((ArEngine.TargetedRoutes != null)) {
            for (ArRoute arRoute: ArEngine.TargetedRoutes.values()) {
                if (!arRoute.isRollbackRoute) {
                    arRoute.onDraw(canvas, pincelLine, pincel3, bckpincel);
                }
            }
        }
    }

    @Override
    public void destroy() {

    }
}

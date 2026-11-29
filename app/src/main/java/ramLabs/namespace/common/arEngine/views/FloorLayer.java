package ramLabs.namespace.common.arEngine.views;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;

import ramLabs.namespace.common.arEngine.ArEngine;
import ramLabs.namespace.common.util.Metrics;
import ramLabs.namespace.common.util.UITools;

public class FloorLayer implements ARLayer {

    private final Paint pincelFloor;

    public FloorLayer() {

        pincelFloor = new Paint(Paint.ANTI_ALIAS_FLAG);
        pincelFloor.setColor(Color.rgb(200, 200, 200));
        pincelFloor.setStrokeWidth(Metrics.Density);
        pincelFloor.setStyle(Paint.Style.STROKE);

    }

    @Override
    public void drawOnCanvas(Canvas canvas) {
        canvas.drawLine(-UITools.SegmentSize, ArEngine.Floor, UITools.SegmentSize, ArEngine.Floor, pincelFloor);
        canvas.drawLine(canvas.getWidth() - UITools.SegmentSize, ArEngine.Floor, canvas.getWidth() + UITools.SegmentSize, ArEngine.Floor, pincelFloor);
    }

    @Override
    public void destroy() {

    }

}

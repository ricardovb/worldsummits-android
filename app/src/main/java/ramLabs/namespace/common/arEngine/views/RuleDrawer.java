package ramLabs.namespace.common.arEngine.views;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;

import ramLabs.namespace.common.util.Metrics;
import ramLabs.namespace.common.util.UITools;

class RuleDrawer {

    private static RuleDrawer theRule;
    private static final float STEP = 0.033f;

    private final String objectId;
    private double distance;
    private final float centerX;
    private final float bottomY;

    private float incX;
    private float incY;
    private float pecent;
    private float gAlpha = 1f;
    private final float farRuleSize;

    private Paint pincelRule = null;

    private RuleDrawer(String objectId, float x, float y, double distance, float centerX, float bottomY) {
        this.objectId = objectId;
        this.distance = distance;
        this.centerX = centerX;
        this.bottomY = bottomY;

        farRuleSize = Metrics.CropValue(Math.round((5f / distance) / 2.5f), 2f, 16f) * Metrics.Density;
        incX = x - centerX;
        incY = y - bottomY;

        pincelRule = new Paint(Paint.ANTI_ALIAS_FLAG);
        pincelRule.setStrokeWidth(3 * Metrics.Density);
        pincelRule.setStyle(Paint.Style.STROKE);
    }

    private void draw(Canvas canvas) {

        pincelRule.setColor(Color.LTGRAY);
        pincelRule.setStyle(Paint.Style.FILL);

        Path wallpath = new Path();
        float cx, cy, prevY, size, prevXleft, prevXrigth, cXleft, cXrigth, alpha;

        final float RULE_WIDTH = centerX / 7f;
        size = RULE_WIDTH;
        prevXleft = centerX - size;
        prevXrigth = centerX + size;
        prevY = bottomY;

        for (float p = 0.0f; p < pecent; p += STEP) {
            alpha = Metrics.CropValue(250 - (int) (12 * distance * p), 100, 240);

            cx = ((incX * p) + centerX);
            size = (RULE_WIDTH * (1f - p) + farRuleSize);
            cXleft = cx - size;
            cXrigth = cx + size;

            cy = ((incY * p) + bottomY);

            pincelRule.setAlpha((int)(alpha * gAlpha));
            canvas.drawLine(prevXleft, prevY, cXleft, cy, pincelRule);
            canvas.drawLine(prevXrigth, prevY, cXrigth, cy, pincelRule);

            wallpath.reset();
            wallpath.moveTo(prevXleft, prevY);

            wallpath.lineTo(prevXleft, prevY);
            wallpath.lineTo(cXleft, cy);
            wallpath.lineTo(cXrigth, cy);
            wallpath.lineTo(prevXrigth, prevY);

            wallpath.close();

            pincelRule.setAlpha(pincelRule.getAlpha() / 2);
            canvas.drawPath(wallpath, pincelRule);

            prevXleft = cXleft;
            prevXrigth = cXrigth;
            prevY = cy;
        }

        if (pecent < 1f) {
            pecent += STEP;
        } else if (gAlpha > 0.03f) {
            gAlpha -= 0.026f;
            pincelRule.setColor(Color.WHITE);
            pincelRule.setAlpha((int)(220 * gAlpha));
            pincelRule.setTextSize(UITools.TextSize * 0.9f);

            final float initP = 0.72f;
            final float endP = 0.95f;

            size = RULE_WIDTH;
            cx = ((incX * initP) + centerX) + (size * 1.25f);
            prevXleft = cx - size;
            prevXrigth = cx + size;
            prevY = (incY * initP) + bottomY;

            size = (size *(1f - endP) + farRuleSize);
            cx = ((incX * endP) + centerX) + (size * 1.05f);
            cXleft = cx - size;
            cXrigth = cx + size;
            cy = ((incY * endP) + bottomY);

            wallpath.reset();
            wallpath.moveTo(prevXleft, prevY);

            wallpath.lineTo(prevXleft, prevY);
            wallpath.lineTo(cXleft, cy);
            wallpath.lineTo(cXrigth, cy);
            wallpath.lineTo(prevXrigth, prevY);

            wallpath.close();

            canvas.drawTextOnPath(Metrics.distanceToString(distance), wallpath, 0, 0, pincelRule);

            pincelRule.setTextSize(UITools.TextSize);
        } else {
            theRule = null;
        }
    }

    public static void drawRule(String objectId, float x, float y, double distance, Canvas canvas) {

        if (x > -1) {
            if ((theRule != null) && (theRule.objectId.equals(objectId))) {
                theRule.distance = distance;
                theRule.incX = x - theRule.centerX;
                theRule.incY = y - theRule.bottomY;
                if (theRule.gAlpha < 0.95f) {
                    theRule.gAlpha += 0.02;
                }
            } else {
                theRule = new RuleDrawer(objectId, x, y, distance, canvas.getWidth() / 2f, canvas.getHeight() * 1.5f);
            }
        }

    }

    public static void onDraw(Canvas canvas) {
        if (theRule != null) {
            theRule.draw(canvas);
        }
    }
}

package ramLabs.namespace.common.arEngine.views;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.os.SystemClock;

import ramLabs.namespace.common.arEngine.ArEngine;
import ramLabs.namespace.common.arEngine.entities.ArRoute;
import ramLabs.namespace.common.arEngine.entities.ArWayPoint;
import ramLabs.namespace.common.engines.RouteRecorder;
import ramLabs.namespace.common.entities.WayPoint;
import ramLabs.namespace.common.helpers.PoiBitmapsHelper;
import ramLabs.namespace.common.util.Log;
import ramLabs.namespace.common.util.Metrics;
import ramLabs.namespace.common.util.ResourcesTool;
import ramLabs.namespace.common.util.UITools;

public class RouteNavigatorLayer implements ARLayer {

    private final RouteRecorder routeRecorder;
    private ArRoute tmpRoute;

    private Paint bckpincel = null;
    private Paint pincelText = null;
    private Paint pincelLine = null;

    private Bitmap rollbackWayPointScaledBmp;
    private int lastSelectedrollbackWayPointSize = -1;

    private boolean blink = false;
    private long lastBlinkMilis = 0;

    private final Context context;

    public RouteNavigatorLayer(Context context) {

        this.context = context;

        routeRecorder = RouteRecorder.GetInstance();

        bckpincel = new Paint(Paint.ANTI_ALIAS_FLAG);
        bckpincel.setColor(Color.argb(255, 242, 235, 17));
        bckpincel.setStrokeWidth(Metrics.Density);
        bckpincel.setStyle(Paint.Style.FILL_AND_STROKE);

        pincelText = new Paint(Paint.ANTI_ALIAS_FLAG);
        pincelText.setColor(Color.BLACK);
        pincelText.setStrokeWidth(Metrics.Density);
        pincelText.setStyle(Paint.Style.FILL_AND_STROKE);
        pincelText.setTextSize(UITools.TextSize);

        pincelLine = new Paint(Paint.ANTI_ALIAS_FLAG);
        pincelLine.setStrokeWidth(3 * Metrics.Density);
        pincelLine.setStyle(Paint.Style.STROKE);
        pincelLine.setColor(Color.WHITE);
    }

    @Override
    public void drawOnCanvas(Canvas canvas) {

        if ((ArEngine.TargetedRoutes != null)
            && (routeRecorder.GetWalkedRoute() != null)) {
            tmpRoute = ArEngine.TargetedRoutes.get(routeRecorder.GetWalkedRoute().Id);
        }

        if (tmpRoute != null) {
            ArWayPoint rollbackViewerWp = null;
            WayPoint rollbackWp = routeRecorder.GetRollbackWayPoint();

            pincelLine.setStrokeWidth(3 * Metrics.Density);
            pincelLine.setStyle(Paint.Style.STROKE);
            pincelLine.setColor(Color.WHITE);

            for (ArWayPoint wayPoint : tmpRoute.wayPoints) {
                try {
                    if (wayPoint.Index == 0) {
                        final String waypointTxt = context.getString(ResourcesTool.Instance.routenavigatoractivity_routestart, Metrics.distanceToString(wayPoint.distance));
                        UITools.drawTextLegend(waypointTxt, wayPoint.drawX, wayPoint.drawY, UITools.RectHeight * 1.5f, canvas, pincelText, pincelLine, bckpincel);
                    }

                    if (wayPoint.Index == rollbackWp.Index) {
                        rollbackViewerWp = wayPoint;
                        break;
                    }
                } catch (Exception ex) {
                    Log.e("Error on onDraw waypoint: ", ex);
                }
            }

            tmpRoute.rollbackWp = rollbackViewerWp;
            tmpRoute.onDraw(canvas, pincelLine, pincelText, bckpincel);

            pincelLine.setAlpha(255);
            pincelLine.setStrokeWidth(3 * Metrics.Density);

            if (rollbackViewerWp != null) {
                try {
                    if (Math.abs(rollbackViewerWp.drawX - canvas.getWidth() / 2) < 150 * Metrics.Density) {

                        Metrics.ScopeX = (int) rollbackViewerWp.drawX;
                        Metrics.ScopeY = (int) rollbackViewerWp.drawY;

                        if (rollbackWayPointScaledBmp != null) {
                            if (lastSelectedrollbackWayPointSize != rollbackViewerWp.GetSize()) {
                                rollbackWayPointScaledBmp.recycle();
                                rollbackWayPointScaledBmp = null;
                                lastSelectedrollbackWayPointSize = rollbackViewerWp.GetSize();
                            }
                        }

                        final float arrowScale = 1.5f;
                        final float size = lastSelectedrollbackWayPointSize * arrowScale;

                        if (rollbackWayPointScaledBmp == null)
                            rollbackWayPointScaledBmp = Bitmap.createScaledBitmap(PoiBitmapsHelper.GetPoiTypeBitmap(0, 2, false), (int) size, (int) size, false);

                        canvas.drawBitmap(rollbackWayPointScaledBmp, (rollbackViewerWp.drawX - (size / 2)), (rollbackViewerWp.drawY - size), pincelText);

                    } else {

                        final double X = Metrics.CenterX - rollbackViewerWp.drawX;
                        final double Y = Metrics.CenterY - rollbackViewerWp.drawY;

                        int m = 3;

                        if (Math.abs(rollbackViewerWp.drawX - canvas.getWidth() / 2) < 150 * Metrics.Density)
                            m = 4;

                        int angle;

                        if (rollbackViewerWp.drawX > Metrics.CenterX)
                            angle = -(int) Math.toDegrees(Math.asin(Y / Math.sqrt((X * X) + (Y * Y))));
                        else
                            angle = (int) Math.toDegrees(Math.asin(Y / Math.sqrt((X * X) + (Y * Y)))) - 180;

                        Bitmap scaledBitmap;

                        if (blink)
                            scaledBitmap = Bitmap.createScaledBitmap(PoiBitmapsHelper.GetBlueBitmap(), (int) UITools.RectHeight * m, (int) UITools.RectHeight * m, false);
                        else
                            scaledBitmap = Bitmap.createScaledBitmap(PoiBitmapsHelper.GetLightBlueBitmap(), (int) UITools.RectHeight * m, (int) UITools.RectHeight * m, false);

                        // create a matrix object
                        Matrix matrix = new Matrix();
                        matrix.setRotate(angle - 90, 15, 15);// anti-clockwise by 90 degrees

                        // create a new bitmap from the original using the matrix to transform the result
                        Bitmap rotatedBitmap = Bitmap.createBitmap(scaledBitmap, 0, 0, scaledBitmap.getWidth(), scaledBitmap.getHeight(), matrix, true);

                        //Draws the arrow
                        canvas.drawBitmap(rotatedBitmap, (float) (Metrics.CenterX + (Math.cos(Math.toRadians(angle)) * (UITools.RectHeight * m))) - (UITools.RectHeight / 2), (float) (Metrics.CenterY + (Math.sin(Math.toRadians(angle)) * (UITools.RectHeight * m))) - (UITools.RectHeight / 2), pincelText);

                        scaledBitmap.recycle();

                        // Blink every 500ms
                        if ((SystemClock.uptimeMillis() - lastBlinkMilis) > 500) {
                            blink = !blink;
                            lastBlinkMilis = SystemClock.uptimeMillis();
                        }

                    }
                } catch (Exception ex) {
                    Log.e("Error on onDraw _rollbackWayPoint: ", ex);
                }
            }
        }
    }

    @Override
    public void destroy() {

        if (rollbackWayPointScaledBmp != null) {
            rollbackWayPointScaledBmp.recycle();
            rollbackWayPointScaledBmp = null;
        }

    }
}

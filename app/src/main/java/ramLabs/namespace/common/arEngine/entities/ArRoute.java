package ramLabs.namespace.common.arEngine.entities;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;

import java.util.ArrayList;
import java.util.List;

import ramLabs.namespace.common.entities.Route;
import ramLabs.namespace.common.util.Metrics;
import ramLabs.namespace.common.util.UITools;

public class ArRoute {

    private final String id;
    public final String name;
    private final int color;
    public final List<ArWayPoint> wayPoints;
    public ArWayPoint onScopeWayPoint = null;
    public ArWayPoint overWp = null;
    public ArWayPoint rollbackWp = null;
    public boolean isRollbackRoute = false;

    private Path wallpath;

    public ArRoute(String routeId, String name, int color) {
        this.id = routeId;
        this.name = name;
        this.color = color;

        wayPoints = new ArrayList<>();
        wallpath = new Path();
    }

    @Override
    public boolean equals(Object o) {
        if (o instanceof ArRoute) {
            return (this.id.equals(((ArRoute)o).id));
        } else if (o instanceof Route) {
            return (this.id.equals(((Route)o).Id));
        }

        return false;
    }

    String getName() {
        return name;
    }

    public ArRoute clone() {
        ArRoute cloned = new ArRoute(id, name, color);
        cloned.overWp = overWp;
        cloned.isRollbackRoute = isRollbackRoute;
        return cloned;
    }

    public void setOverWpByIdx(int index) {
        for (ArWayPoint wayPoint : wayPoints) {
            if (wayPoint.Index == index){
                overWp = wayPoint;
                return;
            }
        }
    }

    public void onDraw(Canvas canvas, Paint pincelLine, Paint pincelText, Paint bckpincel) {

        pincelLine.setStyle(Paint.Style.FILL);

        if ((onScopeWayPoint != null) && (overWp == null)) {
            pincelLine.setColor(Color.RED);
        } else if (overWp != null) {
            pincelLine.setColor(Color.BLUE);
        } else {
            pincelLine.setColor(color);
        }

        float prevXleft = 0, prevXrigth = 0, cXleft = 0, cXrigth = 0;
        boolean prevWasIn = false;
        ArWayPoint prevWayPoint = null;

        for (ArWayPoint wayPoint : wayPoints) {
            try {

                if ((wayPoint != null)
                        && (prevWayPoint != null)) {

                    if (wayPoint.Index == (prevWayPoint.Index + 1)) {

                        if (Math.abs(wayPoint.drawX - Metrics.CenterX) < canvas.getWidth() * 1.5) {

                            if (prevWasIn) {

                                if (overWp != null) {

                                    pincelLine.setColor(Color.argb(wayPoint.alpha, 0, 0, 150));

                                    if (prevWayPoint.Index == overWp.Index) {
                                        prevXleft = Metrics.CenterX * 0.5f;
                                        prevXrigth = Metrics.CenterX * 1.5f;
                                        pincelLine.setColor(Color.argb(wayPoint.alpha, 60, 130, 255));
                                    } else if ((rollbackWp != null) && (wayPoint.Index >= rollbackWp.Index)) {
                                        pincelLine.setColor(Color.argb(wayPoint.alpha, 242, 235, 17));
                                    } else if (wayPoint.Index > overWp.Index) {
                                        pincelLine.setColor(Color.argb(wayPoint.alpha, 60, 130, 255));
                                    }

                                    if ((onScopeWayPoint != null) && (wayPoint.Index <= onScopeWayPoint.Index)) {
                                        pincelLine.setColor(Color.argb(wayPoint.alpha, 160, 230, 255));
                                    }
                                }


                                cXleft = wayPoint.drawX - wayPoint.size;
                                cXrigth = wayPoint.drawX + wayPoint.size;

                                wallpath.reset();
                                wallpath.moveTo(prevXleft, prevWayPoint.drawY);

                                wallpath.lineTo(prevXleft, prevWayPoint.drawY);
                                wallpath.lineTo(cXleft, wayPoint.drawY);
                                wallpath.lineTo(cXrigth, wayPoint.drawY);
                                wallpath.lineTo(prevXrigth, prevWayPoint.drawY);

                                wallpath.close();

                                pincelLine.setAlpha(wayPoint.alpha / 2);
                                canvas.drawPath(wallpath, pincelLine);

                                pincelLine.setAlpha(wayPoint.alpha);
                                canvas.drawLine(prevXleft, prevWayPoint.drawY, cXleft, wayPoint.drawY, pincelLine);
                                canvas.drawLine(prevXrigth, prevWayPoint.drawY, cXrigth, wayPoint.drawY, pincelLine);

                            }

                            prevWasIn = true;

                        }

                    } else {

                        prevWasIn = false;
                        prevWayPoint = null;
                        continue;
                    }

                } else if (wayPoint != null) {
                    wallpath.moveTo(wayPoint.drawX, wayPoint.drawY);
                    cXleft = wayPoint.drawX - wayPoint.size;
                    cXrigth = wayPoint.drawX + wayPoint.size;
                    prevWasIn = (Math.abs(wayPoint.drawX - Metrics.CenterX) < canvas.getWidth() * 1.5);
                }

                prevWayPoint = wayPoint;
                prevXleft = cXleft;
                prevXrigth = cXrigth;

            } catch (Exception ex) {
                //Log.e(Consts.LOG_TAG, "Error on onDraw waypoint: " + ex.getMessage());
            }
        }

        if (onScopeWayPoint != null) {
            pincelLine.setColor(Color.WHITE);
            pincelLine.setAlpha(255);
            pincelLine.setStyle(Paint.Style.STROKE);

            UITools.drawTextLegend(name + "\n" + Metrics.distanceToString(onScopeWayPoint.distance),
                                    onScopeWayPoint.drawX,
                                    onScopeWayPoint.drawY,
                                    UITools.RectHeight * 1.5f,
                                    canvas, pincelText, pincelLine, bckpincel);
        }

    }
}
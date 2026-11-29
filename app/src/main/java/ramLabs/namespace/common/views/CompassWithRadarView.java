package ramLabs.namespace.common.views;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Paint.Style;
import android.location.Location;
import android.util.AttributeSet;
import android.view.View;

import ramLabs.namespace.common.arEngine.entities.ArWayPoint;
import ramLabs.namespace.common.entities.Route;
import ramLabs.namespace.common.entities.WayPoint;
import ramLabs.namespace.common.util.LocationTools;
import ramLabs.namespace.common.util.Log;
import ramLabs.namespace.common.util.Metrics;
import ramLabs.namespace.common.util.ResourcesTool;
import ramLabs.namespace.common.util.UITools;

//import android.util.Log;

public class CompassWithRadarView extends View {

    private float rBearing = 0;
    private float cX = 0;

    private static Paint _txtpincel;
    private static Paint _pincelFloor;

    private float Radious = 50 * Metrics.Density;

    private Route _route;
    private ArWayPoint _rollbackWayPoint;
    private Location _location;

    public CompassWithRadarView(Context context) {
        super(context);
        InstantiateIt();
    }

    public CompassWithRadarView(Context context, AttributeSet attrs) {
        super(context, attrs);
        InstantiateIt();
    }

    private void InstantiateIt() {
        try {
            _txtpincel = new Paint(Paint.ANTI_ALIAS_FLAG);
            _txtpincel.setColor(Color.WHITE);
            _txtpincel.setStrokeWidth(2 * Metrics.Density);
            _txtpincel.setStyle(Style.FILL_AND_STROKE);

            _pincelFloor = new Paint(Paint.ANTI_ALIAS_FLAG);
            _pincelFloor.setColor(Color.rgb(200, 200, 200));
            _pincelFloor.setStrokeWidth(1 * Metrics.Density);
            _pincelFloor.setStyle(Style.STROKE);
        } catch (Exception ex) {
            ////Log.e(TAG, "Error on InstantiateIt: " + ex.getMessage());
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        try {
//			Log.i(Calendar.getInstance().getTimeInMillis() + " - CustomPanelView.onDraw... ");

            canvas.save();

            _txtpincel.setTextSize(UITools.TextSize);
            _txtpincel.setColor(Color.WHITE);

            if (Metrics.ShowCompass) {
                if (cX == 0)
                    cX = (float) (canvas.getWidth() / (Metrics.ButtonControlSize / 1.5)) / 2f;

                final float aX = (float) Math.cos(rBearing) * cX + cX;
                final float aY = (float) Math.sin(rBearing) * cX + cX;

                _txtpincel.setStrokeWidth(2 * Metrics.Density);
                canvas.drawLine(cX, cX, aX, aY, _txtpincel);
            }


            _pincelFloor.setStrokeWidth((Radious / 20f));

            Radious = canvas.getWidth() / 6f;

            final float mapCX = canvas.getWidth() - Radious;
            final float mapCY = Radious;

            _txtpincel.setAlpha(100);
            canvas.drawCircle(mapCX, mapCY, Radious, _txtpincel);
            _txtpincel.setAlpha(255);

            _pincelFloor.setAlpha(185);
            canvas.drawCircle(mapCX, mapCY, Radious, _pincelFloor);
            _pincelFloor.setAlpha(255);

            if (_route != null) {
                double Ldiff = ((_route.MaxLat - _route.MinLat) > (_route.MaxLng - _route.MinLng)) ? (_route.MaxLat - _route.MinLat) : (_route.MaxLng - _route.MinLng);
                if (Ldiff < 0.0003f)
                    Ldiff = 0.0003f;

                if (Ldiff > 0.001f)
                    Ldiff = 0.001f;

                final double scaleTrc = (float) (Radious / Ldiff);

                final float s = (float) Math.sin(-rBearing + (float) Math.PI);
                final float c = (float) Math.cos(-rBearing + (float) Math.PI);

                float prevX, prevY, X, Y, pla, pln, wla, wln;

                WayPoint prevWayPoint = null;
                for (WayPoint wayPoint : _route.Waypoints) {
                    try {
                        if ((wayPoint != null) && (prevWayPoint != null)) {
                            if (LocationTools.Distance(_location.getLatitude(), _location.getLongitude(), wayPoint.latitude, wayPoint.longitude, 'K') < 0.15f) {
                                if (_rollbackWayPoint != null) {
                                    int color = 255 - (_rollbackWayPoint.Index - wayPoint.Index) * 25;
                                    if (color < 30)
                                        color = 30;

                                    if (_rollbackWayPoint.Index == wayPoint.Index) {
                                        _pincelFloor.setColor(Color.BLUE);
                                        _pincelFloor.setAlpha(255);
                                    } else if (_rollbackWayPoint.Index > wayPoint.Index) {
                                        _pincelFloor.setColor(Color.rgb(0, color, 0));
                                        _pincelFloor.setAlpha(255);
                                    } else if (_rollbackWayPoint.Index < wayPoint.Index) {
                                        _pincelFloor.setColor(Color.rgb(color, 0, 0));
                                        _pincelFloor.setAlpha(color);
                                    }
                                }

                                pla = (float) ((prevWayPoint.latitude - _location.getLatitude()) * scaleTrc);
                                pln = (float) ((prevWayPoint.longitude - _location.getLongitude()) * scaleTrc);

                                wla = (float) ((wayPoint.latitude - _location.getLatitude()) * scaleTrc);
                                wln = (float) ((wayPoint.longitude - _location.getLongitude()) * scaleTrc);

                                prevX = (pla * c) - (pln * s) + mapCX;
                                prevY = (pla * s) + (pln * c) + mapCY;
                                X = (wla * c) - (wln * s) + mapCX;
                                Y = (wla * s) + (wln * c) + mapCY;

                                if (Math.sqrt(((X - mapCX) * (X - mapCX)) + ((Y - mapCY) * (Y - mapCY))) < Radious * 1.6f) {
                                    canvas.drawLine(prevX, prevY, X, Y, _pincelFloor);
                                    if (_rollbackWayPoint != null)
                                        if (_rollbackWayPoint.Index == wayPoint.Index)
                                            canvas.drawCircle(X, Y, (Radious / 10f), _pincelFloor);
                                }
                            }
                        }

                        prevWayPoint = wayPoint;
                    } catch (Exception ex) {
                        Log.e("Error on onDraw route.Waypoints: ", ex);
                    }
                }

                _pincelFloor.setStrokeWidth((Radious / 12f));
                _pincelFloor.setColor(Color.BLACK);

                canvas.drawLine(mapCX, mapCY, mapCX, mapCY - (Radious * 2 / 6f), _pincelFloor);
                canvas.drawCircle(mapCX, mapCY, (Radious / 6f), _pincelFloor);
            }

            if (_rollbackWayPoint != null) {
                try {
                    _pincelFloor.setStrokeWidth(1);
                    _txtpincel.setTextSize(UITools.TextSize * 1.7f);
                    _txtpincel.setColor(Color.YELLOW);

                    String msgStr;

                    if (Math.abs(_rollbackWayPoint.drawX - canvas.getWidth() / 2) < 150 * Metrics.Density)
                        msgStr = getContext().getString(ResourcesTool.Instance.routenavigatoractivity_continuewalking) + " " + ((int) (_rollbackWayPoint.distance * 1000)) + "m";
                    else if ((_rollbackWayPoint.drawX - canvas.getWidth() / 2) < 0)
                        msgStr = getContext().getString(ResourcesTool.Instance.routenavigatoractivity_turnleft);
                    else
                        msgStr = getContext().getString(ResourcesTool.Instance.routenavigatoractivity_turnright);

                    canvas.drawText(msgStr, canvas.getWidth() / 2 - (_txtpincel.measureText(msgStr) * 1.1f / 2), (float) (canvas.getHeight() * 3 / 4), _txtpincel);

                } catch (Exception ex) {
                    Log.e("Error on onDraw _rollbackWayPoint: ", ex);
                }
            }

        } catch (Exception ex) {
            Log.e("Error on CompassWithRadarView.onDraw: ", ex);
        }
    }

    public void SetBearing(float bearing, ArWayPoint rollbackWayPoint, Route route, Location location) {
        try {

            rBearing = (float) Math.toRadians(bearing - 90);
            _rollbackWayPoint = rollbackWayPoint;
            _route = route;
            _location = location;

            invalidate();

        } catch (Exception ex) {
            Log.e("Error on CompassWithRadarView.SetBearing: ", ex);
        }
    }
}



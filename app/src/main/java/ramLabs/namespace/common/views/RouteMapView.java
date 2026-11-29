package ramLabs.namespace.common.views;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.location.Location;
import android.os.Handler;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

import ramLabs.namespace.common.engines.ExpansionsManager;
import ramLabs.namespace.common.engines.location.PointOfInterestMgr;
import ramLabs.namespace.common.entities.PointOfInterest;
import ramLabs.namespace.common.entities.Route;
import ramLabs.namespace.common.entities.WayPoint;
import ramLabs.namespace.common.helpers.PoiBitmapsHelper;
import ramLabs.namespace.common.offlineMaps.MapDrawer;
import ramLabs.namespace.common.util.LocationTools;
import ramLabs.namespace.common.util.Log;
import ramLabs.namespace.common.util.Metrics;
import ramLabs.namespace.common.util.UITools;
import worldsummits.ramLabs.namespace.R;


public class RouteMapView extends View {

    public interface RouteMapViewListener {
        void onLocationClicked (double latitude, double longitude);
        void onPointOfInterestClicked (PointOfInterest poi);
        void onSectorClicked (Route sector, int wpIdx);
        void onXYMoved (float x, float y);
    }

    private static final float bottonControlSize = 7.5f;
    private static final float joybottonControlSize = 10f;
    private static final int INVALID_POINTER_ID = -1;
    private static final int REDRAW_MILIS = 25;
    private static final float MIN_ZOOM = 0.0001f;
    private static final float MAX_ZOOM = 50f;

    private static final int SELECTED_ROUTE_COLOR = Color.RED;
    private static final int FOLLOWED_ROUTE_COLOR = Color.GREEN;
    private static final int FOLLOWED_ROUTE_ALPHA = 255;

    private static final int NEAR_ROUTE_COLOR = Color.BLACK;
    private static final int NEAR_ROUTE_ALPHA = 255;

    private Route _route = null;
    private Location _currentLocation = null;

    private HashMap<String, PointOfInterest> _areaPois;
    private List<Route> _nearRoutes;
    private List<Route> _areaSectors;
    private HashMap<String, Integer> _followingSectorIds;

    private int _width;
    private int _height;

    private float _zoom = 1f;

    private float mMovedX = 0f;
    private float mMovedY = 0f;
    private float mLastDownX;
    private float mLastDownY;
    private float mLastTouchX;
    private float mLastTouchY;
    private int mActivePointerID = INVALID_POINTER_ID;

    private ScaleGestureDetector mScaleDetector;

    private Handler _offMapsHandler;

    // Caller Listener hook
    RouteMapViewListener _listener = null;

    // Flags
    private boolean _drawCoverage = false;
    private boolean _offlineMAppsOnTheFly = false;

    // FOV Members
    private double _centerLat;
    private double _centerLng;
    private double _minLat;
    private double _minLng;
    private double _maxLat;
    private double _maxLng;
    private float _centerX;
    private float _centerY;
    double _sideDiff;
    double _scaleTrc;

    // Variables used while drawing, declared here for better draw performance
    // -----------------------------------------------------------------------

    Paint _paint;
    Paint _copyRightPaint;
    private Paint _bckpincel;
    private Paint _pincelLine;

    private float marginX;
    private float _zoomFactor;
    private float _iconSize;

    private float mTempScaleFactor = 1.0f;
    private float mTempPositionX;
    private float mTempPositionY;

    private Bitmap mapBitmap;
    private Bitmap poiBitmap;

    private long mLastRedrawMilis;

    private int lastPoiType = -1;
    private int lastIconSize = -1;
    private boolean lastAscended = false;

    private List<String> _drawnPoiIds;

    private final ReadWriteLock readWriteLock = new ReentrantReadWriteLock();
    private final Lock readLock = readWriteLock.readLock();
    private final Lock writeLock = readWriteLock.writeLock();

    public RouteMapView(Context context) {
        super(context);
        InstantiateIt(context);
    }

    public RouteMapView(Context context, AttributeSet attrs) {
        super(context, attrs);
        InstantiateIt(context);
    }

    private void InstantiateIt(Context context) {
        try {
            mScaleDetector = new ScaleGestureDetector(context, new ScaleListener());
            
            _paint = new Paint(Paint.ANTI_ALIAS_FLAG);
            UITools.setTextSize(10);
            _paint.setTextSize(UITools.TextSize);

            _copyRightPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            _copyRightPaint.setStrokeWidth(Metrics.Density);
            _copyRightPaint.setTextSize(7 * Metrics.Density);
            _copyRightPaint.setStyle(Paint.Style.FILL_AND_STROKE);
            _copyRightPaint.setColor(Color.WHITE);

            _bckpincel = new Paint(Paint.ANTI_ALIAS_FLAG);
            _bckpincel.setColor(FOLLOWED_ROUTE_COLOR);
            _bckpincel.setStrokeWidth(Metrics.Density);
            _bckpincel.setStyle(Paint.Style.FILL_AND_STROKE);
            _bckpincel.setAlpha(180);

            _pincelLine = new Paint(Paint.ANTI_ALIAS_FLAG);
            _pincelLine.setStrokeWidth(Metrics.Density);
            _pincelLine.setStyle(Paint.Style.STROKE);
            _pincelLine.setColor(Color.WHITE);
            _pincelLine.setAlpha(150);

            _iconSize = 20 * Metrics.Density;

            _areaPois = new HashMap<>();
            _drawnPoiIds = new ArrayList<>();

            setZoom(_zoom);

        } catch (Exception ex) {
            Log.e("Error on InstantiateIt: " + ex.getMessage());
        }
    }

    public void destroy()
    {
        writeLock.lock();
        try
        {
            if (mapBitmap != null) {
                mapBitmap.recycle();
                mapBitmap = null;
            }
        }
        finally
        {
            writeLock.unlock();
        }

        if (poiBitmap != null) {
            poiBitmap.recycle();
            poiBitmap = null;
        }

        MapDrawer.OnStop();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec);

        int width = getMeasuredWidth();
        int heigth = getMeasuredHeight();
        Log.d("RouteMapView.onMeasure(), width: " + width + ", heigth: " + heigth);

        setMeasuredDimension(width, heigth);
        setSize(width, heigth);
        updateView();
    }

    @Override
    protected void onDraw(Canvas canvas)
    {
        super.onDraw(canvas);

        readLock.lock();
        try
        {
            if (mapBitmap != null)
            {
                canvas.save();

                if ((mTempPositionX != 0) || (mTempPositionY != 0))
                {
                    canvas.translate(mTempPositionX, mTempPositionY);
                }

                if (mTempScaleFactor != 1.0)
                {
                    canvas.scale(mTempScaleFactor, mTempScaleFactor);
                }

                canvas.drawColor(Color.DKGRAY);
                canvas.drawBitmap(mapBitmap, 0, 0, null);

                canvas.restore();

                if (MapDrawer.AnyMapDrawn())
                {
                    // Draw copyright
                    canvas.drawText(MapDrawer.getCopyright(), 10, 20, _copyRightPaint);
                }

                canvas.drawText(_zoom + "x", 10, getHeight() - 40, _copyRightPaint);
            }
        }
        finally
        {
            readLock.unlock();
        }
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }

    public void setListener(RouteMapViewListener listener)
    {
        _listener = listener;
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {

        //the scale gesture detector should inspect all the touch events
        mScaleDetector.onTouchEvent(event);

        final int action = event.getAction();

        switch (action & MotionEvent.ACTION_MASK)
        {
            case MotionEvent.ACTION_DOWN:
            {
                getParent().requestDisallowInterceptTouchEvent(true);

                //get x and y cords of where we touch the screen
                final float x = event.getX();
                final float y = event.getY();

                //remember where touch event started
                mLastDownX = x;
                mLastDownY = y;
                mLastTouchX = x;
                mLastTouchY = y;

                //save the ID of this pointer
                mActivePointerID = event.getPointerId(0);

                break;
            }

            case MotionEvent.ACTION_MOVE:
            {
                //find the index of the active pointer and fetch its position
                final int pointerIndex = event.findPointerIndex(mActivePointerID);
                final float x = event.getX(pointerIndex);
                final float y = event.getY(pointerIndex);

                if (!mScaleDetector.isInProgress()) {

                    //calculate the distance in x and y directions
                    final float distanceX = x - mLastTouchX;
                    final float distanceY = y - mLastTouchY;

                    // Move cached map image
                    mTempPositionX += distanceX;
                    mTempPositionY += distanceY;

                    invalidate();

                    // Move to new FOV
                    mMovedX += distanceX;
                    mMovedY += distanceY;

                    updateFOV();
                }

                //remember this touch position for next move event
                mLastTouchX = x;
                mLastTouchY = y;

                break;
            }

            case MotionEvent.ACTION_UP:
            {
                getParent().requestDisallowInterceptTouchEvent(false);
                mActivePointerID = INVALID_POINTER_ID;

                if (_listener != null) {
                    //calculate the distance in x and y directions
                    final float x = event.getX();
                    final float y = event.getY();
                    final float distanceX = x - mLastDownX;
                    final float distanceY = y - mLastDownY;
                    final float dist = (float) Math.sqrt((distanceX * distanceX) + (distanceY * distanceY));

                    if (dist < 3) {
                        final double lng = translateXToLng(x);
                        final double lat = translateYToLat(y);

                        // Find closest poi
                        PointOfInterest clickedPoi = null;
                        if (_areaPois != null) {
                            double min_distance = 0.05 * _zoom; // 50m * zoom level

                            for (PointOfInterest poi : _areaPois.values()) {
                                final double d = LocationTools.Distance(lat, lng, poi.latitude, poi.longitude, 'K');
                                if (d < min_distance) {
                                    clickedPoi = poi;
                                    min_distance = d;
                                }
                            }
                        }

                        if (clickedPoi != null) {
                            // The closest was a poi
                            _listener.onPointOfInterestClicked(clickedPoi);
                            return true;
                        } else {
                            // Find closest sector
                            Route clickedSector = null;
                            int wpIdx = -1;

                            if (_areaSectors != null) {
                                final Location clickedLocation = new Location("");
                                clickedLocation.setLatitude(lat);
                                clickedLocation.setLongitude(lng);

                                double min_distance = 0.05 * _zoom; // 50m * zoom level

                                for (Route sector : _areaSectors) {
                                    if (sector.containsLocation(lat, lng)) {
                                        final WayPoint nearestWp = sector.GetNearestWaypoint(clickedLocation);
                                        final double d = LocationTools.Distance(lat, lng, nearestWp.latitude, nearestWp.longitude, 'K');
                                        if (d < min_distance) {
                                            clickedSector = sector;
                                            wpIdx = nearestWp.Index;
                                            min_distance = d;
                                        }
                                    }
                                }
                            }

                            if (clickedSector != null) {
                                // The closest was a sector
                                _listener.onSectorClicked(clickedSector, wpIdx);
                            } else {
                                // Nothing inside min_distance, location clicked
                                _listener.onLocationClicked(lat, lng);
                            }
                        }
                    }
                    else
                    {
                        // Notify map was finished moving
                        _listener.onXYMoved(mMovedX, mMovedY);
                    }
                }
                else
                {
                    performClick();
                }

                break;
            }

            case MotionEvent.ACTION_CANCEL:
            {
                mActivePointerID = INVALID_POINTER_ID;
                break;
            }

            case MotionEvent.ACTION_POINTER_UP:
            {
                //Extract the index of the pointer that left the screen
                final int pointerIndex = (action & MotionEvent.ACTION_POINTER_INDEX_MASK) >> MotionEvent.ACTION_POINTER_INDEX_SHIFT;
                final int pointerId = event.getPointerId(pointerIndex);
                if (pointerId == mActivePointerID) {
                    //Our active pointer is going up Choose another active pointer and adjust
                    final int newPointerIndex = pointerIndex == 0 ? 1 : 0;
                    mLastTouchX = event.getX(newPointerIndex);
                    mLastTouchY = event.getY(newPointerIndex);
                    mActivePointerID = event.getPointerId(newPointerIndex);
                }
                break;
            }
        }

        return true;
    }

    public void updateView() {

        final long now = Calendar.getInstance().getTimeInMillis();

        if (mLastRedrawMilis + REDRAW_MILIS < now)
        {
            mLastRedrawMilis = now;

            redraw();

            mTempPositionX = 0;
            mTempPositionY = 0;

            mTempScaleFactor = 1.0f;
        }
    }

    private void redraw()
    {
        writeLock.lock();

        try
        {
            if (_width == 0 || _height == 0){
                mLastRedrawMilis = 0;
                return;
            }

            //Log.d("RouteMapView.onDraw()...");

            //Create a new image bitmap and attach a brand new canvas to it
            _paint.setStrokeWidth(1);
            _paint.setStyle(Paint.Style.FILL_AND_STROKE);
            _paint.setColor(Color.GRAY);

            if (mapBitmap == null)
            {
                mapBitmap = Bitmap.createBitmap(_width, _height, Bitmap.Config.ARGB_8888);
            }
            else
            {
                mapBitmap.eraseColor(Color.TRANSPARENT);
            }

            Canvas canvas = new Canvas(mapBitmap);

            //Draws offline maps
            if (Metrics.IsOfflineMapsEnabled)
            {
                final float NWLat = translateYToLat (0);
                final float NWLng = translateXToLng (0);
                final float SELat = translateYToLat (_height);
                final float SELng = translateXToLng (_width);

                MapDrawer.DrawMap(canvas, NWLat, NWLng, SELat, SELng, _width, _height, _offlineMAppsOnTheFly, _offMapsHandler);
            }

            //Draws coverage areas
            if (_drawCoverage)
            {
                drawRouteCoverages(canvas, _route);
            }

            _paint.setColor(Color.GRAY);
            _paint.setAlpha(255);

            if (_areaPois != null)
            {
                clearSelectedPois(_areaPois, FOLLOWED_ROUTE_COLOR);
            }

            _drawnPoiIds.clear();

            // Draw near routes
            if (_nearRoutes != null)
            {
                drawNearRoutes(canvas, _nearRoutes);
            }

            if (_areaSectors != null)
            {
                drawSectors(canvas, _areaSectors);
            }

            // Draw route
            if (_route != null)
            {
                drawRecordingRoute(canvas, _route);
            }

            // Draw current location
            if (_currentLocation != null)
            {
                _paint.setColor(Color.YELLOW);

                final float x = translateLngToX (_currentLocation.getLongitude());
                final float y = translateLatToY (_currentLocation.getLatitude());

                canvas.drawCircle(x, y,5f * Metrics.Density, _paint);
            }

            // Draw area points
            if (_areaPois != null)
            {
                drawPois(canvas, _areaPois);
            }

            //Log.d("RouteMapView.onDraw()... end");

            invalidate();
            System.gc();

        } catch (OutOfMemoryError ex) {
            Log.e("Error on RouteMapView.onDraw(): Error... OutOfMemoryError: ", ex);
        } catch (Exception ex) {
            Log.e("Error on RouteMapView.onDraw(),  ", ex);
        }
        finally
        {
            writeLock.unlock();
        }
    }

    public void setRoute(Route route, boolean mustCenterOnLocation) {
        _route = route;

        if ((_currentLocation == null) && mustCenterOnLocation)
        {
            centerOnRoute(route);
        }
    }

    public void centerOnRoute(Route route) {
        if (route != null)
        {
            //final float x = translateLngToX((route.MaxLng + route.MinLng) / 2.0);
            //final float y = translateLatToY((route.MaxLat + route.MinLat) / 2.0);
            //moveToXY(x, y);

            setBounds((route.MaxLat + route.MinLat) / 2f, (route.MaxLng + route.MinLng) / 2f,
                    route.MinLat, route.MinLng,
                    route.MaxLat, route.MaxLng);
        }
    }

    public void setCurrentLocation(Location currentLocation, boolean mustCenterOnLocation) {
        this._currentLocation = currentLocation;

        if (mustCenterOnLocation && (_currentLocation != null) && (_route != null))
        {
            setBounds(_currentLocation.getLatitude(), _currentLocation.getLongitude(),
                    _route.MinLat, _minLng,
                    _route.MaxLat, _route.MaxLng);
        }
    }

    public void centerOnLocation(double lat, double lng) {
        final float x = translateLngToX(lng);
        final float y = translateLatToY(lat);
        moveToXY(x, y);
    }

    private void moveToXY(float x, float y)
    {
        final float centerX = translateLngToX(_centerLng);
        final float centerY = translateLatToY(_centerLat);

        // Move cached map image
        mTempPositionX = centerX - x;
        mTempPositionY = centerY - y;

        invalidate();

        // Move to new FOV
        mMovedX = mTempPositionX;
        mMovedY = mTempPositionY;

        updateFOV();
    }

    public void clearMovedXY()
    {
        mMovedX = 0f;
        mMovedY = 0f;

        updateFOV();
    }

    public void setSize(int width, int height) {
        _width = width;
        _height = height;

        marginX = (float) _width * 0.05f;

        updateFOV();
    }

    public void setZoom(float zoom) {
        setZoom(zoom, true);
    }

    private void setZoom(float zoom, boolean mustUpdateFov) {
        _zoom = Metrics.CropValue(zoom, MIN_ZOOM, MAX_ZOOM);
        _zoomFactor = Metrics.CropValue((1.5f / zoom) / 2f, 0.7f, 1.2f);

        if (mustUpdateFov) {
            updateFOV();
        }
    }

    public void setDrawCoverage(boolean drawCoverage) {
        this._drawCoverage = drawCoverage;
    }

    public void setAreaPois(List<PointOfInterest> areaPois)
    {
        _areaPois.clear();
        for(PointOfInterest poi: areaPois)
        {
            _areaPois.put(poi.Id, poi);
        }
    }

    public void setNearRoutes(List<Route> nearRoutes) {
        _nearRoutes = nearRoutes; // RouteManager.GetInstance().GetNearRoutes(_currentLocation, (Metrics.AreaDistanceOfView * 0.3f))
    }

    public void setAreaSectors(List<Route> areaSectors) {
        _areaSectors = areaSectors;
    }

    public void setFollowingSectorIds(HashMap<String, Integer> followingSectorIds)
    {
        _followingSectorIds = followingSectorIds;
    }

    public void setOffMapsHandler(Handler offMapsHandler) {
        _offMapsHandler = offMapsHandler;
    }

    public void setOfflineMapsOnTheFly(boolean offlineMAppsOnTheFly)
    {
        _offlineMAppsOnTheFly = offlineMAppsOnTheFly;
    }

    private void setBounds(double lat, double lng, double minLat, double minLng, double maxLat, double maxLng)
    {
        _centerLat = lat;
        _centerLng = lng;
        _minLat = minLat;
        _minLng = minLng;
        _maxLat = maxLat;
        _maxLng = maxLng;

        final double latDiff = _maxLat - _minLat;
        final double lngDiff = _maxLng - _minLng;
        _sideDiff = Metrics.CropValue((latDiff > lngDiff) ? latDiff : lngDiff, 0.003, Double.MAX_VALUE);

        updateFOV();
    }

    private void updateFOV ()
    {
        _scaleTrc = (float) (((_width) * 0.9f) / (_sideDiff * _zoom));

        _centerX = (float) ((_minLng - _centerLng) * _scaleTrc) + mMovedX + (_width * 0.45f);
        _centerY = (float) ((_centerLat - _minLat) * _scaleTrc) + mMovedY + (_height * 0.45f);

        if (_width > 0) {
            updateView();
        }
    }

    private void drawRecordingRoute(Canvas canvas, Route route)
    {
        WayPoint prevWayPoint = null;

        final float routeStrokeWidth = 8 * _zoomFactor * Metrics.Density;
        _paint.setStrokeWidth(routeStrokeWidth);

        poiBitmap = null;

        float x;
        float y;
        float prevX = 0;
        float prevY = 0;

        for (WayPoint wayPoint : route.Waypoints)
        {
            x = translateLngToX (wayPoint.longitude);
            y = translateLatToY (wayPoint.latitude);

            int prevDesn = 0;

            if (prevWayPoint != null)
            {
                double distance = LocationTools.Distance(wayPoint.latitude, wayPoint.longitude, prevWayPoint.latitude, prevWayPoint.longitude, 'K');

                _paint.setColor(Metrics.GetDesnivelColor((int) (((wayPoint.altitude - prevWayPoint.altitude) + prevDesn) / 2f), distance));

                canvas.drawLine(prevX, prevY, x, y, _paint);
            }

            if (wayPoint.PointInfo != null)
            {
                // Draw poi and its rest time if available
                if (!_drawnPoiIds.contains(wayPoint.PointInfo.Id))
                {
                    drawPoi(canvas, wayPoint.PointInfo, x, y, (wayPoint.LastRestMilis > 0) ? " ( " + Metrics.GetTimeStampText(wayPoint.LastRestMilis, false) + " )" : "");
                    _paint.setStrokeWidth(routeStrokeWidth);
                }
            }
            else if (wayPoint.LastRestMilis > 0)
            {
                // Draw rest circle and rest time
                _paint.setColor(Color.BLUE);
                _paint.setAlpha(120);
                canvas.drawCircle(x, y, 3f * _zoomFactor * Metrics.Density, _paint);

                _paint.setAlpha(255);
                _paint.setColor(Color.GRAY);
                _paint.setStrokeWidth(1);
                canvas.drawText(getContext().getString(R.string.tracker_rest) + " " + Metrics.GetTimeStampText(wayPoint.LastRestMilis, false), x + marginX, y, _paint);

                _paint.setStrokeWidth(routeStrokeWidth);
            }

            prevX = x;
            prevY = y;

            prevWayPoint = wayPoint;
        }
    }

    private void drawNearRoutes (Canvas canvas, List<Route> nearRoutes)
    {
        int followedRoutes = 0;

        float x;
        float y;
        float prevX = 0;
        float prevY = 0;

        //Log.i("Redraw() doInBackground... GetOnNearRoutesIds: " + RouteManager.getInstance().GetOnNearRoutesIds(_currentLocation).size());

        for (Route nearRoute : nearRoutes)
        {
            if (!nearRoute.Id.equals(_route.Id))
            {
                WayPoint prevWayPoint = null;
                int idx = 0;
                boolean isFollowedRoute = false;
                int followedWpCount = 0;
                double followedWpDistance = 0;
                _paint.setColor(NEAR_ROUTE_COLOR);
                _paint.setStrokeWidth(4 * _zoomFactor * Metrics.Density);
                int wpstep = Metrics.CropValue((int) (3 * _zoom), 1, 4);
                _paint.setAlpha(NEAR_ROUTE_ALPHA);

                String routeDesc = "";
                WayPoint wayPoint;

                while (idx < nearRoute.Waypoints.size())
                {
                    wayPoint = nearRoute.Waypoints.get(idx);

                    if (_currentLocation != null) {
                        if (!isFollowedRoute && (LocationTools.Distance(wayPoint.latitude, wayPoint.longitude, _currentLocation.getLatitude(), _currentLocation.getLongitude(), 'K') < 0.04f)) {
                            _paint.setColor(nearRoute.RouteColor);

                            _paint.setStrokeWidth(6 * _zoomFactor * Metrics.Density);
                            wpstep = 1;
                            _paint.setAlpha(FOLLOWED_ROUTE_ALPHA);
                            isFollowedRoute = true;
                            followedRoutes++;
                        }
                    }

                    x = translateLngToX (wayPoint.longitude);
                    y = translateLatToY (wayPoint.latitude);

                    if (isFollowedRoute)
                    {
                        followedWpCount++;

                        if ((prevWayPoint != null) && (followedWpCount > 1))
                            followedWpDistance += LocationTools.Distance(wayPoint.latitude, wayPoint.longitude, prevWayPoint.latitude, prevWayPoint.longitude, 'K');

                        if (followedWpCount > 25) {
                            _paint.setStrokeWidth(4 * _zoomFactor * Metrics.Density);
                            wpstep = Metrics.CropValue((int) (3 * _zoom), 1, 4);
                            _paint.setAlpha(NEAR_ROUTE_ALPHA);
                        }

                        // TODO: REVIEW THIS CODE, TRY TO AVOID DEPENDENCY FROM ExpansionsManager AND PointOfInterestMgr
                        if ((wayPoint.PointInfo != null) && (ExpansionsManager.getInstance(null).isTypeAvaliable(wayPoint.PointInfo.Type, wayPoint.PointInfo.IsSuggested)) && (routeDesc.equals("")))
                        {
                            if ((x > 0) && (x < canvas.getWidth()) && (y > 0) && (y < canvas.getHeight()))
                            {
                                if (!_drawnPoiIds.contains(wayPoint.PointInfo.Id) && (_areaPois != null))
                                {
                                    PointOfInterestMgr.GetInstance().AddNewPublishedPoi(wayPoint.PointInfo);
                                }
                            }

                            if (followedWpDistance > Metrics.MinOverPointDistance)
                            {
                                final long estimation = _route.GetEstimation(followedWpDistance);
                                String estimationTxt = "";
                                if (estimation > 0)
                                {
                                    estimationTxt = " (" + Metrics.GetTimeStampText(estimation, false) + ")";
                                }

                                routeDesc = wayPoint.PointInfo.GetName() + " " + getContext().getString(R.string.tracker_distance, String.format(Locale.getDefault(), "%.3f", followedWpDistance)) + estimationTxt;
                            }
                        }
                    }

                    if ((x > 0) && (x < canvas.getWidth()) && (y > 0) && (y < canvas.getHeight()))
                    {
                        if (prevWayPoint != null)
                        {
                            canvas.drawLine(prevX, prevY, x, y, _paint);
                            idx++;

                        } else
                            idx += wpstep;
                    } else
                        idx += wpstep;

                    prevX = x;
                    prevY = y;

                    prevWayPoint = wayPoint;
                }

                if (isFollowedRoute)
                {
                    if (routeDesc.equals(""))
                        routeDesc = nearRoute.Name;

                    _paint.setAlpha(255);
                    _paint.setStrokeWidth(1);

                    canvas.drawText("----- " + routeDesc, (int) (_width / (bottonControlSize * 4f)), (int) (_width / (bottonControlSize * 2.5f)) + (followedRoutes * (int) (_width / (bottonControlSize * 4f))), _paint);
                }
            }
        }
    }

    private void drawSectors (Canvas canvas, List<Route> areaSectors)
    {
        float x;
        float y;
        float prevX = 0;
        float prevY = 0;

        final float dotRadious = 2 * Metrics.Density;
        final float arrowLength = dotRadious * 3.5f;
        final int zoomWpStep = Metrics.CropValue((int) (3.0 * _zoom), 1, 10);

        _paint.setStrokeWidth(dotRadious);

        for (Route sector : areaSectors)
        {
            WayPoint prevWayPoint = null;
            int idx = 0;
            final boolean followingSector = _followingSectorIds.containsKey(sector.Id);
            final int followingWpIdx = (followingSector) ? _followingSectorIds.get(sector.Id) : -1;
            int wpstep = zoomWpStep;
            final boolean drawLines = wpstep == 1.0;

            // Prepare Paint
            if (sector.Selected)
            {
                wpstep = 1;
                _paint.setColor(SELECTED_ROUTE_COLOR);
                _paint.setAlpha(255);
            }
            else if (followingSector)
            {
                wpstep = Metrics.CropValue((int) (1.0f * _zoom), 1, 10);
                _paint.setColor(FOLLOWED_ROUTE_COLOR);
                _paint.setAlpha(FOLLOWED_ROUTE_ALPHA);
            }
            else
            {
                _paint.setColor(NEAR_ROUTE_COLOR);
                _paint.setAlpha(NEAR_ROUTE_ALPHA);
            }

            WayPoint wayPoint;
            double latitude, longitude;

            while (idx < sector.Waypoints.size())
            {
                wayPoint = sector.Waypoints.get(idx);

                // Only draw no followed sectors, and pending waypoints to follow on followed sectors
                if (!followingSector || (followingWpIdx <= idx))
                {
                    longitude = (wayPoint.PointInfo == null) ? wayPoint.longitude : wayPoint.PointInfo.longitude;
                    latitude = (wayPoint.PointInfo == null) ? wayPoint.latitude : wayPoint.PointInfo.latitude;

                    x = translateLngToX (longitude);
                    y = translateLatToY (latitude);

                    if (wayPoint.PointInfo != null)
                    {
                        if (!_areaPois.containsKey(wayPoint.PointInfo.Id))
                        {
                            _areaPois.put(wayPoint.PointInfo.Id, wayPoint.PointInfo);
                        }

                        // Set poi as selected if is a sector destination, not origin
                        _areaPois.get(wayPoint.PointInfo.Id).Selected = _areaPois.get(wayPoint.PointInfo.Id).Selected
                                                                        || (followingSector && (followingWpIdx <= idx));
                    }

                    if ((x > 0) && (x < canvas.getWidth()) && (y > 0) && (y < canvas.getHeight()))
                    {
                        if (prevWayPoint != null)
                        {
                            final float dx = (x - prevX);
                            final float dy = (y - prevY);
                            final float d = (float) Math.sqrt((dx * dx) + (dy * dy));
                            final float ratio = arrowLength / d;

                            if (drawLines) {
                                // Draw straight line between waypoints
                                _paint.setStrokeWidth(Metrics.Density);
                                canvas.drawLine(prevX, prevY, x, y, _paint);
                                _paint.setStrokeWidth(dotRadious);
                            }

                            canvas.drawLine(prevX, prevY, prevX + ((x - prevX) * ratio), prevY + ((y - prevY) * ratio), _paint);
                            canvas.drawCircle(prevX, prevY, dotRadious, _paint);
                        }
                    }

                    prevX = x;
                    prevY = y;

                    prevWayPoint = wayPoint;
                }

                idx += wpstep;
            }
        }
    }

    private void drawPois (Canvas canvas, HashMap<String, PointOfInterest> pois)
    {
        float x;
        float y;

        for (PointOfInterest poi : pois.values())
        {
            x = translateLngToX (poi.longitude);
            y = translateLatToY (poi.latitude);
            if ((x > 0) && (x < canvas.getWidth()) && (y > 0) && (y < canvas.getHeight()) && (!_drawnPoiIds.contains(poi.Id)))
            {
                drawPoi(canvas, poi, x, y, "");
            }
        }
    }

    private void drawPoi (Canvas canvas, PointOfInterest poi, float x, float y, String restText)
    {
        _paint.setColor(Color.WHITE);
        _paint.setStrokeWidth(1);

        final int intIconSize = (int) _iconSize;

        if ((poi.Type != lastPoiType) || (lastIconSize != intIconSize) || (lastAscended != poi.Ascended) || (poiBitmap == null))
        {
            poiBitmap = PoiBitmapsHelper.GetBitmap(poi.Type, poi.Ascended, intIconSize, 0, true);
            lastPoiType = poi.Type;
            lastIconSize = intIconSize;
            lastAscended = poi.Ascended;
        }

        if (poiBitmap != null)
        {
            if (poi.Selected)
            {
                final int cicleRadious = (int)(_iconSize / 1.75f);
                _bckpincel.setColor(poi.SelectedColor);
                _bckpincel.setAlpha(180);

                if (poi.Type == 0)
                {
                    canvas.drawCircle(x,y - (_iconSize / 2), cicleRadious, _bckpincel);
                    canvas.drawCircle(x,y - (_iconSize / 2), cicleRadious, _pincelLine);
                    canvas.drawBitmap(poiBitmap, x - (_iconSize / 2), y - _iconSize, _paint);
                    UITools.drawTextLegend(poi.GetName() + restText, x, y - (_iconSize * 1.35f), 0, canvas, _paint, _pincelLine, _bckpincel);
                }
                else
                {
                    canvas.drawCircle(x, y, cicleRadious, _bckpincel);
                    canvas.drawCircle(x, y, cicleRadious, _pincelLine);
                    canvas.drawBitmap(poiBitmap, x - (_iconSize / 2), y - (_iconSize / 2), _paint);
                    UITools.drawTextLegend(poi.GetName() + restText, x, y - (_iconSize / 1.5f), 0, canvas, _paint, _pincelLine, _bckpincel);
                }
            }
            else
            {
                _bckpincel.setColor(Color.BLACK);
                _bckpincel.setAlpha(140);

                if (poi.Type == 0)
                {
                    canvas.drawBitmap(poiBitmap, x - (_iconSize / 2), y - _iconSize, _paint);
                    UITools.drawTextLegend(poi.GetName() + restText, x, y - (_iconSize * 1.35f), 0, canvas, _paint, _pincelLine, _bckpincel);
                }
                else
                {
                    canvas.drawBitmap(poiBitmap, x - (_iconSize / 2), y - (_iconSize / 2), _paint);
                    UITools.drawTextLegend(poi.GetName() + restText, x, y - (_iconSize / 1.5f), 0, canvas, _paint, _pincelLine, _bckpincel);
                }
            }
        }

        _drawnPoiIds.add(poi.Id);
    }

    private void drawRouteCoverages(Canvas canvas, Route route)
    {
        float x;
        float y;

        final float cobertureRadio = 10 * Metrics.Density;

        _paint.setStrokeWidth(_zoomFactor * Metrics.Density);
        _paint.setColor(Color.BLUE);
        _paint.setAlpha(55);
        _paint.setStyle(Paint.Style.FILL_AND_STROKE);

        canvas.drawCircle((_width / joybottonControlSize) * 2 + marginX, _height - marginX, cobertureRadio, _paint);

        _paint.setAlpha(20);

        for (WayPoint wayPoint : route.Waypoints)
        {
            if (wayPoint.HasCoverage)
            {
                x = translateLngToX (wayPoint.longitude);
                y = translateLatToY (wayPoint.latitude);

                canvas.drawCircle(x, y, cobertureRadio, _paint);
            }
        }

        _paint.setStyle(Paint.Style.FILL_AND_STROKE);
        _paint.setColor(Color.WHITE);
        _paint.setAlpha(155);
        _paint.setStrokeWidth(1);

        canvas.drawText(getContext().getString(R.string.tracker_leyendcoverage), (_width / joybottonControlSize) * 2 + marginX + (cobertureRadio * 3 / 2), _height - marginX, _paint);
    }

    private class ScaleListener extends ScaleGestureDetector.SimpleOnScaleGestureListener {
        @Override
        public boolean onScale(ScaleGestureDetector scaleGestureDetector) {

            final float scaleFactor = scaleGestureDetector.getScaleFactor();

            // Set FOV Zoom
            setZoom(_zoom / scaleFactor);

            // Adjust moved or panned variables
            mMovedX *= scaleFactor;
            mMovedY *= scaleFactor;

            // Fake cached map image zoom
            mTempScaleFactor *= scaleFactor;
            mTempPositionX *= scaleFactor;
            mTempPositionY *= scaleFactor;

            invalidate();

            return true;
        }
    }

    public double getNELat() { return _maxLat; }
    public double getNELng() { return _maxLng; }
    public double getSWLat() { return _minLat; }
    public double getSWLng() { return _minLng; }

    private float translateLatToY (double lat)
    {
        return (float) ((_minLat - lat) * _scaleTrc) + marginX + _centerY;
    }

    private float translateLngToX (double lng)
    {
        return (float) ((lng - _minLng) * _scaleTrc) + marginX + _centerX;
    }

    private float translateXToLng (float x)
    {
        return (float) (((x - marginX - _centerX) / _scaleTrc) + _minLng);
    }

    private float translateYToLat (float y)
    {
        return (float) (((_centerY - y + marginX) / _scaleTrc) + _minLat);
    }

    public void clearSelectedPois() {
        clearSelectedPois(_areaPois, SELECTED_ROUTE_COLOR);
        updateView();
    }

    private void clearSelectedPois (HashMap<String, PointOfInterest> pois, int color)
    {
        if (pois != null) {
            for (PointOfInterest poi : pois.values()) {
                if (poi.SelectedColor == color) {
                    poi.Selected = false;
                }
            }
        }
    }

    public void setSelectedPoi (PointOfInterest poi)
    {
        if (_areaPois != null)
        {
            clearSelectedSectors (_areaSectors);
            clearSelectedPois(_areaPois, SELECTED_ROUTE_COLOR);

            if (!_areaPois.containsKey(poi.Id)) {
                _areaPois.put(poi.Id, poi);
            }

            PointOfInterest areaPoi = _areaPois.get(poi.Id);
            areaPoi.Selected = !areaPoi.Selected;
            areaPoi.SelectedColor = (areaPoi.Selected) ? SELECTED_ROUTE_COLOR : FOLLOWED_ROUTE_COLOR;

            updateView();
        }
    }

    public void clearSelectedSectors() {
        clearSelectedSectors (_areaSectors);
        updateView();
    }

    private void clearSelectedSectors (List<Route> sectors)
    {
        if (sectors != null) {
            for (Route sector : sectors) {
                if (sector.Selected) {
                    for (String poiId : sector.PoiIdexes.keySet()) {
                        if (_areaPois.containsKey(poiId)) {
                            PointOfInterest areaPoi = _areaPois.get(poiId);
                            areaPoi.Selected = false;
                            areaPoi.SelectedColor = FOLLOWED_ROUTE_COLOR;
                        }
                    }

                    sector.Selected = false;
                }
            }
        }
    }

    public void setSelectedSector (Route sector)
    {
        if ((_areaSectors != null) && (_areaPois != null))
        {
            if (!_areaSectors.contains(sector)) {
                _areaSectors.add(sector);
            }

            clearSelectedPois(_areaPois, SELECTED_ROUTE_COLOR);
            clearSelectedSectors (_areaSectors);

            for(Route tmpSector : _areaSectors)
            {
                if (tmpSector.Id.equals(sector.Id))
                {
                    tmpSector.Selected = true;

                    for (String poiId : tmpSector.PoiIdexes.keySet())
                    {
                        if (_areaPois.containsKey(poiId)) {
                            PointOfInterest areaPoi = _areaPois.get(poiId);
                            areaPoi.Selected = tmpSector.Selected;
                            areaPoi.SelectedColor = (areaPoi.Selected) ? SELECTED_ROUTE_COLOR : FOLLOWED_ROUTE_COLOR;
                        }
                    }

                    updateView();

                    return;
                }
            }
        }
    }
}



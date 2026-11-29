package worldsummits.ramLabs.namespace;

import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.location.Criteria;
import android.location.Location;
import android.location.LocationManager;
import android.os.AsyncTask;
import android.os.Bundle;
import android.os.Handler;
import android.os.Message;
import androidx.core.app.ActivityCompat;
import androidx.fragment.app.FragmentActivity;
import android.view.View;
import android.view.View.OnClickListener;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Toast;

import com.google.android.gms.common.ConnectionResult;
import com.google.android.gms.common.GooglePlayServicesUtil;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.GoogleMap.OnInfoWindowClickListener;
import com.google.android.gms.maps.GoogleMap.OnMapLongClickListener;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.gms.maps.model.Polyline;
import com.google.android.gms.maps.model.PolylineOptions;

import java.lang.ref.WeakReference;
import java.util.HashMap;

import ramLabs.namespace.common.engines.GetAltitudeTask;
import ramLabs.namespace.common.engines.LocationEngine;
import ramLabs.namespace.common.engines.RouteManager;
import ramLabs.namespace.common.engines.RouteRecorder;
import ramLabs.namespace.common.engines.WorldSummitsAPI;
import ramLabs.namespace.common.engines.location.PointOfInterestMgr;
import ramLabs.namespace.common.entities.PointOfInterest;
import ramLabs.namespace.common.entities.Route;
import ramLabs.namespace.common.entities.WayPoint;
import ramLabs.namespace.common.helpers.InternetConnectionHelper;
import ramLabs.namespace.common.helpers.PoiBitmapsHelper;
import ramLabs.namespace.common.util.ExceptionHandler;
import ramLabs.namespace.common.util.LocationTools;
import ramLabs.namespace.common.util.Log;
import ramLabs.namespace.common.util.Metrics;
import ramLabs.namespace.common.util.UITools;
import ramLabs.namespace.common.util.image.ImageUtils;

public class MapsActivity extends FragmentActivity {

    private GoogleMap mapView;
    private Polyline routeLine;
    private Marker locationMarker;
    private final HashMap<Marker, String> markerPoints = new HashMap<>();
    private final HashMap<Marker, String> markerRoutes = new HashMap<>();
    private static HashMap<String, PolylineOptions> PolyRoutes = new HashMap<>();

    private Bitmap locationBitmap;

    public static Location SettedLocation;
    public static boolean AltitudeNeeded = true;

    public static Location CurrentLocation;
    private GetAltitudeHandler altHandler;
    private GetAreaPointsHandler areaPointsHandler;

    private static RouteRecorder _routeRecorder = null;

    public static Route SettedRoute = null;

    private float iconSize = 28;

    private boolean WaitingForActivity = false;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        try {
            Thread.setDefaultUncaughtExceptionHandler(new ExceptionHandler(this));

            if (checkPlayServices()) {

                setContentView(R.layout.maps_activity);

                if (!InternetConnectionHelper.isConnectedToInternet(this)) {
                    ShowConnectionError();
                }

                findViewById(R.id.buttonMapExit).setOnClickListener(new OnClickListener() {
                    public void onClick(View v) {
                        SettedLocation = null;
                        finish();
                    }
                });

                findViewById(R.id.buttonMapType).setOnClickListener(new OnClickListener() {
                    public void onClick(View v) {
                        ShowMapTypeDialog();
                    }
                });

                iconSize = 28 * this.getResources().getDisplayMetrics().density;

                SupportMapFragment supportMapFragment = (SupportMapFragment) getSupportFragmentManager().findFragmentById(R.id.mapView);
                mapView = supportMapFragment.getMap();

                // Check if first run
                if (savedInstanceState == null) {
                    // Prevent map from resetting when screen rotated
                    if (mapView != null) {
                        supportMapFragment.setRetainInstance(true);
                        mapView.setMapType(GoogleMap.MAP_TYPE_HYBRID);

                        mapView.setOnInfoWindowClickListener(
                                new OnInfoWindowClickListener() {
                                    @Override
                                    public void onInfoWindowClick(Marker arg0) {
                                        try {
                                            //	  								Log.i(Consts.LOG_TAG, "OnInfoWindowClickListener...");

                                            if (markerPoints.containsKey(arg0)) {
                                                //	  						    		Log.i(Consts.LOG_TAG, "OnInfoWindowClickListener... ShowPointInfo");
                                                ShowPointInfo(markerPoints.get(arg0));
                                            } else if (markerRoutes.containsKey(arg0)) {
                                                //	  						    		Log.i(Consts.LOG_TAG, "OnInfoWindowClickListener... ShowViewRoute");
                                                ShowViewRoute(markerRoutes.get(arg0));
                                            }
                                        } catch (Exception ex) {
                                            //	  		    		        	Log.e(Consts.LOG_TAG, "Error on OnInfoWindowClickListener: " + ex.getMessage());
                                        }
                                    }
                                });

                        findViewById(R.id.buttonSaveLocatonExit).setOnClickListener(new OnClickListener() {
                            public void onClick(View v) {
                                Toast.makeText(MapsActivity.this, getString(R.string.app_main_msg_gettingaltitude), Toast.LENGTH_LONG).show();
                                altHandler = new GetAltitudeHandler(MapsActivity.this);
                                GetAltitudeTask _commitlocationTask = new GetAltitudeTask(CurrentLocation, altHandler);
                                _commitlocationTask.executeOnExecutor(AsyncTask.THREAD_POOL_EXECUTOR);
                            }
                        });
                        findViewById(R.id.buttonSaveLocatonExit).setEnabled(false);

                        areaPointsHandler = new GetAreaPointsHandler(MapsActivity.this);

                        if ((LocationEngine.Location != null) && (CurrentLocation == null))
                            CurrentLocation = LocationEngine.Location;

                        if (CurrentLocation == null) {
                            try {
                                LocationManager lm = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
                                Criteria crit = new Criteria();
                                crit.setAccuracy(Criteria.ACCURACY_FINE);
                                String provider = lm.getBestProvider(crit, true);

                                if (!(ActivityCompat.checkSelfPermission(this, android.Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED && ActivityCompat.checkSelfPermission(this, android.Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED)) {
                                    CurrentLocation = lm.getLastKnownLocation(provider);
                                }

                                if (CurrentLocation != null) {
                                    mapView.animateCamera(CameraUpdateFactory.newLatLngZoom(new LatLng(CurrentLocation.getLatitude(), CurrentLocation.getLongitude()), 16));
                                    PointOfInterestMgr.GetInstance().LoadAreaPois(CurrentLocation, areaPointsHandler, Metrics.AreaDistanceOfView);
                                } else if (mapView.getCameraPosition() != null) {
                                    if (mapView.getCameraPosition().target != null) {
                                        Location tmpLoc = new Location("");
                                        tmpLoc.setLatitude(mapView.getCameraPosition().target.latitude);
                                        tmpLoc.setLongitude(mapView.getCameraPosition().target.longitude);

                                        PointOfInterestMgr.GetInstance().LoadAreaPois(tmpLoc, areaPointsHandler, Metrics.AreaDistanceOfView);
                                    }
                                }

                                mapView.setOnMapLongClickListener(new OnMapLongClickListener() {

                                    @Override
                                    public void onMapLongClick(LatLng latLng) {
                                        CurrentLocation = new Location("");
                                        CurrentLocation.setLatitude(latLng.latitude);
                                        CurrentLocation.setLongitude(latLng.longitude);

                                        findViewById(R.id.buttonSaveLocatonExit).setEnabled(true);

                                        drawLocation();

                                        PointOfInterestMgr.GetInstance().LoadAreaPois(CurrentLocation, areaPointsHandler, Metrics.AreaDistanceOfView);

                                        drawRoute();
                                    }
                                });
                            } catch (Exception ex) {
                                //	    		        	Log.e(Consts.LOG_TAG, "MapsActivity GetLastKnownLocation Error: " + ex.getMessage());
                            }
                        } else {
                            try {
                                mapView.moveCamera(CameraUpdateFactory.newLatLngZoom(new LatLng(CurrentLocation.getLatitude(), CurrentLocation.getLongitude()), 15));

                                drawLocation();

                                PointOfInterestMgr.GetInstance().LoadAreaPois(CurrentLocation, areaPointsHandler, Metrics.AreaDistanceOfView);
                            } catch (Exception ex) {
                                //	    		        	Log.e(Consts.LOG_TAG, "MapsActivity SetLocation Error: " + ex.getMessage());
                            }
                        }

                        drawRoute();
                    } else
                        ShowConnectionError();
                }

            }
        } catch (Exception ex) {
            Log.e("Error on create: " + ex.getMessage());
        }
    }

    private void ShowConnectionError() {
        AlertDialog alertDialog = new AlertDialog.Builder(this).create();

        // Setting Dialog Title
        alertDialog.setTitle(getString(R.string.app_map));

        // Setting Dialog Message
        alertDialog.setMessage(getString(R.string.app_map_connectionerror));

        // Setting alert dialog icon
        alertDialog.setIcon(R.drawable.icon);

        // Setting OK Button
        alertDialog.setButton("OK", new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface dialog, int which) {
            }
        });

        // Showing Alert Message
        alertDialog.show();
    }

    private void drawLocation() {
        try {
            if (locationBitmap == null) {
                Bitmap bmp = ImageUtils.decodeResource(getResources(), R.drawable.pointer);
                locationBitmap = Bitmap.createScaledBitmap(bmp, (int) iconSize, (int) iconSize, false);
            }

            LatLng latLng = new LatLng(CurrentLocation.getLatitude(), CurrentLocation.getLongitude());

            if (locationMarker != null)
                locationMarker.remove();

            locationMarker = mapView.addMarker(new MarkerOptions()
                    .position(latLng)
                    .title(getString(R.string.menu_location))
                    .snippet(latLng.latitude + " : " + latLng.longitude)
                    .icon(BitmapDescriptorFactory.fromBitmap(locationBitmap)));

            drawNearRoutes();
        } catch (OutOfMemoryError e) {
            Log.e("Error on drawLocation OutOfMemoryError", e);
        } catch (Exception e) {
            Log.e("Error on drawLocation ", e);
        }
    }

    private void drawRoute() {
        Route selectedRoute = SettedRoute;

        if (selectedRoute == null)
            RouteManager.GetInstance().GetSelectedRoute();

        if (selectedRoute != null) {

            findViewById(R.id.buttonSaveLocatonExit).setVisibility(View.GONE);

            WayPoint prevWayPoint = null;

            if (routeLine != null)
                routeLine.remove();

            double distance;

            for (WayPoint wayPoint : selectedRoute.Waypoints) {
                try {
                    if ((wayPoint != null) && (prevWayPoint != null)) {
                        distance = LocationTools.Distance(wayPoint.latitude, wayPoint.longitude, prevWayPoint.latitude, prevWayPoint.longitude, 'K');

                        routeLine = mapView.addPolyline(new PolylineOptions()
                                .add(new LatLng(prevWayPoint.latitude, prevWayPoint.longitude), new LatLng(wayPoint.latitude, wayPoint.longitude))
                                .width(5)
                                .color(Metrics.GetDesnivelColor(wayPoint.altitude - prevWayPoint.altitude, distance)));

                        if (wayPoint.LastRestMilis > 0) {
                            mapView.addMarker(new MarkerOptions()
                                    .position(new LatLng(wayPoint.latitude, wayPoint.longitude))
                                    .title(getString(R.string.tracker_rest) + " " + Metrics.GetTimeStampText(wayPoint.LastRestMilis, false))
                                    .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE)));
                        }
                    }

                    prevWayPoint = wayPoint;
                } catch (Exception ex) {
//					Log.e(Consts.LOG_TAG, "Error on onDraw waypoint: " + ex.getMessage());
                }
            }
        }
    }

    private void drawNearRoutes() {
        try {
//	    	Log.i(Consts.LOG_TAG, "drawNearRoutes...");

            Route selectedRoute = SettedRoute;

            if (selectedRoute == null)
                selectedRoute = RouteManager.GetInstance().GetSelectedRoute();

            String selRouteId = "";
            if (selectedRoute != null)
                selRouteId = selectedRoute.Id;

            Location tmpLoc = CurrentLocation;

            if ((mapView != null) && (tmpLoc == null)) {
                if (mapView.getCameraPosition() != null) {
                    if (mapView.getCameraPosition().target != null) {
                        tmpLoc = new Location("");
                        tmpLoc.setLatitude(mapView.getCameraPosition().target.latitude);
                        tmpLoc.setLongitude(mapView.getCameraPosition().target.longitude);
                    }
                }
            }

            if (tmpLoc != null)
                Redraw(tmpLoc, selRouteId);
        } catch (Exception ex) {
            Log.e("Error on drawNearRoutes nearRoute: " + ex.getMessage());
        }
    }

    private MapsRouteDrawer drawer = null;
    private boolean IsOnRedraw = false;

    private void Redraw(Location tmpLoc, String selRouteId) {
        try {
            if (!IsOnRedraw) {
//	    		Log.d("Redraw() called");

                IsOnRedraw = true;

                CancelRouteDrawer();

                PolyRoutes = new HashMap<>();

                drawer = new MapsRouteDrawer(tmpLoc, selRouteId, mapView);
                drawer.executeOnExecutor(AsyncTask.THREAD_POOL_EXECUTOR);

                //Log.i("Redraw() call end");
            }
        } catch (Exception ex) {
            Log.e("Error on Redraw,  ", ex);
            IsOnRedraw = false;
        }
    }

    private void CancelRouteDrawer() {
        if (drawer != null) {
            drawer.cancel(true);
            drawer = null;
        }
    }

    public class MapsRouteDrawer extends AsyncTask<Boolean, Boolean, Boolean> {
        private final Location tmpLoc;
        private final String selRouteId;
        private final GoogleMap mapView;
        HashMap<String, MarkerOptions> markers = new HashMap<>();

        public MapsRouteDrawer(Location atmpLoc, String aselRouteId, GoogleMap amapView) {
            tmpLoc = atmpLoc;
            selRouteId = aselRouteId;
            mapView = amapView;
        }

        @Override
        protected Boolean doInBackground(Boolean... params) {
            try {
                if (tmpLoc != null) {
                    WayPoint prevWayPoint;

                    while (!RouteManager.GetInstance().GetRoutesLoaded()) {
                        if (isCancelled()) {
                            IsOnRedraw = false;
                            return false;
                        }

                        Log.i("drawNearRoutes, waiting for routes...");
                        Thread.sleep(300);
                    }

                    //Log.i("drawNearRoutes... Count: " + RouteManager.GetInstance().GetOnNearRoutesIds(tmpLoc).size() + ", RoutesLoaded: " + RouteManager.GetInstance().RoutesLoaded);

                    for (Route nearRoute : RouteManager.GetInstance().GetNearRoutes(tmpLoc, (Metrics.AreaDistanceOfView * 0.3f))) {
                        if ((!nearRoute.Id.equals(selRouteId)) && (!markerRoutes.containsValue(nearRoute.Id))) {
                            if (isCancelled()) {
                                IsOnRedraw = false;
                                return false;
                            }

                            prevWayPoint = null;

                            Log.i("drawNearRoutes, nearRoute.Id: " + nearRoute.Id);
                            PolylineOptions options = new PolylineOptions().width(5).color(Color.YELLOW).geodesic(true);

                            for (WayPoint wayPoint : nearRoute.Waypoints) {
                                if ((wayPoint != null) && (prevWayPoint != null)) {
                                    options.add(new LatLng(prevWayPoint.latitude, prevWayPoint.longitude), new LatLng(wayPoint.latitude, wayPoint.longitude));
                                } else if (wayPoint != null) {
                                    markers.put(nearRoute.Id, new MarkerOptions()
                                            .position(new LatLng(wayPoint.latitude, wayPoint.longitude))
                                            .title(nearRoute.Name)
                                            .snippet(getString(R.string.app_map_clickfordetails))
                                            .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_YELLOW)));
                                }

                                prevWayPoint = wayPoint;
                            }

                            if (prevWayPoint != null)
                                PolyRoutes.put(nearRoute.Id, options);
                        }
                    }
                }
            } catch (OutOfMemoryError ex) {
                Log.e("Error on MapsRouteDrawer.doInBackground: Error... OutOfMemoryError: ", ex);
            } catch (Exception ex) {
                Log.e("Error on MapsRouteDrawer.doInBackground,  ", ex);
//	        	e.printStackTrace();
            }

            return true;
        }

        protected void onPostExecute(Boolean result) {
            try {
                for (String routeId : PolyRoutes.keySet()) {
                    mapView.addPolyline(PolyRoutes.get(routeId));
                    markerRoutes.put(mapView.addMarker(markers.get(routeId)), routeId);
                }

                markers.clear();
                markers = null;

                PolyRoutes.clear();
                PolyRoutes = null;

                System.gc();
            } catch (OutOfMemoryError ex) {
                Log.e("Error on MapsRouteDrawer.onPostExecute: Error... OutOfMemoryError: ", ex);
            } catch (Exception ex) {
                Log.e("Error on MapsRouteDrawer.onPostExecute,  ", ex);
            } finally {
                IsOnRedraw = false;
            }
        }
    }

    private void drawAreaPoints() {
        try {
            PointOfInterestMgr poiMgr = PointOfInterestMgr.GetInstance();

            if (poiMgr.GetAllAreaPois() != null) {
                Bitmap poiBitmap = null;
                int lastType = -1;
                LatLng latLng;

                for (PointOfInterest poi : poiMgr.GetAllAreaPois()) {
                    try {
                        if (!markerPoints.containsValue(poi.Id)) {
                            if (poi.Type != lastType) {
                                poiBitmap = PoiBitmapsHelper.GetBitmap(poi.Type, poi.Ascended, (int) iconSize, 0, true);
                                lastType = poi.Type;
                            }

                            if (poiBitmap != null) {
                                latLng = new LatLng(poi.latitude, poi.longitude);

                                markerPoints.put(mapView.addMarker(new MarkerOptions()
                                        .position(latLng)
                                        .title(poi.GetName())
                                        .snippet(getString(R.string.app_map_clickfordetails))
                                        .icon(BitmapDescriptorFactory.fromBitmap(poiBitmap))), poi.Id);
                            }
                        }
                    } catch (OutOfMemoryError e) {
                        System.gc();
                        Log.e("Error on drawAreaPoints OutOfMemoryError", e);
                    } catch (Exception ex) {
                        Log.e("Error on drawAreaPoints poi: ", ex);
                    }
                }
            }
        } catch (OutOfMemoryError e) {
            System.gc();
            Log.e("Error on drawAreaPoints OutOfMemoryError", e);
        } catch (Exception ex) {
            Log.e("Error on drawAreaPoints: ", ex);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        try {
            //Log.i(Consts.LOG_TAG, "MapsActivity RESUMED.");
            ConnectRM();
            WaitingForActivity = false;
        } catch (Exception ex) {
            Log.e("Error on onResume, err: " + ex.getMessage());
        }
    }

    @Override
    protected void onPause() {
        try {
            super.onPause();

            CurrentLocation = null;
            PointOfInterestMgr.GetInstance().CancelGetAreaPointsWithTask();
            CancelRouteDrawer();

            if (!WaitingForActivity)
                finish();
        } catch (Exception ex) {
            Log.e("Error on onStop, err: " + ex.getMessage());
        }
    }

    @Override
    protected void onDestroy() {
        try {
            super.onDestroy();

            //Log.i(TAG, "TrackerActivity DESTROYED.");

            if (locationBitmap != null) {
                locationBitmap.recycle();
                locationBitmap = null;
            }

            unbindDrawables(findViewById(R.id.RouteViewerRootView));

            System.gc();
        } catch (Exception ex) {
            Log.e("Error on onDestroy, err: " + ex.getMessage());
        }
    }

    private void unbindDrawables(View view) {
        if (view != null) {
            if (view.getBackground() != null) {
                view.getBackground().setCallback(null);
            }
            if (view instanceof ViewGroup) {
                for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++) {
                    unbindDrawables(((ViewGroup) view).getChildAt(i));
                }

                try {
                    ((ViewGroup) view).removeAllViews();
                } catch (UnsupportedOperationException mayHappen) {
                    // AdapterViews, ListViews and potentially other ViewGroups don’t support the removeAllViews operation
                }
            }
        }
    }

    private void ShowMapTypeDialog() {
        AlertDialog.Builder builderSingle = new AlertDialog.Builder(
                MapsActivity.this);
        builderSingle.setIcon(R.drawable.icon);
        builderSingle.setTitle(getString(R.string.gmaps_select_types));
        final ArrayAdapter<String> arrayAdapter = new ArrayAdapter<>(
                MapsActivity.this,
                android.R.layout.select_dialog_singlechoice);
        arrayAdapter.add(getString(R.string.gmaps_types_satellite));
        arrayAdapter.add(getString(R.string.gmaps_types_normal));
        arrayAdapter.add(getString(R.string.gmaps_types_terrain));
        builderSingle.setNegativeButton(getString(R.string.back),
                new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        UITools.DismissDialog(dialog);
                    }
                });

        builderSingle.setAdapter(arrayAdapter,
                new DialogInterface.OnClickListener() {

                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        String strName = arrayAdapter.getItem(which);

                        if (strName.equals(getString(R.string.gmaps_types_satellite))) {
                            mapView.setMapType(GoogleMap.MAP_TYPE_HYBRID);
                        } else if (strName.equals(getString(R.string.gmaps_types_normal))) {
                            mapView.setMapType(GoogleMap.MAP_TYPE_NORMAL);
                        } else if (strName.equals(getString(R.string.gmaps_types_terrain))) {
                            mapView.setMapType(GoogleMap.MAP_TYPE_TERRAIN);
                        }

                        UITools.DismissDialog(dialog);
                    }
                });
        builderSingle.show();
    }

    private void ShowPointInfo(String poiId) {
        try {
            PointInfoActivity.PoiToShow = PointOfInterestMgr.GetInstance().GetPointFromArea(poiId);
            if (PointInfoActivity.PoiToShow != null) {
                WaitingForActivity = true;
                Toast.makeText(this, getString(R.string.app_main_msg_showing_poi_info), Toast.LENGTH_LONG).show();
                Intent pointInfoIntent = new Intent(getBaseContext(), PointInfoActivity.class);
                startActivityForResult(pointInfoIntent, 0);
            }
        } catch (Exception ex) {
            Log.e("Error on ShowPointInfo,  " + ex.getMessage());
        }
    }

    private void ShowViewRoute(String routeId) {
        try {
            WaitingForActivity = true;
            RouteViewerActivity.TheRouteId = routeId;

            Intent routeViewerActivity = new Intent(getBaseContext(), RouteViewerActivity.class);
            startActivityForResult(routeViewerActivity, 2);
        } catch (Exception ex) {
            Log.e("Error on ShowUploadRoute,  " + ex.getMessage());
        }
    }

    private void showSetAltitude() {
        if (AltitudeNeeded) {
            AlertDialog.Builder alert = new AlertDialog.Builder(this);

            alert.setTitle(getString(R.string.app_map));
            alert.setMessage(getString(R.string.app_map_setAltitude));

            // Set an EditText view to get user input
            final EditText input = new EditText(this);
            input.setInputType(2);
            alert.setView(input);

            alert.setPositiveButton(getString(android.R.string.ok), new DialogInterface.OnClickListener() {
                public void onClick(DialogInterface dialog, int whichButton) {

                    String value = input.getText().toString();

                    if (!value.equals("")) {

                        //Log.i(TAG,"Altitude:  " + value );

                        try {
                            CurrentLocation.setAltitude((double) Integer.parseInt(value));

                            if ((CurrentLocation.getAltitude() > 0) && (CurrentLocation.getAltitude() < 10000)) {
                                commitLocation(CurrentLocation);
                                return;
                            }
                        } catch (Exception ex) {
                            //Log.e(TAG,"Altitude: Error ", ex);
                        }
                    }

                    Toast.makeText(MapsActivity.this, getString(R.string.app_main_location_seterror_alt), Toast.LENGTH_LONG).show();
                }
            });

            alert.setNegativeButton(getString(android.R.string.cancel), new DialogInterface.OnClickListener() {
                public void onClick(DialogInterface dialog, int whichButton) {
                    // Canceled.
                }
            });

            alert.show();
        } else {
            CurrentLocation.setAltitude(10);
            commitLocation(CurrentLocation);
        }
    }

    private void commitLocation(Location location) {
        Toast.makeText(MapsActivity.this, getString(R.string.app_main_msg_preparing_view), Toast.LENGTH_LONG).show();
        SettedLocation = location;
        finish();
    }

    static class GetAltitudeHandler extends Handler {
        private final WeakReference<MapsActivity> mThis;

        GetAltitudeHandler(MapsActivity _this) {
            mThis = new WeakReference<>(_this);
        }

        @Override
        public void handleMessage(Message msg) {
            MapsActivity _this = mThis.get();
            if (_this != null) {
                if (msg.what == 0) {
                    _this.commitLocation(GetAltitudeTask.LastSettedLocation);
                } else if (msg.what == -1) {
                    _this.showSetAltitude();
                }
            }
        }
    }

    static class GetAreaPointsHandler extends Handler {
        private final WeakReference<MapsActivity> mThis;

        GetAreaPointsHandler(MapsActivity _this) {
            mThis = new WeakReference<>(_this);
        }

        @Override
        public void handleMessage(Message msg) {
            MapsActivity _this = mThis.get();
            if (_this != null) {
                _this.drawAreaPoints();
            }
        }
    }

    public static void SetRouteRecorder(RouteRecorder routeRecorder) {
        MapsActivity._routeRecorder = routeRecorder;
    }

    private void ConnectRM() {
        RMHandler _rmHandler = new RMHandler(this);

        if (MapsActivity._routeRecorder != null) {
            MapsActivity._routeRecorder.ConnectHandler(_rmHandler);
        } else {
            WorldSummitsAPI.GetInstance().ConnectHandler(_rmHandler);
        }
    }

    static class RMHandler extends Handler {
        private final WeakReference<MapsActivity> mThis;

        RMHandler(MapsActivity _this) {
            mThis = new WeakReference<>(_this);
        }

        @Override
        public void handleMessage(Message msg) {
            MapsActivity _this = mThis.get();
            if (_this != null) {
                if (msg.what == 0) {
                    //Gps Location recived
                    _this.ReloadLocation();
                } else if (msg.what == 50) {
                    //Routes loaded
//					Log.i(Consts.LOG_TAG, "MapsActivity WsApiHandler: Routes loaded...");
                    _this.drawNearRoutes();
                }

            }
        }
    }

    private void ReloadLocation() {
        try {
            if (MapsActivity._routeRecorder != null) {
                if (MapsActivity._routeRecorder.LastLocation != null) {
                    CurrentLocation = MapsActivity._routeRecorder.LastLocation;
                    mapView.animateCamera(CameraUpdateFactory.newLatLngZoom(new LatLng(CurrentLocation.getLatitude(), CurrentLocation.getLongitude()), mapView.getCameraPosition().zoom));

                    drawLocation();

                    PointOfInterestMgr.GetInstance().LoadAreaPois(CurrentLocation, areaPointsHandler, Metrics.AreaDistanceOfView);

                    drawRoute();
                }

            }
        } catch (Exception ex) {
            Log.e("Error on onDraw waypoint: " + ex.getMessage());
        }
    }

    private boolean checkPlayServices() {
        int status = GooglePlayServicesUtil.isGooglePlayServicesAvailable(this);
        if (status != ConnectionResult.SUCCESS) {
            if (GooglePlayServicesUtil.isUserRecoverableError(status)) {
                showErrorDialog(status);
            } else {
                Toast.makeText(this, "This device is not supported.",
                        Toast.LENGTH_LONG).show();
                finish();
            }
            return false;
        }
        return true;
    }

    private void showErrorDialog(int code) {
        GooglePlayServicesUtil.getErrorDialog(code, this,
                REQUEST_CODE_RECOVER_PLAY_SERVICES).show();
    }

    private static final int REQUEST_CODE_RECOVER_PLAY_SERVICES = 1001;

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        switch (requestCode) {
            case REQUEST_CODE_RECOVER_PLAY_SERVICES:
                if (resultCode == RESULT_CANCELED) {
                    Toast.makeText(this, "Google Play Services must be installed.",
                            Toast.LENGTH_SHORT).show();
                    finish();
                }
                return;
        }
        super.onActivityResult(requestCode, resultCode, data);
    }
}

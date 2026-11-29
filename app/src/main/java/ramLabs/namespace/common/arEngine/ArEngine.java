package ramLabs.namespace.common.arEngine;

import android.content.Context;
import android.graphics.PixelFormat;
import android.location.Location;
import android.os.AsyncTask;
import android.os.Handler;
import android.util.Log;
import android.widget.LinearLayout;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;

import ramLabs.namespace.common.arEngine.entities.ArPointOfInterest;
import ramLabs.namespace.common.arEngine.entities.ArRoute;
import ramLabs.namespace.common.arEngine.views.ARLayerDrawer;
import ramLabs.namespace.common.arEngine.views.FloorLayer;
import ramLabs.namespace.common.arEngine.views.OnScopeLayer;
import ramLabs.namespace.common.arEngine.views.PoisLayer;
import ramLabs.namespace.common.arEngine.views.RoutesLayer;
import ramLabs.namespace.common.entities.PointOfInterest;
import ramLabs.namespace.common.entities.Route;
import ramLabs.namespace.common.helpers.PoiBitmapsHelper;
import ramLabs.namespace.common.util.ArrayTools;
import worldsummits.ramLabs.namespace.Consts;
import worldsummits.ramLabs.namespace.R;

public class ArEngine {

    public final static int LOCATION_UPDATE_IN_PROGRESS = 0;
    public final static int LOCATION_UPDATE_COMPLETE = 1;

    //AR LOCATION DATA
    public static List<ArPointOfInterest> VisiblePoints;
    public static String SelectedPointId = "";
    public static ArPointOfInterest overPoint;
    public static HashMap<String, ArRoute> VisibleRoutes;

    //AR ORIENTATION DATA
    public static List<ArPointOfInterest> TargetedPoints;
    public static HashMap<String, ArRoute> TargetedRoutes;
    public static ArPointOfInterest OnScopePoint = null;
    public static ArPointOfInterest SelectedPoint = null;
    public static int Floor;

    //ViewDrawer
    public static ARLayerDrawer LayerDrawer;

    public static boolean IsRunning = false;
    public static boolean LoadFinished = false;

    private static ArUpdateDataWithLocationTask _updateDataWithLocationTask;
    public static Handler UpdatedHandler;
    public static IArRepository<PointOfInterest> AreaPoisRepository;
    public static IArRepository<Route> AreaRoutesRepository;

    public static void Prepare(Context context, Handler updatedHandler, IArRepository<PointOfInterest> areaPoisRepository, IArRepository<Route> areaRoutesRepository, LinearLayout surfaceView) {

        UpdatedHandler = updatedHandler;
        AreaPoisRepository = areaPoisRepository;
        AreaRoutesRepository = areaRoutesRepository;

        VisiblePoints = new ArrayList<>();
        VisibleRoutes = new HashMap<>();

        TargetedPoints = new ArrayList<>();
        TargetedRoutes = new HashMap<>();

        prepareView(context, surfaceView);
    }

    public synchronized static void UpdateLocation(Location location, double distanceOfView, boolean onlyWaypoints) {

        if (!IsRunning) {
            Log.i(Consts.LOG_TAG, "ArEngine.UpdateLocation.... NOT RUNNING YET!");
            return;
        }

        if (location == null) {
            Log.i(Consts.LOG_TAG, "ArEngine.UpdateLocation.... NO VALID LOCATION!");
            return;
        }

        Log.i(Consts.LOG_TAG, "ArEngine.UpdateLocation....");

        CancelUpdateLocation();

        if (VisiblePoints != null) {
            if (!onlyWaypoints) {
                CleanPoisBitmaps();
                VisiblePoints.clear();
                LoadFinished = false;
            }
        } else {
            VisiblePoints = new ArrayList<>();
            LoadFinished = false;
        }

        if (VisibleRoutes != null) {
            VisibleRoutes.clear();
        } else {
            VisibleRoutes = new HashMap<>();
        }

        overPoint = null;

        _updateDataWithLocationTask = new ArUpdateDataWithLocationTask(location, distanceOfView, onlyWaypoints);
        _updateDataWithLocationTask.executeOnExecutor(AsyncTask.THREAD_POOL_EXECUTOR);
    }

    private static void CancelUpdateLocation() {
        if (_updateDataWithLocationTask != null) {
            Log.i(Consts.LOG_TAG, "ArEngine.CancelUpdateLocation....");
            _updateDataWithLocationTask.cancel(true);
            _updateDataWithLocationTask = null;
            System.gc();
        }
    }

    public static String[] GetPointNames() {
        int numNames = 0;
        String[] summitNames = null;

        List<ArPointOfInterest> orderedSummits = VisiblePoints;

        Collections.sort(orderedSummits, new Comparator<ArPointOfInterest>() {
            @Override
            public int compare(ArPointOfInterest lhs, ArPointOfInterest rhs) {
                return lhs.Name.compareTo(rhs.Name);
            }
        });

        for (ArPointOfInterest summit : orderedSummits) {
            if (numNames == 0) {
                summitNames = new String[1];
            } else {
                summitNames = (String[]) ArrayTools.ResizeArray(summitNames, numNames + 1);
            }

            summitNames[numNames] = summit.Name;
            numNames++;
        }

        return summitNames;
    }

    public static void SetSelectedPointOfInterest(String pointName) {
        try {
            SelectedPointId = "";

            if (pointName.equals(""))
                return;

            for (ArPointOfInterest point : VisiblePoints) {
                if (point.Name.equals(pointName)) {
                    SelectedPointId = point.Id;
                    return;
                }
            }

        } catch (Exception ex) {
            SelectedPointId = "";
        }
    }

    public static List<ArPointOfInterest> getAllSummits() {
        List<ArPointOfInterest> points = new ArrayList<>(TargetedPoints);

        if (OnScopePoint != null)
            points.add(OnScopePoint);

        if (SelectedPoint != null)
            points.add(SelectedPoint);

        return points;
    }

    public static boolean IsVisiblePoint(String pointId) {
        for (ArPointOfInterest point : VisiblePoints) {
            if (point.Id.equals(pointId))
                return true;
        }

        return false;
    }

    private static void ClearData() {
        CleanPoisBitmaps();

        LoadFinished = false;

        overPoint = null;
        VisiblePoints = null;
        VisibleRoutes = null;
        TargetedPoints = null;
        TargetedRoutes = null;

        AreaPoisRepository = null;
        AreaRoutesRepository = null;

        UpdatedHandler = null;
    }

    public static void CleanPoisBitmaps() {
        try {
            if (VisiblePoints != null) {
                for (ArPointOfInterest sPoi : VisiblePoints) {
                    sPoi.Clean();
                }

                PoiBitmapsHelper.CleanPoiTypes();
            }
        } catch (Exception ignored) {}
    }


    //LAYER DRAWER METHODS

    private static void prepareView (Context context, LinearLayout surfaceView) {

        //PREPARES AR MANAGER VIEW
        LayerDrawer = new ARLayerDrawer(context);
        LayerDrawer.getHolder().setFormat(PixelFormat.TRANSLUCENT);
        LayerDrawer.setZOrderMediaOverlay(true);
        surfaceView.addView(LayerDrawer);


        //ADDS LAYERS
        PoisLayer poisLayer = new PoisLayer();
        LayerDrawer.addLayer(poisLayer);

        RoutesLayer routesLayer = new RoutesLayer();
        LayerDrawer.addLayer(routesLayer);

        OnScopeLayer onScopeLayer = new OnScopeLayer(context, R.string.app_customview_distancetxt);
        LayerDrawer.addLayer(onScopeLayer);

        FloorLayer floorLayer = new FloorLayer();
        LayerDrawer.addLayer(floorLayer);
    }

    public static void StartRendering() {
        if (LayerDrawer != null) {
            IsRunning = true;
            LayerDrawer.start();
            LayerDrawer.setDrawLayersEnabled(true);
        }
    }

    public static void RefreshView() {
        if (LayerDrawer != null) {
            LayerDrawer.invalidate();
        }
    }

    public static void onResume() {
        if (LayerDrawer != null) {
            LayerDrawer.resume();
        }

        IsRunning = true;
    }

    public static void onPause() {
        if (LayerDrawer != null) {
            LayerDrawer.pause();
        }

        IsRunning = false;
    }

    public static void onDestroy() {
        if (LayerDrawer != null) {
            LayerDrawer.destroy();
            LayerDrawer = null;
        }

        CancelUpdateLocation();
        ClearData();
    }
}

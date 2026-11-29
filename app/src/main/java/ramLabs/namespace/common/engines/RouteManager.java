package ramLabs.namespace.common.engines;

import android.graphics.RectF;
import android.location.Location;
import android.net.Uri;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

import java.io.File;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;

import ramLabs.namespace.common.engines.routes.RoutesRepository;
import ramLabs.namespace.common.entities.Photo;
import ramLabs.namespace.common.entities.Route;
import ramLabs.namespace.common.entities.WayPoint;
import ramLabs.namespace.common.util.LocationTools;
import ramLabs.namespace.common.util.Log;
import ramLabs.namespace.common.util.Metrics;
import ramLabs.namespace.common.util.ResourcesTool;
import worldsummits.ramLabs.namespace.WSApplication;

public class RouteManager {

    private final static int ROUTES_RELOADED = 50;

    private static RouteManager _instance;

    private RoutesRepository _routesRepo;
    private List<Route> NearRoutes;

    private Location NearRoutesLocation;
    private double NearRoutesDistance = 0;
    private boolean NearRoutesInProgress = false;
    private String _selectedRouteId;

    private Handler wsApiHandler;

    private RouteManager() {
        wsApiHandler = new Handler(Looper.getMainLooper());

        final String ROUTES_LOCATION = (new File(Environment.getExternalStorageDirectory(), WSApplication.AppContext.getString(ResourcesTool.Instance.photo_folder))).getAbsolutePath();
        _routesRepo = new RoutesRepository(ROUTES_LOCATION, new RoutesRepository.IRouteRepositoryCallback() {
            @Override
            public void onRoutesReady() {
                if (wsApiHandler != null) {
                    wsApiHandler.sendEmptyMessage(ROUTES_RELOADED);
                }
            }
        });
    }

    public static RouteManager GetInstance() {
        if (_instance == null)
            _instance = new RouteManager();

        return _instance;
    }

    public void ConnectHandler(Handler handler) {
        wsApiHandler = handler;
    }

    public boolean SaveRoute(Route route) {
        if (_routesRepo.SaveRoute(route))
        {
            return true;
        }
        else {
            Toast.makeText(WSApplication.AppContext, "Error saving route, check app permissions", Toast.LENGTH_SHORT).show();
            return false;
        }
    }

    public boolean SaveRoute(String jsonRoute) {
        try {
            Route route = Route.Import(jsonRoute);
            if (route != null) {
                return SaveRoute(route);
            }

        } catch (Exception ex) {
            Log.e("SaveRoute (String jsonRoute) Error: ", ex);
        }

        return false;
    }

    public void SetActiveRoute(String route_Id, boolean active) {
        try {
            final HashMap<String, Route> routesMap = _routesRepo.GetRoutes();

            if (routesMap == null)
                return;

            if (routesMap.containsKey(route_Id)) {
                if (_selectedRouteId != null) {
                    if (routesMap.containsKey(_selectedRouteId))
                        routesMap.get(_selectedRouteId).IsActive = false;
                }

                routesMap.get(route_Id).IsActive = active;

                if (active)
                    _selectedRouteId = route_Id;
                else
                    _selectedRouteId = null;
            }
        } catch (Exception ex) {
            Log.e("SetActiveRoute Error: ", ex);
        }
    }

    public Route GetLatestRoute() //Changed: 3.1
    {
        Route latestRoute = null;

        try {

            final HashMap<String, Route> routesMap = _routesRepo.GetRoutes();

            if (routesMap == null)
                return null;

            for (Route tmpRoute : routesMap.values()) {
                if (tmpRoute.EndMilis > (Calendar.getInstance().getTimeInMillis() - 432000000)) //5 days for continue route
                {
                    if (latestRoute == null) {
                        latestRoute = tmpRoute;
                    } else if (tmpRoute.EndMilis > latestRoute.EndMilis) {
                        latestRoute = tmpRoute;
                    }
                }
            }
        } catch (Exception ex) {
            Log.e("GetLatestRoute Error: ", ex);
        }

        return latestRoute;
    }

    public Route GetRoute(String route_Id) {
        try {
            final HashMap<String, Route> routesMap = _routesRepo.GetRoutes();

            if (routesMap == null)
                return null;

            if (RouteRecorder.GetInstance().GetWalkedRoute() != null)
                if (RouteRecorder.GetInstance().GetWalkedRoute().Id.equals(route_Id))
                    return RouteRecorder.GetInstance().GetWalkedRoute();

            if (routesMap.containsKey(route_Id))
                return routesMap.get(route_Id);

        } catch (Exception ex) {
            Log.e("GetRoute Error: ", ex);
        }

        return null;
    }

    public String GetRouteIds() {
        StringBuilder route_Ids = new StringBuilder();
        try {

            final Collection<Route> allRoutes = _routesRepo.GetRoutes().values();
            for (Route tmpRoute : allRoutes) {
                route_Ids.append(tmpRoute.Id).append(",");
            }

            if (RouteRecorder.GetInstance().GetWalkedRoute() != null)
                route_Ids.append(RouteRecorder.GetInstance().GetWalkedRoute().Id).append(",");

        } catch (Exception ex) {
            Log.e("GetRoute Error: ", ex);
        }

        return route_Ids.toString();
    }

    public void RemoveRoute(String route_Id)
    {
        try {
            if (_routesRepo.RemoveRoute(route_Id))
            {
                if (_selectedRouteId != null) {
                    if (_selectedRouteId.equals(route_Id)) {
                        _selectedRouteId = null;
                    }
                }

                System.gc();
            }
            else
            {
                Toast.makeText(WSApplication.AppContext, "Error removing route, check app permissions", Toast.LENGTH_SHORT).show();
            }

        }
        catch (Exception ex)
        {
            Toast.makeText(WSApplication.AppContext, "Error removing route, check app permissions", Toast.LENGTH_SHORT).show();
        }
    }

    public void SetRouteAsUploaded(String route_Id, String ticket) {
        try {
            Route route = GetRoute(route_Id);

            if (route != null) {
                route.SetRouteAsUploaded(); //Changed: 3.1
                if (SaveRoute(route)) {
                    AscendedPoisManager.GetInstance().Clear();
                    AscendedPoisManager.GetInstance().Refresh(ticket);
                    //SaveOnLocal ();
                }
            }
        } catch (Exception ex) {
            Log.e("SetRouteAsUploaded Error: ", ex);
        }
    }

    public void SetRouteName(String route_Id, String name) {
        try {
            Route route = GetRoute(route_Id);

            if (route != null) {
                route.Name = name;
                SaveRoute(route);
            }
        } catch (Exception ex) {
            Log.e("SetRouteAsUploaded Error: ", ex);
        }
    }

    public Route GetSelectedRoute() {
        try {
            final HashMap<String, Route> routesMap = _routesRepo.GetRoutes();

            if ((_selectedRouteId != null) && (routesMap != null) && (routesMap.containsKey(_selectedRouteId)))
                return routesMap.get(_selectedRouteId);

            return RouteRecorder.GetInstance().GetWalkedRoute();
        } catch (Exception ex) {
            Log.e("GetSelectedRoute Error: ", ex);
        }

        return null;
    }

    public List<Route> GetNearRoutes(Location location, double maxDistance) {
        try {
            final HashMap<String, Route> routesMap = _routesRepo.GetRoutes();

            if ((routesMap == null) || NearRoutesInProgress) {
                Log.e("GetNearRoutes().. NOT READY!!");
                return new ArrayList<>();
            }

            if ((NearRoutes == null) || (Math.abs(maxDistance - NearRoutesDistance) > 0.05) || (LocationTools.Distance(NearRoutesLocation.getLatitude(), NearRoutesLocation.getLongitude(), location.getLatitude(), location.getLongitude(), 'K') > maxDistance)) {

                NearRoutesInProgress = true;

                Log.i("GetNearRoutes() ....");

                if (NearRoutes == null)
                    NearRoutes = new ArrayList<>();
                else
                    NearRoutes.clear();

                NearRoutesLocation = location;
                NearRoutesDistance = maxDistance;

                boolean isNear;
                int idx;
                int step, smallStep;
                double d;
                WayPoint wayPoint;

                final double discardDistance = Metrics.AreaDistanceOfView * 10.0;
                final double exploreDistance = maxDistance * 10.0;

                for (Route tmpRoute : routesMap.values()) {

                    isNear = false;
                    idx = 0;
                    step = tmpRoute.Waypoints.size() / 15 + 1;
                    smallStep = (step / 6) + 1;

                    while ((!isNear) && (idx < tmpRoute.Waypoints.size())) {
                        wayPoint = tmpRoute.Waypoints.get(idx);
                        d = LocationTools.Distance(NearRoutesLocation.getLatitude(), NearRoutesLocation.getLongitude(), wayPoint.latitude, wayPoint.longitude, 'K');

                        if (d < discardDistance) {
                            if (d < maxDistance) {
                                isNear = true;
                            } else if (d < exploreDistance) {
                                idx += smallStep;
                            } else {
                                idx += step;
                            }
                        } else {
                            idx = tmpRoute.Waypoints.size() + 1;
                        }
                    }

                    if (isNear)
                        NearRoutes.add(tmpRoute);
                }

                Log.i("GetNearRoutes() FINISH ...." + NearRoutes.size() + " near routes");
            }
        } catch (Exception ex) {
            Log.e("GetNearRoutes Error: ", ex);
        }

        NearRoutesInProgress = false;

        return NearRoutes;
    }

    public boolean RemoveRoutePhoto(String path) {
        return _routesRepo.RemoveRoutePhoto(path);
    }

    public void SetPhotoRouteAsUploaded(Photo uploadedPhoto) {
        _routesRepo.SetPhotoRouteAsUploaded(uploadedPhoto);
    }

    public void SetPhotoPoiAsUploaded(Photo uploadedPhoto) {
        _routesRepo.SetPhotoPoiAsUploaded(uploadedPhoto);
    }

    public boolean GetRoutesLoaded() {
        return _routesRepo.RoutesLoaded;
    }

    public Collection<Route> GetRoutes() {
        return _routesRepo.GetRoutes().values();
    }
}
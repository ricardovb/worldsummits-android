package ramLabs.namespace.common.engines.routes;

import android.net.Uri;
import android.os.AsyncTask;
import android.widget.Toast;

import java.io.File;
import java.util.HashMap;

import ramLabs.namespace.common.entities.Photo;
import ramLabs.namespace.common.entities.Route;
import ramLabs.namespace.common.util.FileTools;
import ramLabs.namespace.common.util.Log;
import worldsummits.ramLabs.namespace.WSApplication;

public class RoutesRepository {

    public interface IRouteRepositoryCallback {
        void onRoutesReady();
    }

    private final String _routesDirPath;
    private HashMap<String, Route> _routesMap;
    public boolean RoutesLoaded = false;
    private boolean ReloadingRoutes = false;

    private RouteReloaderTask loader;
    private final IRouteRepositoryCallback _callback;

    public RoutesRepository(String routesDirPath, IRouteRepositoryCallback callback){
        _routesDirPath = routesDirPath;
        _callback = callback;
        _routesMap = new HashMap<>();
        ReloadRoutes();
    }

    private synchronized void ReloadRoutes() {
        try {
            if (!ReloadingRoutes) {
                ReloadingRoutes = true;
                RoutesLoaded = false;

                Log.i("RouteReloaderTask STARTED");

                if (loader != null) {
                    Log.i("RouteReloaderTask CANCELLED");
                    loader.cancel(true);
                    loader = null;
                }

                loader = new RouteReloaderTask(_routesDirPath, new RouteReloaderTask.IRouteReloaderCallback() {
                    @Override
                    public void onRoutesLoaded(HashMap<String, Route> routesMap) {

                        ReloadingRoutes = false;

                        if (_routesMap != null) {
                            _routesMap.clear();
                        }

                        _routesMap = routesMap;
                        RoutesLoaded = true;
                        _callback.onRoutesReady();
                    }

                    @Override
                    public void onError(String msg) {
                        ReloadingRoutes = false;
                        Toast.makeText(WSApplication.AppContext, "Error loading routes. Check app permissions", Toast.LENGTH_SHORT).show();
                    }

                    @Override
                    public void onCancelled() {
                        ReloadingRoutes = false;
                    }
                });
                loader.executeOnExecutor(AsyncTask.THREAD_POOL_EXECUTOR);

            } else {
                Log.i("RouteReloaderTask is WORKING");
            }
        } catch (Exception ex) {
            Log.e("LoadFromLocal Error: ", ex);
        }
    }

    public boolean SaveRoute(Route route) {
        try {
            if (_routesMap == null)
                return false;

            final File sddir = new File(_routesDirPath);
            if (!sddir.exists()) {
                sddir.mkdirs();
            }

            if (FileTools.writeTextFile(route.Export(), _routesDirPath + "/" + route.Id + ".wsr"))
            {
                _routesMap.put(route.Id, route);

                Log.i("SaveRoute: " + route.Id);

                return true;
            }

        } catch (Exception ex) {
            Log.e("SaveRoute Error: ", ex);
        }

        return false;
    }

    public boolean RemoveRoute(String route_Id) {
        try
        {
            if (_routesMap.containsKey(route_Id))
            {
                File file = new File(_routesDirPath + "/" + route_Id + ".wsr");
                if (file.exists())
                    file.delete();

                try {
                    for (Photo photo : _routesMap.get(route_Id).Images) {
                        file = new File(Uri.parse(photo.Path).getPath());
                        if (file.exists())
                            file.delete();
                    }
                } catch (Exception ex) {
                    Log.e("RemoveRoute clear Photos Error: ", ex);
                }

                _routesMap.remove(route_Id);
                return true;
            }
        }
        catch (Exception ex)
        {
            Log.e("RemoveRoute Error: ", ex);
        }

        return false;
    }

    public HashMap<String, Route> GetRoutes() {
        return _routesMap;
    }


    public boolean RemoveRoutePhoto(String path) {
        try {
            if (_routesMap == null)
                return false;

            String route_Id = path.substring(path.lastIndexOf("/") + 1, path.indexOf("_"));

            //Log.i("RemoveRoutePhoto route_Id: " + route_Id);

            Photo selImage = null;
            Route selRoute = _routesMap.get(route_Id);

            if (_routesMap.containsKey(route_Id)) {

                selRoute = _routesMap.get(route_Id);
                for (Photo image : selRoute.Images) {
                    if (image.Path.equals(path)) {
                        selImage = image;
                        break;
                    }
                }

            } else {
                for (Route route : _routesMap.values()) {

                    selRoute = _routesMap.get(route.Id);
                    for (Photo image : route.Images) {
                        if (image.Path.equals(path)) {
                            selImage = image;
                            break;
                        }
                    }

                    if (selImage != null) {
                        break;
                    }
                }
            }

            if (selImage != null) {
                File file = new File(Uri.parse(path).getPath());
                if (file.exists()) {
                    file.delete();
                    selRoute.Images.remove(selImage);

                    SaveRoute(selRoute);

                    //Log.i("RemoveRoutePhoto Path: " + path);

                    System.gc();

                    return true;
                }
            }
            //End Changed: 3.1
        } catch (Exception ex) {
            Log.e("RemoveRoutePhoto Error: ", ex);
        }

        System.gc();
        return false;
    }

    public void SetPhotoRouteAsUploaded(Photo uploadedPhoto) {
        try {
            if (_routesMap == null)
                return;

            if (_routesMap.containsKey(uploadedPhoto.Id)) {
                Route selRoute = _routesMap.get(uploadedPhoto.Id);
                for (Photo image : selRoute.Images) {
                    if (image.Path.equals(uploadedPhoto.Path)) {
                        image.Uploaded = true;
                        SaveRoute(selRoute);
                        return;
                    }
                }
            }
            //End Changed: 3.1
        } catch (Exception ex) {
            Log.e("SetPhotoRouteAsUploaded Error: ", ex);
        }

        System.gc();
    }

    public void SetPhotoPoiAsUploaded(Photo uploadedPhoto) {
        try {
            if (_routesMap == null)
                return;

            for (Route route : _routesMap.values()) {
                for (Photo image : route.Images) {
                    if (image.Path.equals(uploadedPhoto.Path)) {
                        image.Uploaded = true;
                        SaveRoute(route);
                        return;
                    }
                }
            }
        } catch (Exception ex) {
            Log.e("SetPhotoPoiAsUploaded Error: ", ex);
        }

        System.gc();
    }
}

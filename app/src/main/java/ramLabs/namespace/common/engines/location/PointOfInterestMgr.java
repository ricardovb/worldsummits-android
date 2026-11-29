package ramLabs.namespace.common.engines.location;

import android.content.SharedPreferences;
import android.location.Location;
import android.os.AsyncTask;
import android.os.Handler;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import ramLabs.namespace.common.engines.AscendedPoisManager;
import ramLabs.namespace.common.engines.ExpansionsManager;
import ramLabs.namespace.common.entities.PointOfInterest;
import ramLabs.namespace.common.util.ArrayTools;
import ramLabs.namespace.common.util.FileTools;
import ramLabs.namespace.common.util.LocationTools;
import ramLabs.namespace.common.util.Metrics;
import ramLabs.namespace.common.util.XMLfunctions;
import worldsummits.ramLabs.namespace.WSApplication;

public class PointOfInterestMgr {

    public final static int AREAPOIS_UPDATE_IN_PROGRESS = 0;
    public final static int AREAPOIS_UPDATE_COMPLETE = 1;
    public final static int AREAPOIS_WAS_READY = 2;

    private static PointOfInterestMgr _instance;

    public boolean LoadFinished = false;
    public boolean LoadCancelled = false;

    private List<PointOfInterest> AreaPoints;
    public Location AreaLocation;
    private double AreaDistanceOfView = Metrics.AreaDistanceOfView;

    private List<PointOfInterest> _suggestedPois = null;

    private PointOfInterestMgr() {

    }

    public static PointOfInterestMgr GetInstance() {
        if (_instance == null) {
            _instance = new PointOfInterestMgr();
        }

        return _instance;
    }

    private List<PointOfInterest> GetSuggestedPois() {
        if (_suggestedPois == null) {
            LoadSuggestedPois();
        }

        return _suggestedPois;
    }

    private PointOfInterest GetSuggestedPoi(String poiId) {
        if (_suggestedPois == null)
            LoadSuggestedPois();

        for (PointOfInterest poi : _suggestedPois) {
            if (poi.Id.equals(poiId))
                return poi;
        }

        return null;
    }

    private void LoadSuggestedPois() {
        _suggestedPois = new ArrayList<>();
        List<String> jsonSuggestedPois = new ArrayList<>(Arrays.asList(ArrayTools.loadArray(WSApplication.AppSharedPrefs, "suggestedPois")));

        for (String jsonSuggestedPoi : jsonSuggestedPois) {
            PointOfInterest poi = PointOfInterest.Import(jsonSuggestedPoi);
            if (poi != null)
                _suggestedPois.add(poi);
        }
    }

    public void AddNewPublishedPoi(PointOfInterest poi) {
        poi.IsPublic = true;
        poi.IsSuggested = false;
        poi.IsNew = false;
        AddSuggestedPoi(poi);
    }

    public void AddSuggestedPoi(PointOfInterest poi) {
        try {
            if (poi != null) {
                List<String> jsonPois = new ArrayList<>(Arrays.asList(ArrayTools.loadArray(WSApplication.AppSharedPrefs, "suggestedPois")));
                String jsonPoi = poi.Export().toString();

                // Update poi if already suggested
                PointOfInterest oldPoi = null;
                for (PointOfInterest ipoi : GetSuggestedPois()) {
                    if (ipoi.Id.equals(poi.Id)) {
                        String oldJsonPoi = "";

                        for (String tmpJsonPoi : jsonPois) {
                            PointOfInterest tmpPoi = PointOfInterest.Import(tmpJsonPoi);
                            if (tmpPoi.equals(poi)) {
                                oldJsonPoi = tmpJsonPoi;
                                break;
                            }
                        }

                        if (!oldJsonPoi.equals(""))
                            jsonPois.remove(oldJsonPoi);

                        oldPoi = ipoi;
                        break;
                    }
                }

                if (oldPoi != null) {
                    AreaPoints.remove(oldPoi);
                    _suggestedPois.remove(oldPoi);
                }

                jsonPois.add(jsonPoi);
                _suggestedPois.add(poi);

                SharedPreferences.Editor editor = WSApplication.AppSharedPrefs.edit();
                ArrayTools.SaveArray(editor, jsonPois.toArray(new String[jsonPois.size()]), "suggestedPois");
                editor.apply();

                if (AreaPoints != null)
                    AreaPoints.add(poi);
            }
        } catch (Exception ex) {
            //Log.e(Consts.LOG_TAG, "Error on AddSuggestedPoi,  " + ex.getMessage());
        }
    }

    public PointOfInterest GetPointOfInterest(String id) {
        for (PointOfInterest point : AreaPoints) {
            if (point.Id.equals(id)) {
                return point;
            }
        }

        return null;
    }

    //POI MANAGER
    //-------------------------------------------------------------

    public void GetAreaPois(Location location, double distanceOfView, Handler areaPointsHandler) {
        if (!CanUseAreaPois(location, distanceOfView)) {

            clearAreaPoisForLocation(location, distanceOfView);
            LoadPois(distanceOfView, areaPointsHandler);

            if (areaPointsHandler != null) {
                areaPointsHandler.sendEmptyMessage(PointOfInterestMgr.AREAPOIS_UPDATE_COMPLETE);
            }
        }
    }

    public boolean CanUseAreaPois(Location location, double distanceOfView) {
        if ((AreaPoints != null) && (AreaLocation != null) && LoadFinished)
            if (LocationTools.Distance(location.getLatitude(), location.getLongitude(), AreaLocation.getLatitude(), AreaLocation.getLongitude(), 'K') < distanceOfView / 2)
                if (AreaDistanceOfView >= distanceOfView)
                    return true;

        return false;
    }

    public void ResetAreaPois() {
        if (AreaPoints != null)
            AreaPoints.clear();
        else
            AreaPoints = new ArrayList<>();

        LoadFinished = false;
        AreaLocation = null;
        AreaDistanceOfView = Metrics.AreaDistanceOfView;
    }

    private void clearAreaPoisForLocation(Location location, double distanceOfView) {
        if (AreaPoints != null)
            AreaPoints.clear();
        else
            AreaPoints = new ArrayList<>();

        LoadFinished = false;
        AreaLocation = location;
        AreaDistanceOfView = distanceOfView;
    }

    public List<PointOfInterest> GetAllAreaPois() {
        return AreaPoints;
    }

    public void LoadAreaPois(Location location, Handler areaPointsHandler, double distanceOfView) {
        if (CanUseAreaPois(location, distanceOfView))
            areaPointsHandler.sendEmptyMessage(PointOfInterestMgr.AREAPOIS_WAS_READY);
        else
            GetAreaPointsWithTask(location, areaPointsHandler, distanceOfView);
    }

    private void LoadPois(double distanceOfView, Handler areaPointsHandler) {
        try {
            System.gc();
//    		Log.i(Metrics.LOG_TAG, "LoadPois.... STARTED....");

            final double lat = AreaLocation.getLatitude();
            final double lon = AreaLocation.getLongitude();

            int KeyLat = (int) (lat * 10);
            if (lat < 0)
                KeyLat = (int) (lat * 10) - 1;

            int KeyLon = (int) (lon * 10);
            if (lon < 0)
                KeyLon = (int) (lon * 10) - 1;

            if (GetSuggestedPois() != null) {
                for (PointOfInterest suggPoi : GetSuggestedPois()) {
                    AddPoiToArea(suggPoi, distanceOfView, true);
                }
            }

            //Log.i(Metrics.LOG_TAG, "Loading summits.... KeyLat: " + KeyLat + " KeyLon: " + KeyLon);

            LoadPoisFromScuare(KeyLat, KeyLon, distanceOfView);

            boolean finished = false;
            int radious = 1;

            while (!finished) {

                finished = AreaPoints.size() > Metrics.MaxAreaPois;

                for (int i = -radious; i <= radious; i++) {
                    if (finished)
                        break;

                    for (int j = -radious; j <= radious; j++) {
                        if ((_getAreaPointsTask != null) && _getAreaPointsTask.isCancelled()) {
                            return;
                        }

                        if (areaPointsHandler != null) {
                            areaPointsHandler.sendEmptyMessage(PointOfInterestMgr.AREAPOIS_UPDATE_IN_PROGRESS);
                        }

                        if (finished)
                            break;

                        if (((Math.abs(i) == Math.abs(radious))
                                || (Math.abs(j) == Math.abs(radious)))) {
                            if ((i > 0) && (j > 0)) {
                                if (LocationTools.Distance(lat, lon, ((double) KeyLat + i) / 10, ((double) KeyLon + j) / 10, 'K') < distanceOfView) {
                                    LoadPoisFromScuare(KeyLat + i, KeyLon + j, distanceOfView);
                                } else {
                                    finished = true;
                                    break;
                                }
                            } else if ((i < 0) && (j > 0)) {
                                if (LocationTools.Distance(lat, lon, ((double) KeyLat + i + 1) / 10, ((double) KeyLon + j) / 10, 'K') < distanceOfView) {
                                    LoadPoisFromScuare(KeyLat + i, KeyLon + j, distanceOfView);
                                } else {
                                    finished = true;
                                    break;
                                }
                            } else if ((i > 0) && (j < 0)) {
                                if (LocationTools.Distance(lat, lon, ((double) KeyLat + i) / 10, ((double) KeyLon + j + 1) / 10, 'K') < distanceOfView) {
                                    LoadPoisFromScuare(KeyLat + i, KeyLon + j, distanceOfView);
                                } else {
                                    finished = true;
                                    break;
                                }
                            } else if ((i < 0) && (j < 0)) {
                                if (LocationTools.Distance(lat, lon, ((double) KeyLat + i + 1) / 10, ((double) KeyLon + j + 1) / 10, 'K') < distanceOfView) {
                                    LoadPoisFromScuare(KeyLat + i, KeyLon + j, distanceOfView);
                                } else {
                                    finished = true;
                                    break;
                                }
                            } else if (i == 0) {
                                if (j > 0) {
                                    if (LocationTools.Distance(lat, lon, lat, ((double) KeyLon + j) / 10, 'K') < distanceOfView) {
                                        LoadPoisFromScuare(KeyLat, KeyLon + j, distanceOfView);
                                    } else {
                                        finished = true;
                                        break;
                                    }
                                } else {
                                    if (LocationTools.Distance(lat, lon, lat, ((double) KeyLon + j + 1) / 10, 'K') < distanceOfView) {
                                        LoadPoisFromScuare(KeyLat, KeyLon + j, distanceOfView);
                                    } else {
                                        finished = true;
                                        break;
                                    }
                                }
                            } else if (j == 0) {
                                if (i > 0) {
                                    if (LocationTools.Distance(lat, lon, ((double) KeyLat + i) / 10, lon, 'K') < distanceOfView) {
                                        LoadPoisFromScuare(KeyLat + i, KeyLon, distanceOfView);
                                    } else {
                                        finished = true;
                                        break;
                                    }
                                } else {
                                    if (LocationTools.Distance(lat, lon, ((double) KeyLat + i + 1) / 10, lon, 'K') < distanceOfView) {
                                        LoadPoisFromScuare(KeyLat + i, KeyLon, distanceOfView);
                                    } else {
                                        finished = true;
                                        break;
                                    }
                                }
                            }
                        }
                    }
                }

                radious++;
            }

//            Collections.sort(AreaPoints, new Comparator<PointOfInterest>() {
//                @Override
//                public int compare(PointOfInterest lhs, PointOfInterest rhs) {
//                    return wrong;
//                }
//            });

            LoadFinished = true;
            System.gc();
//    		Log.i(Metrics.LOG_TAG, "LoadPois.... FINISHED....");
        } catch (Exception ex) {
//    		Log.e(Metrics.LOG_TAG, "Error on LoadPois, err: " + ex.getMessage());
        }
    }

    private void LoadPoisFromScuare(int lat, int lon, double distanceOfView) {
        try {
            final String latKey = Integer.valueOf(lat).toString().replace("-", "_");
            final String lonKey = Integer.valueOf(lon).toString().replace("-", "_");

            //Read Summits.xml
            final String fileName = "raw/summits_" + latKey + "_" + lonKey;

            //Log.i(Metrics.LOG_TAG, "Loading summits from file: " + fileName + " , _packageName: " + _packageName);

            InputStream stream = WSApplication.AppContext.getResources().openRawResource(WSApplication.AppContext.getResources().getIdentifier(fileName, null, WSApplication.AppContext.getPackageName()));
            String text = FileTools.readTextFile(stream);

            Document doc = XMLfunctions.XMLfromString(text);

            if (doc == null)
                return;

            NodeList nodes = doc.getElementsByTagName("Summit");

            String id;
            String name;
            double latitude;
            double longitude;
            double distance;
            double altitude;
            int type;

            for (int i = 0; i < nodes.getLength(); i++) {
                if (_getAreaPointsTask != null)
                    if (_getAreaPointsTask.isCancelled())
                        return;

                Element e = (Element) nodes.item(i);

                type = Integer.parseInt(XMLfunctions.getValue(e, "type"));

                if (ExpansionsManager.getInstance(null).isTypeAvaliable(type, false)) {
                    latitude = Double.parseDouble(XMLfunctions.getValue(e, "latitude"));
                    longitude = Double.parseDouble(XMLfunctions.getValue(e, "longitude"));
                    distance = LocationTools.Distance(AreaLocation.getLatitude(), AreaLocation.getLongitude(), latitude, longitude, 'K');

                    if (distance < distanceOfView) {
                        id = XMLfunctions.getValue(e, "id");
                        name = XMLfunctions.getValue(e, "name");

                        altitude = Double.parseDouble(XMLfunctions.getValue(e, "altitude"));

                        //poi = new PointOfInterest(id, name, latitude, longitude, (int) altitude, type);
                        //poi.distance = distance;
                        //poi.Size = -1;

                        //AreaPoints.add(poi);

                        AddPoiToArea(new PointOfInterest(id, name, latitude, longitude, (int) altitude, type), distanceOfView, false);

                        //Log.i(Metrics.LOG_TAG, "Added summit: " + name);
                    }
                }
            }
        } catch (Exception ex) {
            //Log.e(Metrics.LOG_TAG, "Error on LoadSummitsFromScuare, err: " + ex.getMessage());
        }

        System.gc();
    }

    private void AddPoiToArea(PointOfInterest point, double distanceOfView, boolean checkDistance) {
        try {

            if (AreaPoints.contains(point))
                return;

            if (!ExpansionsManager.getInstance(null).isTypeAvaliable(point.Type, point.IsSuggested)) //Changed: 3.0
                return;

            //Set point as ascended
            if (point.Type == 0)
                point.Ascended = AscendedPoisManager.GetInstance().IsPoiAscended(point.Id);

            if (checkDistance) {
                double distance = LocationTools.Distance(AreaLocation.getLatitude(), AreaLocation.getLongitude(), point.latitude, point.longitude, 'K');

                if (distance < distanceOfView) {
                    //point.distance = distance;
                    AreaPoints.add(point);
                }
            } else {
                AreaPoints.add(point);
            }

        } catch (Exception ex) {
            ////Log.e(TAG, "Error on LoadSummitsFromScuare, err: " + ex.getMessage());
        }
    }


    // POI MANAGER TOOLS
    public PointOfInterest GetOverPoint(Location location, double minDistance) {
        GetAreaPois(location, Metrics.AreaDistanceOfView, null);

        minDistance = Metrics.CropValue(minDistance, Metrics.MinOverPointDistance, Metrics.MaxOverPointDistance);

        PointOfInterest nearest = null;

        for (PointOfInterest iPoi : AreaPoints) {
            final double distance = LocationTools.Distance(iPoi.latitude, iPoi.longitude, location.getLatitude(), location.getLongitude(), 'K');

            //Log.i(TAG, "Checking distance summit: " + summit.Name + "  --  Distance: " + distance);

            if ((distance < minDistance) && ((Math.abs(location.getAltitude() - iPoi.altitude) / 1000f) < Metrics.MaxOverPointDistance * 2f)) {
                nearest = iPoi;
                minDistance = distance;
            }
        }

//		if (nearest != null)
//			Log.i(TAG, "Location over summit: " + nearest.Name);
//		else
//			Log.i(TAG, "Location has no summit.");

        return nearest;
    }

    public List<PointOfInterest> GetNearestPoints(Location location, double minDistance, double distanceOfView) {
        return GetNearestPoints(location, minDistance, distanceOfView, null);
    }

    public List<PointOfInterest> GetNearestPoints(Location location, double minDistance, double distanceOfView, Handler areaPointsHandler) {
        GetAreaPois(location, distanceOfView, areaPointsHandler);

        List<PointOfInterest> nearest = new ArrayList<>();
        double distance;

        for (PointOfInterest iPoi : AreaPoints) {
            distance = LocationTools.Distance(iPoi.latitude, iPoi.longitude, location.getLatitude(), location.getLongitude(), 'K');
            if (distance < minDistance)
                nearest.add(iPoi);
        }

        return nearest;
    }

    public PointOfInterest GetPointFromArea(String Id) {
        if (AreaPoints != null) {
            for (PointOfInterest iPoi : AreaPoints)
                if (iPoi.Id.equals(Id))
                    return iPoi;
        }

        return null;
    }

    //AREA POINTS TASK
    private GetAreaPointsTask _getAreaPointsTask;
    private void GetAreaPointsWithTask(Location location, Handler areaPointsHandler, double distanceOfView) {
        CancelGetAreaPointsWithTask();
        _getAreaPointsTask = new GetAreaPointsTask(location, distanceOfView, areaPointsHandler);
        _getAreaPointsTask.executeOnExecutor(AsyncTask.THREAD_POOL_EXECUTOR);
    }

    public void CancelGetAreaPointsWithTask() {
        if (_getAreaPointsTask != null) {
//			Log.i(Metrics.LOG_TAG, "CancelGetAreaPointsWithTask.CancelUpdateLocation....");
            _getAreaPointsTask.cancel(true);
            _getAreaPointsTask = null;
            System.gc();
        }
    }

    public List<PointOfInterest> LoadPendingPois() {
        List<PointOfInterest> pendigPois = new ArrayList<>();

        try {
            for (PointOfInterest sPoi : GetSuggestedPois()) {
                if (sPoi.IsNew)
                    pendigPois.add(sPoi);
            }
        } catch (Exception ex) {
            //Log.e(TAG, "LoadPendingPois Error: " + ex.getMessage());
        }

        return pendigPois;
    }

    public void SetPendingPoiAsPublished(String poiId) {
        try {
            for (PointOfInterest sPoi : GetSuggestedPois()) {
                if (sPoi.Id.equals(poiId) && sPoi.IsNew) {
                    sPoi.IsNew = false;
                    AddSuggestedPoi(sPoi);
                    return;
                }
            }
        } catch (Exception ex) {
            //Log.e(TAG, "LoadPendingPois Error: " + ex.getMessage());
        }
    }
}

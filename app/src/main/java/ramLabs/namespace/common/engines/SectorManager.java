package ramLabs.namespace.common.engines;

import android.graphics.RectF;
import android.os.AsyncTask;
import android.os.Environment;

import java.io.File;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collection;
import java.util.List;

import ramLabs.namespace.common.engines.routes.RoutesRepository;
import ramLabs.namespace.common.engines.routes.SectorsSaverTask;
import ramLabs.namespace.common.entities.Route;
import ramLabs.namespace.common.util.LocationTools;
import ramLabs.namespace.common.util.Log;
import ramLabs.namespace.common.util.ResourcesTool;
import worldsummits.ramLabs.namespace.WSApplication;

public class SectorManager {

    public interface IGetAreaRoutesCallback {
        void onAreaRoutesReceived(List<Route> areaRoutes);
        void onError(String msg);
    }

    private static SectorManager _instance;


    private final static long WAIT_TIME = 60000;
    private final static double MIN_AREA_SIZE = 0.15; // Aprox 15 Km at Equator
    private final static double MAX_AREA_SIZE = 1.0;  // Aprox 100 Km at Equator

    private RoutesRepository _sectorsRepo;

    private List<Route> AreaSectors;
    private boolean _waitingToAreaSectorsTask = false;
    private long _latestAreaSectorMilis = 0;

    private SectorManager() {
        AreaSectors = new ArrayList<>();
        final String SECTORS_LOCATION = (new File(Environment.getExternalStorageDirectory(), WSApplication.AppContext.getString(ResourcesTool.Instance.photo_folder)+ "/Sectors")).getAbsolutePath();
        _sectorsRepo = new RoutesRepository(SECTORS_LOCATION, new RoutesRepository.IRouteRepositoryCallback() {
            @Override
            public void onRoutesReady() {

            }
        });
    }

    public static SectorManager GetInstance() {
        if (_instance == null)
            _instance = new SectorManager();

        return _instance;
    }

    public void SaveSector(Route sector) {
        _sectorsRepo.SaveRoute(sector);
    }

    // Returns sectors near a location
    public List<Route> getLocationSectors (double latitude, double longitude)
    {
        final Collection<Route> allSectors = _sectorsRepo.GetRoutes().values();
        List<Route> locationSectors = new ArrayList<>();
        for (Route sector : allSectors)
        {
            if (sector.containsLocation(latitude, longitude))
            {
                locationSectors.add(sector);
            }
        }
        return locationSectors;
    }

    // Returns all the loaded sectors that intersects an area
    private List<Route> getFilteredSectorsByArea (double latNE, double lngNE, double latSW, double lngSW)
    {
        /*

                            0,1 (bottom - North)

        (right - west)-1,0  0,0  1,0 (left - east)

                            0,-1 (top - south)
         */
        List<Route> filteredSectors = new ArrayList<>();

        final RectF requestArea = LocationTools.getArea(latNE, lngSW, latSW, lngNE);

        final Collection<Route> allSectors = _sectorsRepo.GetRoutes().values();
        for (Route sector : allSectors)
        {
            final RectF sectorArea = LocationTools.getArea(sector.MaxLat, sector.MinLng, sector.MinLat, sector.MaxLng);
            if (!((sectorArea.left > requestArea.right)
                  || (sectorArea.right < requestArea.left)
                  || (sectorArea.top > requestArea.bottom)
                  || (sectorArea.bottom < requestArea.top)))
            {
                filteredSectors.add(sector);
            }
        }

        return filteredSectors;
    }

    // Returns sectors in an area. Retrieves new sectors and merge with loaded ones.
    public synchronized void GetAreaSectors(double latNE, double lngNE, double latSW, double lngSW, IGetAreaRoutesCallback callback) {
        try {

            // Sectors still loading from SD?
            if (!_sectorsRepo.RoutesLoaded)
                return;

            // Request was done just a moment ago?
            if (_latestAreaSectorMilis + WAIT_TIME > Calendar.getInstance().getTimeInMillis())
                return;

            // Is the request in progress??
            if (!_waitingToAreaSectorsTask)
            {
                _waitingToAreaSectorsTask = true;

                // Check if requested area is big enough
                if (latNE - latSW < MIN_AREA_SIZE)
                {
                    final double centerLat = (latNE + latSW) / 2.0;
                    latNE = centerLat + (MIN_AREA_SIZE / 2.0);
                    latSW = centerLat - (MIN_AREA_SIZE / 2.0);
                }

                if (lngNE - lngSW < MIN_AREA_SIZE)
                {
                    final double centerLng = (lngNE + lngSW) / 2.0;
                    lngNE = centerLng + (MIN_AREA_SIZE / 2.0);
                    lngSW = centerLng - (MIN_AREA_SIZE / 2.0);
                }

                // Filter sectors in area from all available, the prepare the already fetched id list
                List<Route> filteredSectors = getFilteredSectorsByArea (latNE, lngNE, latSW, lngSW);
                List<String> fetchedRouteIds = new ArrayList<>();
                for (Route sector : filteredSectors)
                {
                    fetchedRouteIds.add(sector.Id); // We only care on notifiying sectors in requestArea, server doesn't bothers others
                }

                // Notify for the moment the stored sectors
                AreaSectors.clear();
                AreaSectors.addAll(filteredSectors);
                callback.onAreaRoutesReceived(AreaSectors);

                // Request area routes to service
                WSServiceAPI.GetAreaRoutes(latNE, lngNE, latSW, lngSW, false, fetchedRouteIds, true, new WSServiceAPI.IGetAreaRoutesCallback() {
                    @Override
                    public void onAreaRoutesReceived(List<Route> areaRoutes) {

                        SectorsSaverTask sectorSaverTask = new SectorsSaverTask(areaRoutes, _sectorsRepo, new SectorsSaverTask.ISectorsSaverCallback() {
                            @Override
                            public void onSectorsSaved(List<Route> sectors) {

                                // Notify downloaded and stored sectors
                                AreaSectors.addAll(sectors);
                                callback.onAreaRoutesReceived(AreaSectors);

                                // If there is no more area sectors, delay requests
                                if (areaRoutes.size() < WSServiceAPI.PAGE_SIZE)
                                {
                                    _latestAreaSectorMilis = Calendar.getInstance().getTimeInMillis();
                                }

                                _waitingToAreaSectorsTask = false;
                            }

                            @Override
                            public void onError(String msg) {
                                Log.e("SectorsSaverTask.ISectorsSaverCallback.onError: " + msg);
                                callback.onError("SectorsSaverTask.ISectorsSaverCallback.onError: " + msg);
                                _latestAreaSectorMilis = Calendar.getInstance().getTimeInMillis(); // Try later, avoid close recalls
                                _waitingToAreaSectorsTask = false;
                            }
                        });

                        sectorSaverTask.executeOnExecutor(AsyncTask.THREAD_POOL_EXECUTOR);
                    }

                    @Override
                    public void onError(String msg) {
                        Log.e("GetAreaRoutesTask.IGetAreaRoutesTaskCallback.onError: " + msg);
                        callback.onError("GetAreaRoutesTask.IGetAreaRoutesTaskCallback.onError: " + msg);
                        _latestAreaSectorMilis = Calendar.getInstance().getTimeInMillis(); // Try later, avoid close recalls
                        _waitingToAreaSectorsTask = false;
                    }
                });
            }

        } catch (Exception ex) {
            Log.e("GetAreaSectors Error: ", ex);

            callback.onError("GetAreaSectors Error: " + ex.getMessage());
            _latestAreaSectorMilis = Calendar.getInstance().getTimeInMillis(); // Try later, avoid close recalls
            _waitingToAreaSectorsTask = false;
        }
    }
}
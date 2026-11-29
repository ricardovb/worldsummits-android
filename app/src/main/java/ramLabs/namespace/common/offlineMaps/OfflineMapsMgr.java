package ramLabs.namespace.common.offlineMaps;

import android.graphics.Bitmap;
import android.graphics.RectF;
import android.net.Uri;
import android.os.AsyncTask;
import android.os.Environment;
import android.os.Handler;
import android.os.Message;

import java.io.File;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;

import ramLabs.namespace.common.helpers.InternetConnectionHelper;
import ramLabs.namespace.common.offlineMaps.providers.IMapProvider;
import ramLabs.namespace.common.offlineMaps.providers.MapProviderFactory;
import ramLabs.namespace.common.util.FileTools;
import ramLabs.namespace.common.util.Log;
import ramLabs.namespace.common.util.ResourcesTool;
import ramLabs.namespace.common.util.image.ImageUtils;
import worldsummits.ramLabs.namespace.WSApplication;

public class OfflineMapsMgr {

    // Preference Keys
    private static final String KEY_PREF_MAPTYPE = "offlineMaps_MapType";
    private static final String KEY_PREF_MAPQUALITY = "offlineMaps_MapQuality";

    // OFFLINE MAPS FOLDER
    private final static String MAPS_LOCATION = (new File(Environment.getExternalStorageDirectory(), WSApplication.AppContext.getString(ResourcesTool.Instance.photo_folder) + "/OfflineMaps")).getAbsolutePath();

    private static OfflineMapsMgr _instance;

    private final HashMap<String, HashMap<Integer, List<MapImage>>> _mapImageDict = new HashMap<>();
    boolean IsLoaded = false;
    private boolean IsReloading = false;
    private MapImagesReloader loader;

    private static long LastProvideTryMilis = 0;
    private boolean IsProviding = false;
    private MapImagesProviderTask providerTask;

    private String selectedMapId = null;
    private String selectedMapQuality = null;
    private IMapProvider currentProvider;

    private long LastGetMapsMilis = 0;
    private final List<MapImage> _mapsList = new ArrayList<>();

    public static Handler mapsProviderHandler = null;

    private OfflineMapsMgr() {

        // Load data saved from TrackeOMSettingsActivity
        final String mapId = WSApplication.AppSharedPrefs.getString(KEY_PREF_MAPTYPE, "BingSatelliteMapProvider");
        final String mapQuality = WSApplication.AppSharedPrefs.getString(KEY_PREF_MAPQUALITY, "MEDIUM");

        SetSelectedMapId(mapId, mapQuality);
    }

    public static OfflineMapsMgr GetInstance() {
        if (_instance == null)
            _instance = new OfflineMapsMgr();

        return _instance;
    }

    public static String GetSelectedMapType() {
        return OfflineMapsMgr.GetInstance().selectedMapId;
    }

    public static void SetSelectedMapType(String mapId, String zoomQuality) {
        OfflineMapsMgr.GetInstance().SetSelectedMapId(mapId, zoomQuality);
    }

    private void SetSelectedMapId(String mapId, String zoomQuality) {

        if (selectedMapId != null)
        {
            if (selectedMapId.equals(mapId) && (selectedMapQuality.equals(zoomQuality)))
            {
                return;
            }

            OnStop();
        }

        selectedMapId = mapId;
        selectedMapQuality = zoomQuality;

        currentProvider = MapProviderFactory.createMap(mapId, IMapProvider.ZoomQuality.valueOf(zoomQuality), new MapProviderHandler(this));

        if (!IsLoaded) {
            ReloadMapImages();
        }
    }

    List<MapImage> GetMaps(float NWLat, float NWLng, float SELat, float SELng, boolean provideImages, Handler downloadHandler) {
        try
        {
            if (LastGetMapsMilis + 100 > Calendar.getInstance().getTimeInMillis()) {
                return _mapsList;
            }

            synchronized (_mapsList)
            {
                _mapsList.clear();

                RectF area = MapImage.getArea(NWLat, NWLng, SELat, SELng);

                synchronized (_mapImageDict)
                {
                    if (_mapImageDict.containsKey(selectedMapId))
                    {
                        final HashMap<Integer, List<MapImage>> mapTypeImages = _mapImageDict.get(selectedMapId);

                        for (Integer zoomLevel : mapTypeImages.keySet())
                        {
                            for (MapImage mapImg : mapTypeImages.get(zoomLevel))
                            {
                                //Log.i("OfflineMapsMgr.GetMaps Looking for intersections: " + mapImg.GetId());

                                if (mapImg.MapType.equals(selectedMapId) && mapImg.AreaIntersects(area) && (mapImg.AreaWidth() > area.width() * 0.005))
                                    _mapsList.add(mapImg);
                            }
                        }
                    }
                }

                Collections.sort(_mapsList, MapImage::compareTo);

                LastGetMapsMilis = Calendar.getInstance().getTimeInMillis();
            }

            if (provideImages)
            {
                ProvideMapImages(NWLat, NWLng, SELat, SELng, downloadHandler);
            }

        } catch (Exception ex) {
            Log.e("OfflineMapsMgr.GetMaps Error: ", ex);
        }

        return _mapsList;
    }

    void Dispose(boolean disposeAll) {
        try {

            if (disposeAll || IsLoaded)
            {
                synchronized (_mapImageDict)
                {
                    for (String mapType : _mapImageDict.keySet()) {
                        for (Integer zoomLevel : _mapImageDict.get(mapType).keySet()) {
                            for (MapImage mapImg : _mapImageDict.get(mapType).get(zoomLevel)) {
                                if (disposeAll) {
                                    mapImg.Dispose();
                                } else {
                                    mapImg.TryDispose();
                                }
                            }
                        }
                    }
                }
            }

            System.gc();
        } catch (Exception ex) {
            Log.e("OfflineMapsMgr.Dispose Error: ", ex);
        }
    }

    public void OnStop() {
        try {

            Dispose(true);

            if (providerTask != null) {
                Log.i("MapImagesProviderTask CANCELLED");
                providerTask.cancel(true);
                providerTask = null;
            }

            if (currentProvider != null) {
                currentProvider.Stop();
            }

            LastProvideTryMilis = 0;
            IsProviding = false;

            LastGetMapsMilis = 0;

            synchronized (_mapsList)
            {
                _mapsList.clear();
            }

            mapsProviderHandler = null;

            System.gc();
        } catch (Exception ex) {
            Log.e("OfflineMapsMgr.OnStop Error: ", ex);
        }
    }

    public boolean HasMap(float Lat, float Lng, int zoom, String mapType) {
        try {
            synchronized (_mapImageDict)
            {
                if (_mapImageDict.containsKey(mapType)) {
                    final HashMap<Integer, List<MapImage>> mapTypeImages = _mapImageDict.get(selectedMapId);

                    if (mapTypeImages.containsKey(zoom)) {
                        for (MapImage mapImg : mapTypeImages.get(zoom)) {
                            if (mapImg.AreaContains(Lat, Lng)) {
                                return true;
                            }
                        }
                    }
                }
            }

            return false;

        } catch (Exception ex) {
            Log.e("OfflineMapsMgr.HasMap Error: ", ex);
        }

        return true;
    }

    static class MapProviderHandler extends Handler {
        private final WeakReference<OfflineMapsMgr> mThis;

        MapProviderHandler(OfflineMapsMgr _this) {
            mThis = new WeakReference<>(_this);
        }

        @Override
        public void handleMessage(Message msg) {
            try {
                OfflineMapsMgr _this = mThis.get();
                if (_this != null) {
                    if (msg.what == 0) {
                        //ALL MAP IMAGES PROVIDED
                        _this.MapImagesProvided();
                    } else if (msg.what == 1) {
                        //MAP IMAGE PROVIDED
                        _this.NotifyCaller(2);
                    } else if (msg.what == -1) {
                        //MAP IMAGE PROVIDE ERROR
                        _this.NotifyCaller(0);
                    }
                }

            } catch (Exception ex) {
                Log.e("MapProviderHandler.handleMessage Error: ", ex);
            }
        }
    }

    private void MapImagesProvided() {
        Log.i("MapImages PROVIDED!!!!!!!!!!!!!!!!!!!!!!!!!");
        NotifyCaller(1);
    }

    private void ReloadMapImages() {
        if (!IsReloading) {
            IsReloading = true;
            IsLoaded = false;

            Log.i("MapImagesReloader STARTED");

            if (loader != null) {
                Log.i("MapImagesReloader CANCELLED");
                loader.cancel(true);
                loader = null;
            }

            loader = new MapImagesReloader();
            loader.executeOnExecutor(AsyncTask.THREAD_POOL_EXECUTOR);
        } else
            Log.i("MapImagesReloader is WORKING");
    }

    private static class MapImagesReloader extends AsyncTask<Boolean, Boolean, Boolean> {

        MapImagesReloader() {
        }

        @Override
        protected Boolean doInBackground(Boolean... params) {
            try {

                Thread.currentThread().setName("MapImagesReloader");

                final File directory = OfflineMapsMgr.GetInstance().getMapsDirectory();

                String jsonMapImage;
                MapImage mapImage;

                for (File file : directory.listFiles()) {
                    try {
                        if (file.isFile()) {
                            if (file.getAbsolutePath().endsWith(".wsm")) {
                                jsonMapImage = FileTools.readTextFile(file.getAbsolutePath());

                                if (!jsonMapImage.equals("")) {
                                    mapImage = MapImage.Import(jsonMapImage);
                                    if (mapImage != null)
                                    {
                                        OfflineMapsMgr.GetInstance().addToMapImageDict(mapImage);
                                        Log.d("Loaded mapImage: " + file.getAbsolutePath());
                                    }
                                }
                            }
                        }
                    } catch (Exception ex) {
                        Log.e("Load mapImage Error: ", ex);
                    }

                    System.gc();
                }

            } catch (Exception ex) {
                Log.e("Error on MapImagesReloader.doInBackground,  ", ex);
            }

            return true;
        }

        protected void onPostExecute(Boolean result) {
            try {

                OfflineMapsMgr.GetInstance().IsReloading = false;

                if (!result || isCancelled())
                    return;

                OfflineMapsMgr.GetInstance().IsLoaded = true;

                Log.i("MapImagesReloader: MAPS RELOADED...");

                OfflineMapsMgr.GetInstance().NotifyCaller(1);

            } catch (Exception ex) {
                Log.e("Error on MapImagesReloader.onPostExecute(),  ", ex);
            }
        }
    }

    public void ProvideMapImages(float nWLat, float nWLng, float sELat, float sELng, Handler handler) {

        if (!IsProviding && IsLoaded) {

            if (handler != null) {
                mapsProviderHandler = handler;
                currentProvider.Stop();
            }

            if ((LastProvideTryMilis + 15000 > Calendar.getInstance().getTimeInMillis())) {
                Log.d("MapImagesProviderTask is RESTING");
                return;
            }

            if (!InternetConnectionHelper.isConnectedToInternet(WSApplication.AppContext)) {
                Log.i("MapImagesProviderTask NO INTERNET CONNECTION...");
                NotifyCaller(-2);
                return;
            }

            IsProviding = true;
            LastProvideTryMilis = Calendar.getInstance().getTimeInMillis();

            Log.i("MapImagesProviderTask STARTED");

            if (providerTask != null) {
                Log.i("MapImagesProviderTask CANCELLED");
                providerTask.cancel(true);
                providerTask = null;
            }

            providerTask = new MapImagesProviderTask(nWLat, nWLng, sELat, sELng, selectedMapId);
            providerTask.executeOnExecutor(AsyncTask.THREAD_POOL_EXECUTOR);

        } else {
            Log.i("MapImagesProviderTask is WORKING");
            NotifyCaller(-1);
        }
    }

    private void NotifyCaller(int msg) {
        if (mapsProviderHandler != null) {
            mapsProviderHandler.sendEmptyMessage(msg);
        }
    }

    public int GetProgress() {
        return currentProvider.GetProgress();
    }

    public String GetCopyright() {
        return currentProvider.getCopyright();
    }

    public static class MapImagesProviderTask extends AsyncTask<Boolean, Boolean, Boolean> {
        final float NWLat;
        final float NWLng;
        final float SELat;
        final float SELng;
        final String MapType;

        MapImagesProviderTask(float nWLat, float nWLng, float sELat, float sELng, String mapType) {
            NWLat = nWLat;
            NWLng = nWLng;
            SELat = sELat;
            SELng = sELng;
            MapType = mapType;
        }

        @Override
        protected Boolean doInBackground(Boolean... params) {
            try {

                Thread.currentThread().setName("MapImagesProviderTask");

                IMapProvider provider = OfflineMapsMgr.GetInstance().currentProvider;
                if (provider.IsIdle())
                    provider.ProvideMapImages(NWLat, NWLng, SELat, SELng, MapType);
                else
                    provider.Continue();

            } catch (Exception ex) {
                Log.e("Error on MapImagesProviderTask.doInBackground,  ", ex);
            }

            return true;
        }

        protected void onPostExecute(Boolean result) {
            try {

                OfflineMapsMgr.GetInstance().IsProviding = false;

                if (!result || isCancelled())
                    return;

                Log.i("MapImagesProviderTask: IMAGES PROVIDED..");
            } catch (Exception ex) {
                Log.e("Error on MapImagesProviderTask.onPostExecute(),  ", ex);
            }
        }
    }

    public void AddMapImage(Bitmap mapImageBmp, double nWLat, double nWLng, double sELat, double sELng, float zoom, String mapType) {
        try {
            getMapsDirectory();

            // Prepares the path, that will be used as image Id
            final String locationKey = (nWLat + "_" + nWLng + "_" + sELat + "_" + sELng + "_" + zoom).replace(".", "p").replace(",", "c");

            final String shortMapType = mapType.replace("Map", "")
                                                .replace("Provider", "");

            final String path = OfflineMapsMgr.MAPS_LOCATION + "/" + (locationKey + "_" + zoom + "_" + shortMapType) + ".jpg";

            //Saves the map bitmap
            if (ImageUtils.SaveBitmap(Uri.parse(path), mapImageBmp)) {

                // Instantiates the mapImage object
                MapImage mapImage = new MapImage(path, nWLat, nWLng, sELat, sELng, zoom, mapType);
                mapImage.SetBitmap(mapImageBmp);

                final String jsonMapImage = mapImage.Export();

                if (!jsonMapImage.isEmpty())
                {
                    // Saves the map image JSON to sdcard
                    if (FileTools.writeTextFile(jsonMapImage, mapImage.GetId() + ".wsm"))
                    {
                        //Saves the image in memory
                        addToMapImageDict(mapImage);

                    } else {
                        Log.i("AddMapImage: " + mapImage.GetId() + " , NOT SAVED!!");
                    }
                } else {
                    Log.i("AddMapImage: " + mapImage.GetId() + " , NO EXPORTED JSON DATA!!");
                }
            }

        } catch (Exception ex) {
            Log.e("AddMapImage Error: ", ex);
        }
    }

    private File getMapsDirectory() throws Exception {
        final File sddir = new File(MAPS_LOCATION);
        if (!sddir.exists()) {
            Log.i("AddMapImage Directory NOT FOUND, CREATE");
            if (!sddir.mkdirs()) {
                throw new Exception("Can't create directory: " + MAPS_LOCATION);
            }
        }

        return sddir;
    }

    public void RemoveAllMaps() {
        try {
            OnStop();

            synchronized (_mapImageDict)
            {
                _mapImageDict.clear();
            }

            FileTools.removeAllDir(getMapsDirectory());
            System.gc();
        } catch (Exception ex) {
            Log.e("RemoveAllMaps Error: ", ex);
        }
    }

    public long GetSizeInBytes() {
        try {
            return FileTools.getDirSize(getMapsDirectory());
        } catch (Exception ex) {
            Log.e("RemoveAllMaps Error: ", ex);
        }

        return 0;
    }

    private void addToMapImageDict(MapImage mapImage) {

        if (!_mapImageDict.containsKey(mapImage.MapType))
        {
            _mapImageDict.put(mapImage.MapType, new HashMap<>());
        }

        final HashMap<Integer, List<MapImage>> mapTypeImages = _mapImageDict.get(mapImage.MapType);
        final int zoomKey = (int)mapImage.Zoom;

        if (!mapTypeImages.containsKey(zoomKey))
        {
            mapTypeImages.put(zoomKey, new ArrayList<>());
        }

        mapTypeImages.get(zoomKey).add(mapImage);
    }
}

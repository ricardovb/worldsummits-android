package ramLabs.namespace.common.offlineMaps.providers;

import android.os.Handler;

import java.util.HashMap;

import ramLabs.namespace.common.offlineMaps.providers.BingMaps.BingMapProvider;
import ramLabs.namespace.common.offlineMaps.providers.BingMaps.BingSatelliteMapProvider;
import ramLabs.namespace.common.offlineMaps.providers.GoogleMaps.GoogleChinaMapProvider;
import ramLabs.namespace.common.offlineMaps.providers.GoogleMaps.GoogleChinaSatelliteMapProvider;
import ramLabs.namespace.common.offlineMaps.providers.GoogleMaps.GoogleChinaTerrainMapProvider;
import ramLabs.namespace.common.offlineMaps.providers.GoogleMaps.GoogleMapProvider;
import ramLabs.namespace.common.offlineMaps.providers.GoogleMaps.GoogleMapTerrainProvider;
import ramLabs.namespace.common.offlineMaps.providers.OpenStreetMap.OpenCycleMapProvider;
import ramLabs.namespace.common.offlineMaps.providers.OpenStreetMap.OpenStreetMapProvider;
import ramLabs.namespace.common.offlineMaps.providers.SpainMaps.SpainMapProvider;
import ramLabs.namespace.common.offlineMaps.providers.OtherMaps.WikiMapiaMapProvider;
import ramLabs.namespace.common.offlineMaps.providers.SpainMaps.SpainMnt25MapProvider;
import ramLabs.namespace.common.offlineMaps.providers.SpainMaps.SpainOrtophotoMapProvider;

public class MapProviderFactory {

    public static HashMap<String, String> GetAvailableMaps(double lat, double lng) {

        HashMap<String, String> availableMaps = new HashMap<>();

        availableMaps.put("BingMapProvider", "Bing Maps");
        availableMaps.put("BingSatelliteMapProvider", "Bing Maps Aerial");
        availableMaps.put("GoogleMapProvider", "Google Maps");
        availableMaps.put("GoogleMapTerrainProvider", "Google Maps Terrain");
        availableMaps.put("GoogleChinaSatelliteMapProvider", "Google China Maps Satellite");
        availableMaps.put("GoogleChinaMapProvider", "Google China Maps");
        availableMaps.put("GoogleChinaTerrainMapProvider", "Google China Maps Terrain");
        availableMaps.put("OpenStreetMapProvider", "OpenStreetMap");
        availableMaps.put("OpenCycleMapProvider", "OpenStreetMap Cycle Map");
        availableMaps.put("WikiMapiaMapProvider", "WikiMapia");

        if (SpainMapProvider.Area.contains((float)(lng + 180.0), (float)(lat + 90.0))) {
            availableMaps.put("SpainMapProvider", "SIGPAC (Spain)");
            availableMaps.put("SpainOrtophotoMapProvider", "SIGPAC Satellite (Spain)");
            availableMaps.put("SpainMnt25MapProvider", "SIGPAC 1/25.000 (Spain)");
        }

        return availableMaps;
    }

    public static IMapProvider createMap(String mapId, IMapProvider.ZoomQuality zoomQuality, Handler downloadedHandler){

        switch (mapId){

            case "BingMapProvider":
                return new BingMapProvider(zoomQuality, downloadedHandler);

            case "BingSatelliteMapProvider":
                return new BingSatelliteMapProvider(zoomQuality, downloadedHandler);

            case "GoogleMapProvider":
                return new GoogleMapProvider(zoomQuality, downloadedHandler);

            case "GoogleMapTerrainProvider":
                return new GoogleMapTerrainProvider(zoomQuality, downloadedHandler);

            case "GoogleChinaSatelliteMapProvider":
                return new GoogleChinaSatelliteMapProvider(zoomQuality, downloadedHandler);

            case "GoogleChinaMapProvider":
                return new GoogleChinaMapProvider(zoomQuality, downloadedHandler);

            case "GoogleChinaTerrainMapProvider":
                return new GoogleChinaTerrainMapProvider(zoomQuality, downloadedHandler);

            case "OpenStreetMapProvider":
                return new OpenStreetMapProvider(zoomQuality, downloadedHandler);

            case "OpenCycleMapProvider":
                return new OpenCycleMapProvider(zoomQuality, downloadedHandler);

            case "WikiMapiaMapProvider":
                return new WikiMapiaMapProvider(zoomQuality, downloadedHandler);

            case "SpainMapProvider":
                return new SpainMapProvider(zoomQuality, downloadedHandler);

            case "SpainOrtophotoMapProvider":
                return new SpainOrtophotoMapProvider(zoomQuality, downloadedHandler);

            case "SpainMnt25MapProvider":
                return new SpainMnt25MapProvider(zoomQuality, downloadedHandler);
        }

        return null;
    }
}

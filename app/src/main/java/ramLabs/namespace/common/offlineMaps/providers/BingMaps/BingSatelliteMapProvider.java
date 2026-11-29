package ramLabs.namespace.common.offlineMaps.providers.BingMaps;

import android.os.Handler;

public class BingSatelliteMapProvider extends BingMapProvider {

    private final static String UrlFormat = "http://ecn.t%1$s.tiles.virtualearth.net/tiles/a%2$s?g=%3$s&mkt=%4$s&n=z%5$s";

    public BingSatelliteMapProvider(ZoomQuality zoomQuality, Handler downloadedHandler) {
        super(zoomQuality, downloadedHandler);
    }

    @Override
    public String getUrlFormat() {
        return UrlFormat;
    }
}

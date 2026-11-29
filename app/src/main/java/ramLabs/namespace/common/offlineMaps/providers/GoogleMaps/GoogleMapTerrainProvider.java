package ramLabs.namespace.common.offlineMaps.providers.GoogleMaps;

import android.os.Handler;

public class GoogleMapTerrainProvider extends GoogleMapProvider {

    private final static String Version = "t@128,r@170000000";
    private final static String UrlFormatServer = "mt";
    private final static String UrlFormatRequest = "vt";
    private final static String UrlFormat = "http://%1$s%2$s.%11$s/%3$s/v=%4$s&hl=%5$s&x=%6$s%7$s&y=%8$s&z=%9$s&s=%10$s";

    public GoogleMapTerrainProvider(ZoomQuality zoomQuality, Handler downloadedHandler) {
        super(zoomQuality, downloadedHandler);
    }

    @Override
    public String getUrlFormatServer() {
        return UrlFormatServer;
    }

    @Override
    public String getUrlFormatRequest() {
        return UrlFormatRequest;
    }

    @Override
    public String getUrlFormat() {
        return UrlFormat;
    }

    public String getVersion() {
        return Version;
    }
}

package ramLabs.namespace.common.offlineMaps.providers.GoogleMaps;

import android.os.Handler;

public class GoogleChinaSatelliteMapProvider extends GoogleChinaMapProvider {

    private final static String Version = "s@104";
    private final static String UrlFormat = "http://%1$s%2$s.%11$s/%3$s/lyrs=%4$s&gl=cn&x=%6$s%7$s&y=%8$s&z=%9$s&s=%10$s";

    public GoogleChinaSatelliteMapProvider(ZoomQuality zoomQuality, Handler downloadedHandler) {
        super(zoomQuality, downloadedHandler);
    }

    @Override
    public String getUrlFormat() {
        return UrlFormat;
    }

    @Override
    public String getVersion() {
        return Version;
    }
}

package ramLabs.namespace.common.offlineMaps.providers.GoogleMaps;

import android.os.Handler;

public class GoogleChinaTerrainMapProvider extends GoogleChinaMapProvider {

    private final static String Version = "t@128,r@170";
    private final static String UrlFormat = "http://%1$s%2$s.%11$s/%3$s/lyrs=%4$s&hl=%5$s&gl=cn&x=%6$s%7$s&y=%8$s&z=%9$s&s=%10$s";

    public GoogleChinaTerrainMapProvider(ZoomQuality zoomQuality, Handler downloadedHandler) {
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

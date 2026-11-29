package ramLabs.namespace.common.offlineMaps.providers.OpenStreetMap;

import android.os.Handler;

public class OpenCycleMapProvider extends OpenStreetMapProvider {

    private final static String UrlFormat = "http://%1$s.tile.opencyclemap.org/cycle/%2$s/%3$s/%4$s.png";

    public OpenCycleMapProvider(ZoomQuality zoomQuality, Handler downloadedHandler) {
        super(zoomQuality, downloadedHandler);
    }

    @Override
    public String getUrlFormat() {
        return UrlFormat;
    }

    @Override
    public String getRefererUrl() {
        return "http://www.opencyclemap.org/";
    }
}

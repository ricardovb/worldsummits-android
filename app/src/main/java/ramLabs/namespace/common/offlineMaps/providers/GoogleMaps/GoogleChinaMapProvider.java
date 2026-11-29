package ramLabs.namespace.common.offlineMaps.providers.GoogleMaps;

import android.os.Handler;

import ramLabs.namespace.common.util.Base64;

public class GoogleChinaMapProvider extends GoogleMapProvider {

    private final static String ServerChina = Base64.decodeSafe("Z29vZ2xlLmNu");
    private final static String Version = "m@170";
    private final static String Lang = "zh-CN";
    private final static String UrlFormatServer = "mt";
    private final static String UrlFormatRequest = "vt";
    private final static String UrlFormat = "http://%1$s%2$s.%11$s/%3$s/lyrs=%4$s&hl=%5$s&gl=cn&x=%6$s%7$s&y=%8$s&z=%9$s&s=%10$s";

    public GoogleChinaMapProvider(ZoomQuality zoomQuality, Handler downloadedHandler) {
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

    @Override
    public String getVersion() {
        return Version;
    }

    @Override
    public String getLang() {
        return Lang;
    }

    @Override
    public String getServer() {
        return ServerChina;
    }

    @Override
    public String getRefererUrl() {
        return String.format("http://ditu.%1$s/", ServerChina);
    }
}

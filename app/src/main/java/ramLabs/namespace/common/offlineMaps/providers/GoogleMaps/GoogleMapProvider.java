package ramLabs.namespace.common.offlineMaps.providers.GoogleMaps;

import android.os.Handler;

import java.util.Calendar;
import java.util.Locale;

import ramLabs.namespace.common.offlineMaps.Point;
import ramLabs.namespace.common.offlineMaps.providers.BaseMapProvider;
import ramLabs.namespace.common.offlineMaps.providers.BaseMapProviderRequest;
import ramLabs.namespace.common.offlineMaps.providers.IBaseMapProviderRequest;
import ramLabs.namespace.common.util.Base64;

public class GoogleMapProvider extends BaseMapProvider {

    private class GoogleMapProviderRequest extends BaseMapProviderRequest {

        GoogleMapProviderRequest(int x, int y, int zoom, String mapType) {
            super(x, y, zoom, mapType);
        }

        String getSecureWord1()
        {
            return (Y >= 10000 && Y < 100000) ? "&s=" : "" ;
        }

        String getSecureWord2()
        {
            return SecureWord.substring(0, ((X * 3) + Y) % 8);
        }

        public String getURL() {
            return String.format(getUrlFormat(), getUrlFormatServer(), getServerNum(4), getUrlFormatRequest(),
                                 getVersion(), getLang(), X, getSecureWord1(), Y, Zoom, getSecureWord2(), getServer());
        }

        @Override
        public String getReferer() {
            return getRefererUrl();
        }

        @Override
        public String getUserAgent() {
            return UserAgent;
        }
    }

    private final static String Server = Base64.decodeSafe("Z29vZ2xlLmNvbQ==");
    private final static String SecureWord = "Galileo";
    private final static String Version = "m@170000000";
    private final static String UrlFormatServer = "mt";
    private final static String UrlFormatRequest = "vt";
    private final static String Lang = "en";
    private final static String UrlFormat = "http://%1$s%2$s.%11$s/%3$s/lyrs=%4$s&hl=%5$s&x=%6$s%7$s&y=%8$s&z=%9$s&s=%10$s";
    private final static String COPYRIGHT = String.format(Locale.ENGLISH, "©%1$d Google - Map data ©%1$d Tele Atlas, Imagery ©%1$d TerraMetrics", Calendar.getInstance().get(Calendar.YEAR));

    public GoogleMapProvider(ZoomQuality zoomQuality, Handler downloadedHandler) {
        super(zoomQuality, downloadedHandler);;
    }

    @Override
    protected IBaseMapProviderRequest createRequest(double nWLat, double nWLng,
                                                    double sELat, double sELng,
                                                    int zoom, String mapType) {
        zoom = getZoom(zoom);
        final Point latLngPoint = new Point(((nWLat + sELat) / 2f), ((nWLng + sELng) / 2f));
        final Point pixelPoint = _projection.fromLatLngToPoint(latLngPoint, zoom);
        final Point tilePoint = _projection.fromPointToTileXY(pixelPoint);

        return new GoogleMapProviderRequest((int)tilePoint.Longitude, (int)tilePoint.Latitude, zoom, mapType);
    }

    @Override
    public String getCopyright() {
        return COPYRIGHT;
    }

    public String getUrlFormatServer() {
        return UrlFormatServer;
    }

    public String getUrlFormatRequest() {
        return UrlFormatRequest;
    }

    public String getUrlFormat() {
        return UrlFormat;
    }

    public String getVersion() {
        return Version;
    }

    public String getLang() {
        return Lang;
    }

    public String getServer() {
        return Server;
    }

    public String getRefererUrl() {
        return String.format("http://maps.%1$s/", Server);
    }
}

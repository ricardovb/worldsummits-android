package ramLabs.namespace.common.offlineMaps.providers.OpenStreetMap;

import android.os.Handler;

import java.util.Calendar;
import java.util.Locale;

import ramLabs.namespace.common.offlineMaps.Point;
import ramLabs.namespace.common.offlineMaps.providers.BaseMapProvider;
import ramLabs.namespace.common.offlineMaps.providers.BaseMapProviderRequest;
import ramLabs.namespace.common.offlineMaps.providers.IBaseMapProviderRequest;

public class OpenStreetMapProvider extends BaseMapProvider {

    class OpenStreetMapProviderRequest extends BaseMapProviderRequest {

        OpenStreetMapProviderRequest(int x, int y, int zoom, String mapType) {
            super(x, y, zoom, mapType);
        }

        String getServerLetter()
        {
            final int serverNum = getServerNum(3);
            return ServerLetters.substring(serverNum, serverNum + 1);
        }

        public String getURL() {
            return String.format(getUrlFormat(), getServerLetter(), Zoom, X, Y);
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

    private final static String ServerLetters = "abc";
    private final static String UrlFormat = "https://%1$s.tile.openstreetmap.org/%2$s/%3$s/%4$s.png";
    private final static String COPYRIGHT = String.format(Locale.ENGLISH, "© OpenStreetMap - Map data ©%1$s OpenStreetMap", Calendar.getInstance().get(Calendar.YEAR));
    private static final String UserAgent = "Mozilla/5.0 (Windows NT 6.1; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/62.0.3202.89 Safari/537.36";

    public OpenStreetMapProvider(ZoomQuality zoomQuality, Handler downloadedHandler) {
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

        return new OpenStreetMapProviderRequest((int)tilePoint.Longitude, (int)tilePoint.Latitude, zoom, mapType);
    }

    @Override
    public String getCopyright() {
        return COPYRIGHT;
    }

    @Override
    public String getUrlFormat() {
        return UrlFormat;
    }

    public String getRefererUrl() {
        return "http://www.openstreetmap.org/";
    }
}

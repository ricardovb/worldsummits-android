package ramLabs.namespace.common.offlineMaps.providers.OtherMaps;

import android.os.Handler;

import java.util.Calendar;
import java.util.Locale;

import ramLabs.namespace.common.offlineMaps.Point;
import ramLabs.namespace.common.offlineMaps.providers.BaseMapProvider;
import ramLabs.namespace.common.offlineMaps.providers.BaseMapProviderRequest;
import ramLabs.namespace.common.offlineMaps.providers.IBaseMapProviderRequest;
import ramLabs.namespace.common.util.Metrics;

public class WikiMapiaMapProvider extends BaseMapProvider {

    class WikiMapiaMapProviderRequest extends BaseMapProviderRequest {

        WikiMapiaMapProviderRequest(int x, int y, int zoom, String mapType) {
            super(x, y, zoom, mapType);
        }

        @Override
        protected int getServerNum(int max)
        {
            return (X % 4 + (Y % 4) * 4);
        }

        public String getURL() {
            return String.format(getUrlFormat(), getServerNum(0), X, Y, Zoom);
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

    private final static int MaxZoom = 22;
    private final static String UrlFormat = "http://i%1$s.wikimapia.org/?x=%2$s&y=%3$s&zoom=%4$s";
    private final static String COPYRIGHT = String.format(Locale.ENGLISH, "© WikiMapia.org - Map data ©%1$s WikiMapia", Calendar.getInstance().get(Calendar.YEAR));

    public WikiMapiaMapProvider(ZoomQuality zoomQuality, Handler downloadedHandler) {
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

        return new WikiMapiaMapProviderRequest((int)tilePoint.Longitude, (int)tilePoint.Latitude, zoom, mapType);
    }

    @Override
    public String getCopyright() {
        return COPYRIGHT;
    }

    @Override
    public String getUrlFormat() {
        return UrlFormat;
    }

    @Override
    public int getMaxZoom() {
        return MaxZoom;
    }

    @Override
    protected int getZoom(int zoom)
    {
        return Metrics.CropValue(zoom, MinZoom, MaxZoom);
    }

    public String getRefererUrl() {
        return "http://wikimapia.org/";
    }
}

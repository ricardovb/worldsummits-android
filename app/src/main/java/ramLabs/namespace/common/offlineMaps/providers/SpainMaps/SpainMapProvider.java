package ramLabs.namespace.common.offlineMaps.providers.SpainMaps;

import android.graphics.RectF;
import android.os.Handler;

import java.util.Calendar;
import java.util.Locale;

import ramLabs.namespace.common.offlineMaps.MapImage;
import ramLabs.namespace.common.offlineMaps.Point;
import ramLabs.namespace.common.offlineMaps.providers.BaseMapProvider;
import ramLabs.namespace.common.offlineMaps.providers.BaseMapProviderRequest;
import ramLabs.namespace.common.offlineMaps.providers.IBaseMapProviderRequest;
import ramLabs.namespace.common.util.Metrics;

public class SpainMapProvider extends BaseMapProvider {

    class SpainMapProviderRequest extends BaseMapProviderRequest {

        SpainMapProviderRequest(int x, int y, int zoom, String mapType) {
            super(x, y, zoom, mapType);
        }

        public String getURL() {
            return String.format(getUrlFormat(), levels[Zoom + 1], Zoom, X, Y).replace("#", "%2F");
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

    /// SpainMap provider, http://sigpac.mapa.es/fega/visor/
    private final static int MinZoom = 5;
    public final static RectF Area = MapImage.getArea(44.0, -10.0, 36.0, 4.0);

                                            //http://sigpac.mapama.gob.es/SDG/wmts/wmtsservice.aspx?layer=ORTOFOTOS&style=default&tilematrixset=EPSG3857&Service=WMTS&Request=GetTile&Version=1.0.0&Format=image%2Fjpeg&TileMatrix=15&TileCol=16035&TileRow=12329
    private final static String UrlFormat = "http://sigpac.mapama.gob.es/SDG/wmts/wmtsservice.aspx?layer=%1$s&style=default&tilematrixset=EPSG3857&Service=WMTS&Request=GetTile&Version=1.0.0&Format=image#jpeg&TileMatrix=%2$s&TileCol=%3$s&TileRow=%4$s";

    private final static String COPYRIGHT = String.format(Locale.ENGLISH, "©%1$s SIGPAC", Calendar.getInstance().get(Calendar.YEAR));
    private final static String[] levels = {
                                                "0", "1", "2", "3", "4",
                                                "MTNSIGPAC",
                                                "MTN2000", "MTN2000", "MTN2000", "MTN2000", "MTN2000",
                                                "MTN200", "MTN200", "MTN200",
                                                "MTN25", "MTN25",
                                                "ORTOFOTOS","ORTOFOTOS","ORTOFOTOS","ORTOFOTOS"
                                            };

    public SpainMapProvider(ZoomQuality zoomQuality, Handler downloadedHandler) {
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

        return new SpainMapProviderRequest((int)tilePoint.Longitude, (int)tilePoint.Latitude, zoom, mapType);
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
    protected int getZoom(int zoom)
    {
        return Metrics.CropValue(zoom, MinZoom, MaxZoom);
    }

    public String getRefererUrl() {
        return "http://sigpac.mapa.es/";
    }
}

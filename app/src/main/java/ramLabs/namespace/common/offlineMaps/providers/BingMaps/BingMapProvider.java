package ramLabs.namespace.common.offlineMaps.providers.BingMaps;

import android.os.Handler;

import java.util.Calendar;
import java.util.Locale;

import ramLabs.namespace.common.offlineMaps.Point;
import ramLabs.namespace.common.offlineMaps.providers.BaseMapProvider;
import ramLabs.namespace.common.offlineMaps.providers.BaseMapProviderRequest;
import ramLabs.namespace.common.offlineMaps.providers.IBaseMapProviderRequest;

public class BingMapProvider extends BaseMapProvider {

    class BingMapProviderRequest extends BaseMapProviderRequest {

        BingMapProviderRequest(int x, int y, int zoom, String mapType) {
            super(x, y, zoom, mapType);
        }

        String tileXYToQuadKey()
        {
            StringBuilder quadKey = new StringBuilder();
            for(int i = Zoom; i > 0; i--)
            {
                char digit = '0';
                int mask = 1 << (i - 1);
                if((X & mask) != 0)
                {
                    digit++;
                }
                if((Y & mask) != 0)
                {
                    digit++;
                    digit++;
                }
                quadKey.append(digit);
            }
            return quadKey.toString();
        }

        public String getURL() {
            return String.format(getUrlFormat(), getServerNum(4), tileXYToQuadKey(), Version, Lang, ClientKeyParam);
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

    private final static String Version = "875";
    private final static String ClientKey = ""; /// Bing Maps Customer Identification, more info here: http://msdn.microsoft.com/en-us/library/bb924353.aspx
    private final static String ClientKeyParam = (!ClientKey.isEmpty()) ? "&key=" + ClientKey : "";
    private final static String Lang = "en";
    private final static String UrlFormat = "http://ecn.t%1$s.tiles.virtualearth.net/tiles/r%2$s?g=%3$s&mkt=%4$s&lbl=l1&stl=h&shading=hill&n=z%5$s";
    private final static String COPYRIGHT = String.format(Locale.ENGLISH, "©%1$s Microsoft Corporation, ©{0} NAVTEQ, ©%1$s Image courtesy of NASA", Calendar.getInstance().get(Calendar.YEAR));

    public BingMapProvider(ZoomQuality zoomQuality, Handler downloadedHandler) {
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

        return new BingMapProviderRequest((int)tilePoint.Longitude, (int)tilePoint.Latitude, zoom, mapType);
    }

    @Override
    public String getCopyright() {
        return COPYRIGHT;
    }

    @Override
    public String getUrlFormat() {
        return UrlFormat;
    }

    public String getVersion() {
        return Version;
    }

    public String getRefererUrl() {
        return "http://www.bing.com/maps/";
    }
}

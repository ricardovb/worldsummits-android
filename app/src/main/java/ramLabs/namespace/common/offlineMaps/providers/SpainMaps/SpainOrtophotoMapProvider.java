package ramLabs.namespace.common.offlineMaps.providers.SpainMaps;

import android.os.Handler;

public class SpainOrtophotoMapProvider extends SpainMapProvider {

    /// SpainMap Ortofotos provider, http://sigpac.mapa.es/fega/visor/

    private final static String UrlFormat = "http://sigpac.mapama.gob.es/SDG/wmts/wmtsservice.aspx?layer=ORTOFOTOS&style=default&tilematrixset=EPSG3857&Service=WMTS&Request=GetTile&Version=1.0.0&Format=image#jpeg&TileMatrix=%2$s&TileCol=%3$s&TileRow=%4$s";

    public SpainOrtophotoMapProvider(ZoomQuality zoomQuality, Handler downloadedHandler) {
        super(zoomQuality, downloadedHandler);
    }

    @Override
    public String getUrlFormat() {
        return UrlFormat;
    }
}

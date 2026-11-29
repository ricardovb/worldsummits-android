package ramLabs.namespace.common.offlineMaps.providers;

public interface IBaseMapProviderRequest {

    String getURL();

    String getKey();

    int getZoom();

    String getMapType();

    String getReferer();

    String getUserAgent();

    int getX();

    int getY();
}

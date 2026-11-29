package ramLabs.namespace.common.offlineMaps.providers;

public abstract class BaseMapProviderRequest implements IBaseMapProviderRequest {

    private final String Key;
    private final String MapType;
    protected final int Zoom;


    protected int X;
    protected int Y;

    protected BaseMapProviderRequest(int x, int y, int zoom, String mapType) {
        Key = java.util.UUID.randomUUID().toString();
        X = x;
        Y = y;
        Zoom = zoom;
        MapType = mapType;
    }

    @Override
    public String getKey() {
        return Key;
    }

    @Override
    public int getZoom() {
        return Zoom;
    }

    @Override
    public String getMapType() {
        return MapType;
    }

    @Override
    public int getX()  {
        return X;
    }

    @Override
    public int getY()  {
        return Y;
    }

    protected int getServerNum(int max)
    {
        return (X + 2 * Y) % max;
    }
}

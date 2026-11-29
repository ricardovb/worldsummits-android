package ramLabs.namespace.common.offlineMaps.providers;

public interface IMapProvider {

    enum ZoomQuality { LOW, MEDIUM, HIGH };

    void ProvideMapImages(float nWLat, float nWLng, float sELat, float sELng, String mapType);

    void Stop();

    void Continue();

    boolean IsIdle();

    int GetProgress();

    String getCopyright();
}

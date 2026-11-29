package ramLabs.namespace.common.offlineMaps;

import ramLabs.namespace.common.util.Metrics;

public class MercatorProjection {

    private static final double MinLatitude = -85.05112878;
    private static final double MaxLatitude = 85.05112878;
    private static final double MinLongitude = -180;
    private static final double MaxLongitude = 180;
    private static final int MERCATOR_RANGE = 256; // NUMBER OF TILES IN GLOBE
    private static final int TILE_SIZE = 256; // TILE SIZE IN PIXELS

    /*private final Point pixelOrigin;
    private final double pixelsPerLonDegree;
    private final double pixelsPerLonRadian;*/

    private double bound(double value, double opt_min) {
        value = Math.max(value, opt_min);
        value = Math.min(value, 0.9999);
        return value;
    }

    public MercatorProjection() {
        /*this.pixelOrigin = new Point(MERCATOR_RANGE / 2.0, MERCATOR_RANGE / 2.0);
        this.pixelsPerLonDegree = (float) MERCATOR_RANGE / 360.0;
        this.pixelsPerLonRadian = (float) MERCATOR_RANGE / (2.0 * Math.PI);*/
    }

    public Point fromLatLngToPoint(Point latLng, int zoom) {

        /*Point point = new Point(0, 0);
        point.Longitude = pixelOrigin.Longitude + (latLng.Longitude * pixelsPerLonDegree);

        // NOTE(appleton): Truncating to 0.9999 effectively limits latitude to
        // 89.189.  This is about a third of a tile past the edge of the world tile.
        final double siny = bound(Math.sin(LocationTools.deg2rad(latLng.Latitude)), -0.9999);

        point.Latitude = pixelOrigin.Latitude + 0.5 * Math.log((1 + siny) / (1 - siny)) * -pixelsPerLonRadian;

        return point;*/

        double lat = Metrics.CropValue(latLng.Latitude, MinLatitude, MaxLatitude);
        double lng = Metrics.CropValue(latLng.Longitude, MinLongitude, MaxLongitude);

        final double x = (lng + 180) / 360;
        final double sinLatitude = Math.sin(lat * Math.PI / 180);
        final double y = 0.5 - Math.log((1 + sinLatitude) / (1 - sinLatitude)) / (4 * Math.PI);

        /*final double x = pixelOrigin.Longitude + (latLng.Longitude * pixelsPerLonDegree);

        // NOTE(appleton): Truncating to 0.9999 effectively limits latitude to
        // 89.189.  This is about a third of a tile past the edge of the world tile.
        final double siny = bound(Math.sin(LocationTools.deg2rad(latLng.Latitude)), -0.9999);

        final double y = pixelOrigin.Latitude + 0.5 * Math.log((1 + siny) / (1 - siny)) * -pixelsPerLonRadian;*/

        final Point s = getTileMatrixSizePixel(zoom);
        final int mapSizeX = (int)s.Longitude;
        final int mapSizeY = (int)s.Latitude;

        final double retLng = (int)Metrics.CropValue(x * mapSizeX + 0.5, 0, mapSizeX - 1);
        final double retLat = (int)Metrics.CropValue(y * mapSizeY + 0.5, 0, mapSizeY - 1);

        return new Point(retLat, retLng);
    }

    public Point fromPointToLatLng(Point point, int zoom) {

        /*final double lng = (point.Longitude - pixelOrigin.Longitude) / pixelsPerLonDegree;
        final double latRadians = (point.Latitude - pixelOrigin.Latitude) / -pixelsPerLonRadian;
        final double lat = LocationTools.rad2deg(2 * Math.atan(Math.exp(latRadians)) - Math.PI / 2);
        return new Point(lat, lng);*/

        Point s = getTileMatrixSizePixel(zoom);
        final double mapSizeX = s.Longitude;
        final double mapSizeY = s.Latitude;

        final double xx = (Metrics.CropValue(point.Longitude, 0, mapSizeX - 1) / mapSizeX) - 0.5;
        final double yy = 0.5 - (Metrics.CropValue(point.Latitude, 0, mapSizeY - 1) / mapSizeY);

        final double lat = 90 - 360 * Math.atan(Math.exp(-yy * 2 * Math.PI)) / Math.PI;
        final double lng = 360 * xx;

        return new Point(lat, lng);
    }

    public Point fromPointToTileXY(Point p)
    {
        return new Point((int)(p.Latitude / MERCATOR_RANGE), (int)(p.Longitude / MERCATOR_RANGE));
    }

    public Point fromTileXYToPixel(Point p)
    {
        return new Point((int)(p.Latitude) * MERCATOR_RANGE, (int)(p.Longitude) * MERCATOR_RANGE);
    }

    private Point getTileMatrixSizePixel(int zoom)
    {
        Point s = getTileMatrixSizeXY(zoom);
        return new Point(s.Latitude * TILE_SIZE, s.Longitude * TILE_SIZE);
    }

    private Point getTileMatrixSizeXY(int zoom)
    {
        Point sMin = getTileMatrixMinXY(zoom);
        Point sMax = getTileMatrixMaxXY(zoom);

        return new Point(sMax.Latitude - sMin.Latitude + 1, sMax.Longitude - sMin.Longitude + 1);
    }

    private Point getTileMatrixMinXY(int zoom)
    {
        return new Point(0, 0);
    }

    private Point getTileMatrixMaxXY(int zoom)
    {
        long xy = (1 << zoom);
        return new Point(xy - 1, xy - 1);
    }
}

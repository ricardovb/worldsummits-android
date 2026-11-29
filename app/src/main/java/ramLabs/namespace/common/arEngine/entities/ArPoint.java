package ramLabs.namespace.common.arEngine.entities;

import android.location.Location;

import ramLabs.namespace.common.util.LocationTools;
import ramLabs.namespace.common.util.Metrics;

public class ArPoint {

    //Location attributes
    public final double latitude;
    public final double longitude;
    public final int altitude;

    //Vision location attributes
    public double distance;
    public float bearing;
    public float heading;

    //AR attributes
    public float drawX;
    public float drawY;

    ArPoint(double latitude, double longitude, int altitude) {
        this.latitude = latitude;
        this.longitude = longitude;
        this.altitude = altitude;
    }

    void setViewerLocation(Location viewerLocation) {

        distance = LocationTools.Distance(viewerLocation.getLatitude(), viewerLocation.getLongitude(), latitude, longitude, 'K');

        float alt = altitude;
        if (distance < Metrics.HorizontDistance) {
            alt += (int) -Math.pow(((distance - Metrics.HorizontDistance) * 6), 2.0) * 3;
        }

        final float altDif = alt - (float)viewerLocation.getAltitude();
        final double disM = distance * 1000;
        final double B = Math.sqrt((altDif * altDif) + (disM * disM));

        heading = (float) (Math.asin(altDif / B) * 180.0 / Math.PI);
        bearing = (float) LocationTools.CalculateBearing(viewerLocation, latitude, longitude);
    }
}
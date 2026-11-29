package ramLabs.namespace.common.util;

import android.graphics.RectF;
import android.location.Location;

import org.json.JSONException;
import org.json.JSONObject;

//import android.util.Log;

public class LocationTools {

    public static double CalculateBearing(Location latLng1, double lat, double Lng) {
        final double deltaLong = deg2rad(Lng - latLng1.getLongitude());

        final double lat1 = deg2rad(latLng1.getLatitude());
        final double lat2 = deg2rad(lat);

        final double y = Math.sin(deltaLong) * Math.cos(lat2);
        final double x = Math.cos(lat1) * Math.sin(lat2) - Math.sin(lat1) * Math.cos(lat2) * Math.cos(deltaLong);
        final double result = rad2deg(Math.atan2(y, x));
        return (result + 360.0) % 360.0;
    }

    public static double Distance(double lat1, double lon1, double lat2, double lon2, char unit) {

        double dist;

        try {
            dist = Math.sin(deg2rad(lat1)) * Math.sin(deg2rad(lat2)) + Math.cos(deg2rad(lat1)) * Math.cos(deg2rad(lat2)) * Math.cos(deg2rad(lon1 - lon2));
            dist = Math.acos(dist);
            dist = rad2deg(dist);
            dist = dist * 60 * 1.1515;
            if (unit == 'K') {
                dist = dist * 1.609344;
            } else if (unit == 'N') {
                dist = dist * 0.8684;
            }

            if (Double.isNaN(dist))
                dist = 0;

        } catch (Exception ex) {
            dist = 0;
        }

        return (dist);
    }

    public static double deg2rad(double deg) {
        return (deg * Math.PI / 180.0);
    }

    public static double rad2deg(double rad) {
        return (rad * 180.0 / Math.PI);
    }

    public static Location CopyLocation(Location loc1, Location loc2) {
        loc1.setLatitude(loc2.getLatitude());
        loc1.setLongitude(loc2.getLongitude());
        loc1.setAltitude(loc2.getAltitude());
        loc1.setAccuracy(loc2.getAccuracy());
        return loc1;
    }

    public static Location AvgLocation(Location loc1, Location loc2) {
        loc1.setLatitude((loc1.getLatitude() + loc2.getLatitude()) / 2f);
        loc1.setLongitude((loc1.getLongitude() + loc2.getLongitude()) / 2f);
        loc1.setAltitude((loc1.getAltitude() + loc2.getAltitude()) / 2f);
        loc1.setAccuracy((loc1.getAccuracy() + loc2.getAccuracy()) / 2f);

        return loc1;
    }

    public static String LocationToJson(Location loc) {
        if (loc != null)
            return "{\"latitude\":" + loc.getLatitude() + ",\"Longitude\":" + loc.getLongitude() + ",\"Altitude\":" + ((loc.hasAltitude()) ? loc.getAltitude() : -1) + ",\"Accuraccy\":" + ((loc.hasAccuracy()) ? loc.getAccuracy() : -1) + "}";
        else
            return "null";
    }

    public static Location JsonToLocation(String jsonLocation) {
        Location loc;

        try {
            loc = new Location("");

            JSONObject jObj = new JSONObject(jsonLocation);

            loc.setLatitude(jObj.getDouble("latitude"));
            loc.setLongitude(jObj.getDouble("Longitude"));

            loc.setAltitude(jObj.getDouble("Altitude"));

        } catch (JSONException e) {
            loc = null;
        } catch (Exception e) {
            loc = null;
        }

        return loc;
    }

    //Returns the ratio of decrement of a size with the distance.
    // 1.0 if is near (real size) or near 0 if is far away
    public static double getDistanceScaleRatio (double distance) {
        return Metrics.CropValue((1/Math.log(distance * 1000 + 2.4)) - 0.1, 0.0001, 1.0);
    }

    public static RectF getArea(double nWLat, double nWLng, double sELat, double sELng)
    {
        //left, top, right bottom -> nWLng, sELat, sELng, nWLat
        //left <= right and top <= bottom; nWLng < sELng and sELat < nWLat

        return new RectF ((float)(nWLng + 180.0), (float)(sELat + 90.0), (float)(sELng + 180.0), (float)(nWLat + 90.0));
    }

    public static boolean AreaContains(RectF area, double lat, double lng){
        return area.contains((float)(lng + 180.0), (float)(lat + 90.0));
    }
}

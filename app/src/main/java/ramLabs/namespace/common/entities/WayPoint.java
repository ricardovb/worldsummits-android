package ramLabs.namespace.common.entities;

import androidx.annotation.NonNull;

import org.json.JSONObject;

import java.util.Date;

import ramLabs.namespace.common.util.Metrics;

public class WayPoint implements Comparable<WayPoint> {

    //Location attributes
    public double latitude;
    public double longitude;
    public int altitude;

    public int Index;

    public boolean IsOver;
    public long Milis = 0;
    public long LastRestMilis = 0;
    public int RestLocationsCount = 0;
    public PointOfInterest PointInfo;
    public boolean HasCoverage = false;

    public int Accuracy = 0;
    public int AltitudeError = 0;

    public WayPoint(double latitude, double longitude, int altitude, int index) {

        this.latitude = latitude;
        this.longitude = longitude;
        this.altitude = altitude;

        Index = index;
        IsOver = false;
        PointInfo = null;
        LastRestMilis = 0;
    }

    public boolean equals(WayPoint wayPoint) {
        return super.equals(wayPoint) && Index == wayPoint.Index;
    }

    public int compareTo(@NonNull WayPoint wayPoint) {
        if (this.Index < wayPoint.Index) {
            return +1;
        } else if (this.Index == wayPoint.Index) {
            return 0;
        } else
            return -1;
    }

    public void SolveAltitudeError(int altError) {
        if (PointInfo == null) {
            if (AltitudeError == 0)
                AltitudeError = altError;
            else
                AltitudeError = AltitudeError + altError;

            altitude += altError;
        }
    }

    public JSONObject Export() {
        try {
            JSONObject jObj = new JSONObject();

            //WPS ARE PROPERCASE
            jObj.put("latitude", latitude);
            jObj.put("longitude", longitude);
            jObj.put("altitude", altitude);
            jObj.put("index", Index);
            jObj.put("milis", Milis);
            jObj.put("gar", HasCoverage);//googleAltitudeRecived

            if (LastRestMilis > 0)
                jObj.put("LastRestMilis", LastRestMilis);

            if (PointInfo != null)
                jObj.put("pointInfo", PointInfo.Export());
            else
                jObj.put("pointInfo", null);

            return jObj;
        } catch (Exception ignored) {
        }

        return null;
    }

    public JSONObject WsExport() {
        try {
            JSONObject jObj = new JSONObject();

            jObj.put("latitude", latitude);
            jObj.put("longitude", longitude);
            jObj.put("altitude", altitude);
            jObj.put("index", Index);
            jObj.put("milis", Metrics.WS_DateFormat.format(new Date(Milis)));
            jObj.put("gar", HasCoverage);//googleAltitudeRecived

            if (LastRestMilis > 0)
                jObj.put("LastRestMilis", LastRestMilis);

            if (PointInfo != null)
                jObj.put("pointInfo", PointInfo.Export());
            else
                jObj.put("pointInfo", null);

            return jObj;
        } catch (Exception ignored) {
        }

        return null;
    }
}
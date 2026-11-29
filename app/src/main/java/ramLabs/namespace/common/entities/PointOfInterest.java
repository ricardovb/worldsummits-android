package ramLabs.namespace.common.entities;

import android.graphics.Color;

import org.json.JSONObject;

public class PointOfInterest {

    public final String Id;
    public final String Name;
    public final int Type;

    //Location attributes
    public double latitude;
    public double longitude;
    public int altitude;

    public boolean Ascended;
    public boolean IsNew = false;
    public boolean IsSuggested = false;
    public boolean IsPublic = false;

    public boolean Selected = false;
    public int SelectedColor = Color.GREEN;

    //public List<Photo> Images = null;

    public PointOfInterest(CharSequence id, CharSequence name, double latitude, double longitude, int altitude, int type) {
        Id = id.toString();
        Name = name.toString();

        this.latitude = latitude;
        this.longitude = longitude;
        this.altitude = altitude;

        Type = type;
    }

    @Override
    public boolean equals(Object o) {
        if (o != null) {
            if (o instanceof PointOfInterest) {
                return this.Id.equals(((PointOfInterest)o).Id);
            }
        }
        return false;
    }

    public String GetName() {
        return Name + " ( " + altitude + "m )";
    }

    public JSONObject Export() {
        try {
            JSONObject jObj = new JSONObject();

            //POIS ARE CAMELCASE
            jObj.put("Id", Id);
            jObj.put("Name", Name);
            jObj.put("value", Name + " ( " + altitude + "m )");
            jObj.put("Latitude", latitude);
            jObj.put("Longitude", longitude);
            jObj.put("Altitude", altitude);
            jObj.put("Type", Type);
            jObj.put("IsNew", IsNew);
            jObj.put("IsSuggested", IsSuggested);
            jObj.put("IsPublic", IsPublic);

            return jObj;
        } catch (Exception ignored) {
        }

        return null;
    }

    public static PointOfInterest Import(String jsonPOI) {
        PointOfInterest poi;

        try {
            poi = Import(new JSONObject(jsonPOI));
        } catch (Exception e) {
            //Log.e(TAG, "PointOfInterest.Import inner error: " + e.getMessage());
            poi = null;
        }

        return poi;
    }

    public static PointOfInterest Import(JSONObject jPoi) {
        PointOfInterest poi;

        try {

            poi = new PointOfInterest(jPoi.getString("Id"),
                    jPoi.getString("Name"),
                    jPoi.getDouble("Latitude"),
                    jPoi.getDouble("Longitude"),
                    jPoi.getInt("Altitude"),
                    jPoi.getInt("Type"));
            try {
                poi.IsNew = jPoi.getBoolean("IsNew");
                poi.IsSuggested = jPoi.getBoolean("IsSuggested");
                poi.IsPublic = jPoi.getBoolean("IsPublic");
            } catch (Exception e) {
                poi.IsNew = false;
                poi.IsSuggested = false;
                poi.IsPublic = false;
                //Log.e(TAG, "PointOfInterest.Import jsonPoi.getBoolean("IsNew") error: " + e.getMessage());
            }

        } catch (Exception e) {
            //Log.e(TAG, "PointOfInterest.Import inner error: " + e.getMessage());

            poi = null;
        }

        return poi;
    }

    public static PointOfInterest ImportFromWsAPI(JSONObject jPoi) {
        PointOfInterest poi;

        try {

            poi = new PointOfInterest(jPoi.getString("Id"),
                    jPoi.getString("Name"),
                    jPoi.getDouble("Lat"),
                    jPoi.getDouble("Lon"),
                    jPoi.getInt("Alt"),
                    jPoi.getInt("Type"));

            poi.IsNew = false;
            poi.IsSuggested = false;
            poi.IsPublic = true;

        } catch (Exception e) {
            //Log.e(TAG, "PointOfInterest.ImportFromWsAPI inner error: " + e.getMessage());

            poi = null;
        }

        return poi;
    }
}


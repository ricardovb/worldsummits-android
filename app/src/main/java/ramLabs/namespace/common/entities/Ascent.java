package ramLabs.namespace.common.entities;

import org.json.JSONException;
import org.json.JSONObject;

public class Ascent {

    public final String Id;
    public final String PointId;
    public final String Name;
    public final long Milis;

    public Ascent(CharSequence id, CharSequence pointId, CharSequence name, long milis) {
        Id = id.toString();
        PointId = pointId.toString();
        Name = name.toString();
        Milis = milis;
    }

    public String Export() {
        String jsonAcent;

        try {
            JSONObject jObj = new JSONObject();

            jObj.put("Id", Id);
            jObj.put("PointId", PointId);
            jObj.put("Name", Name);
            jObj.put("Milis", Milis);

            jsonAcent = jObj.toString();
        } catch (JSONException e) {
            return null;
        } catch (Exception e) {
            return null;
        }

        return jsonAcent;
    }

    public static Ascent Import(String jsonAscent) {
        JSONObject jObj;
        Ascent ascent;

        try {
            jObj = new JSONObject(jsonAscent);

            String id = jObj.getString("Id");
            String pointId = jObj.getString("PointId");
            String name = jObj.getString("Name");
            long milis = jObj.getLong("Milis");

            ascent = new Ascent(id, pointId, name, milis);

        } catch (JSONException e) {
            return null;
        } catch (Exception e) {
            return null;
        }

        return ascent;
    }
}

package ramLabs.namespace.common.entities;

import org.json.JSONException;
import org.json.JSONObject;

public class Photo {

    public final String Path;
    public final String Id;
    public final String RelationType;
    public final String Description;
    public Boolean Uploaded; //Changed: 3.1

    public Photo(String path, String id, String relationType, String description) {

        Path = path;
        Id = id;
        RelationType = relationType;
        Description = description;
        Uploaded = false; //Changed: 3.1
    }

    public static Photo Import(String jsonPhoto) {
        JSONObject jObj;
        Photo photo = null;

        try {
            jObj = new JSONObject(jsonPhoto);

            photo = new Photo(jObj.getString("Path"),
                    jObj.getString("Id"),
                    jObj.getString("RelationType"),
                    jObj.getString("Description"));

            try {
                photo.Uploaded = jObj.getBoolean("Uploaded"); //Changed: 3.1
            } catch (Exception e) {
                photo.Uploaded = false;
            }

        } catch (JSONException e) {
            //Log.e(TAG, "Route.Import JSONException error: " + e.getMessage());
        } catch (Exception e) {
            //Log.e(TAG, "Route.Import Exception error: " + e.getMessage());
        }

        return photo;
    }

    public JSONObject Export() {
        try {
            JSONObject jObj = new JSONObject();

            jObj.put("Path", Path);
            jObj.put("Id", Id);
            jObj.put("RelationType", RelationType);
            jObj.put("Description", Description);
            jObj.put("Uploaded", Uploaded);

            return jObj;
        } catch (JSONException ignored) {
        } catch (Exception ignored) {
        }

        return null;
    }
}
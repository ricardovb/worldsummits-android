package ramLabs.namespace.common.offlineMaps;

import android.graphics.Bitmap;
import android.graphics.RectF;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.Calendar;

import ramLabs.namespace.common.util.Log;
import ramLabs.namespace.common.util.image.ImageUtils;

public class MapImage {

    private static final int IMAGE_EXPIRE_TIME = 60000;

    private final String Path;
    final String MapType;
    final double NWLat;
    final double NWLng;
    final double SELat;
    final double SELng;
    final float Zoom;
    private Bitmap _image;
    private long _lastUseMilis = 0;
    private final RectF Area;

    MapImage(String path, double nWLat, double nWLng, double sELat, double sELng, float zoom, String mapType) {

        Path = path;
        NWLat = nWLat;
        NWLng = nWLng;
        SELat = sELat;
        SELng = sELng;
        Zoom = zoom;
        MapType = mapType;
        Area = getArea(NWLat, NWLng, SELat, SELng);
    }

    String GetId() {
        return Path.replaceAll(".jpg", "");
    }

    public boolean equals(MapImage mapImg) {
        return this.GetId().equals(mapImg.GetId());
    }

    public int compareTo(MapImage mapImg) {
        return Float.compare(this.Zoom, mapImg.Zoom);
    }

    void SetBitmap(Bitmap _image) {
        this._image = _image;
    }

    Bitmap GetBitmap() {
        try {

            if ((_image == null) || _image.isRecycled()) {
                _image = ImageUtils.getBitmap(Path);
            }

            _lastUseMilis = Calendar.getInstance().getTimeInMillis();

            return _image;

        } catch (OutOfMemoryError ex) {
            Log.e("MapImage.GetBitmap OutOfMemoryError error: ", ex);
        } catch (Exception ex) {
            Log.e("MapImage.GetBitmap Exception error: ", ex);
        }

        return null;
    }

    void TryDispose() {
        if (_image != null) {
            if (_lastUseMilis + IMAGE_EXPIRE_TIME < Calendar.getInstance().getTimeInMillis()) {
                Dispose();
            }
        }
    }

    void Dispose() {
        if (_image != null) {
            _image.recycle();
            _image = null;
        }
    }

    public static MapImage Import(String jsonMapImage) {
        JSONObject jObj;
        MapImage mapImage = null;

        try {
            jObj = new JSONObject(jsonMapImage);

            mapImage = new MapImage(jObj.getString("Path"),
                    jObj.getDouble("NWLat"),
                    jObj.getDouble("NWLng"),
                    jObj.getDouble("SELat"),
                    jObj.getDouble("SELng"),
                    (float) jObj.getDouble("Zoom"),
                    jObj.getString("MapType"));

        } catch (JSONException ex) {
            Log.e("MapImage.Import JSONException error: ", ex);
        } catch (Exception ex) {
            Log.e("MapImage.Import Exception error: ", ex);
        }

        return mapImage;
    }

    public String Export() {
        try {
            JSONObject jObj = new JSONObject();

            jObj.put("Path", Path);
            jObj.put("NWLat", NWLat);
            jObj.put("NWLng", NWLng);
            jObj.put("SELat", SELat);
            jObj.put("SELng", SELng);
            jObj.put("Zoom", Zoom);
            jObj.put("MapType", MapType);

            return jObj.toString();
        } catch (JSONException ex) {
            Log.e("MapImage.Export JSONException error: ", ex);
        } catch (Exception ex) {
            Log.e("MapImage.Export error: ", ex);
        }

        return "";
    }

    public static RectF getArea(double nWLat, double nWLng, double sELat, double sELng)
    {
        //left, top, right bottom -> nWLng, sELat, sELng, nWLat
        //left <= right and top <= bottom; nWLng < sELng and sELat < nWLat

        return new RectF ((float)(nWLng + 180.0), (float)(sELat + 90.0), (float)(sELng + 180.0), (float)(nWLat + 90.0));
    }

    boolean AreaIntersects(RectF area){
        return RectF.intersects(Area, area);
    }

    boolean AreaContains(double lat, double lng){
        return Area.contains((float)(lng + 180.0), (float)(lat + 90.0));
    }

    double AreaWidth(){
        return Area.width();
    }
}
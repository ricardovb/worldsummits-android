package ramLabs.namespace.common.helpers;

import android.graphics.Bitmap;

import java.util.HashMap;

import ramLabs.namespace.common.util.ResourcesTool;
import ramLabs.namespace.common.util.image.ImageUtils;
import worldsummits.ramLabs.namespace.WSApplication;

public class PoiBitmapsHelper {

    private static final HashMap<String, Bitmap> PoiTypes = new HashMap<>();

    private static String lastBitmapKey = "";
    private static Bitmap _lastBmp;

    public static void CleanPoiTypes() {
        for (Bitmap bmp : PoiTypes.values()) {
            if ((bmp != null) && !bmp.isRecycled())
                bmp.recycle();
        }

        PoiTypes.clear();
    }

    public static Bitmap GetBitmap(int type, boolean ascended, int size, int color, boolean useCache) {
        if (useCache) {

            final String key = type + "_" + size + "_" + color + "_" + (ascended ? "1" : "0");

            if ((!lastBitmapKey.equals(key)) || (_lastBmp == null) || (_lastBmp.isRecycled())) {
                lastBitmapKey = key;
                _lastBmp = Bitmap.createScaledBitmap(GetPoiTypeBitmap(type, color, ascended), size, size, false);
            }

            return _lastBmp;
        } else {
            return Bitmap.createScaledBitmap(GetPoiTypeBitmap(type, color, ascended), size, size, false);
        }
    }

    public static Bitmap GetPoiTypeBitmap(int type, int color, boolean ascended) {
        String key = type + "";
        if (ascended)
            key += "_ascended";
        else if (color > 0)
            key += "_" + color;

        if (!PoiTypes.containsKey(key) || PoiTypes.get(key).isRecycled()) {
            PoiTypes.put(key, ImageUtils.decodeResource(WSApplication.AppContext.getResources(), GetResouceFromType(type, color, ascended, false)));
        }

        return PoiTypes.get(key);
    }

    public static int GetResouceFromType(int type, int color, boolean ascended, boolean flatIcon) {
        if (type == 1) {
            return ResourcesTool.Instance.refugiocuidado;
        } else if (type == 2) {
            return ResourcesTool.Instance.refugiolibre;
        } else if (type == 3) {
            return ResourcesTool.Instance.vivaccubierto;
        } else if (type == 4) {
            return ResourcesTool.Instance.vivac;
        } else if (type == 5) {
            return ResourcesTool.Instance.fuente;
        } else if (type == 6) {
            return ResourcesTool.Instance.parking;
        } else if (type == 7) {
            return ResourcesTool.Instance.camping;
        } else if (type == 8) {
            return ResourcesTool.Instance.danger;
        } else if (type == 9) {
            return ResourcesTool.Instance.collado;
        } else if (type == 10) {
            return ResourcesTool.Instance.mirador;
        } else if (type == 11) {
            return ResourcesTool.Instance.puente;
        } else if (type == 12) {
            return ResourcesTool.Instance.cruce;
        } else if (type == 13) {
            return ResourcesTool.Instance.informacion;
        } else {
            if (ascended)
                return ResourcesTool.Instance.accomplished;

            if (flatIcon)
                return ResourcesTool.Instance.mountain;

            if (color == 1)
                return ResourcesTool.Instance.downarrowred;
            else if (color == 2)
                return ResourcesTool.Instance.downarrowblue;
            else if (color == 3)
                return ResourcesTool.Instance.downarrowlightblue;
        }

        return ResourcesTool.Instance.downarrow;
    }

    public static Bitmap GetBlueBitmap() {
        return GetPoiTypeBitmap(0, 2, false);
    }

    public static Bitmap GetLightBlueBitmap() {
        return GetPoiTypeBitmap(0, 3, false);
    }
}


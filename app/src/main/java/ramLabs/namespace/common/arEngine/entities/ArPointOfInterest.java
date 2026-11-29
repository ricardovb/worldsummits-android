package ramLabs.namespace.common.arEngine.entities;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;

import androidx.annotation.NonNull;
import ramLabs.namespace.common.helpers.PoiBitmapsHelper;
import ramLabs.namespace.common.util.Metrics;
import ramLabs.namespace.common.util.UITools;

//import android.util.Log;

public class ArPointOfInterest extends ArPoint implements Comparable<ArPointOfInterest> {

    public final String Id;
    public final String Name;
    public final int Type;

    public final boolean Ascended;

    public int Size = -1;

    private Bitmap _scaledBmp;
    private String lastBitmapKey = "";
    private Bitmap _lastBmp;

    public int alpha;

    public ArPointOfInterest(CharSequence id, CharSequence name, double latitude, double longitude, int altitude, int type, boolean ascended) {
        super(latitude, longitude, altitude);

        Id = id.toString();
        Name = name.toString();
        Type = type;
        Ascended = ascended;

    }

    public void Clean() {
        if (_scaledBmp != null) {
            _scaledBmp.recycle();
            _scaledBmp = null;
        }

        if (_lastBmp != null) {
            _lastBmp.recycle();
            _lastBmp = null;
        }

        Size = -1;
    }

    @Override
    public boolean equals(Object o) {
        if (o != null) {
            if (o instanceof ArPointOfInterest) {
                return this.Id.equals(((ArPointOfInterest)o).Id);
            }
        }
        return false;
    }

    public int compareTo(@NonNull ArPointOfInterest poi) {
        if (this.distance < poi.distance) {
            return +1;
        } else if (this.distance == poi.distance) {
            return 0;
        } else
            return -1;
    }

    public int GetSize() {
        if (Size == -1) {
            float size = (int) Math.round(350 / (distance + 10)) + 6;

            if (Size < 10) Size = 10;
            if (Size > 40) Size = 40;

            Size = (int) (size * Metrics.Density);
        }

        return Size;
    }

    public int GetZoomedSize() {
        return (int)(GetSize() * 1.25);
    }

    public String GetName() {
        return Name + " ( " + altitude + "m )";
    }

    public Bitmap GetBitmap(int size, int color, boolean useCache) {
        try {
            if (useCache) {
                final String key = size + "_" + color;
                if ((!lastBitmapKey.equals(key)) || (_lastBmp == null) || (_lastBmp.isRecycled())) {
                    _lastBmp = Bitmap.createScaledBitmap(PoiBitmapsHelper.GetPoiTypeBitmap(Type, color, Ascended), size, size, false);
                    lastBitmapKey = key;
                }
                return _lastBmp;
            } else {
                return Bitmap.createScaledBitmap(PoiBitmapsHelper.GetPoiTypeBitmap(Type, color, Ascended), size, size, false);
            }
        } catch (Exception ex) {
            return null;
        }
    }

    public Bitmap GetScaledBitmap(int color) {
        if (color == 0) {
            if ((_scaledBmp == null) || (_scaledBmp.isRecycled())) {
                _scaledBmp = GetBitmap(GetSize(), 0, true);
            }

            return _scaledBmp;
        } else
            return GetBitmap(GetZoomedSize(), color, false);
    }

    public void prepareBitmaps() {
        try {

            if (Size < 0){
                GetSize();
            }

            if ((_scaledBmp == null) || (_scaledBmp.isRecycled())) {
                _scaledBmp = GetScaledBitmap(0);
            }

        } catch (Exception ex) {
            //Log.e(Consts.LOG_TAG, "Error on prepareBitmaps: " + ex.getMessage());
        }
    }

    public void onDraw(Canvas canvas, Paint pincel) {
        try {

             if ((alpha > 0) && (drawX > 0) && (drawX <= Metrics.Width)) {

                if ((_scaledBmp == null) || (_scaledBmp.isRecycled()) || (Size < 0)) {
                    prepareBitmaps();
                }

                final float limit = UITools.SegmentSize / 10 + Size;

                if ((drawY >= limit) && ((drawY - Size) <= Metrics.Height - limit)) {
                    pincel.setAlpha(alpha);

                    if (Type > 0) {
                        canvas.drawBitmap(_scaledBmp, drawX - Size / 2, drawY - Size / 2, pincel);
                    } else {
                        canvas.drawBitmap(_scaledBmp, drawX - Size / 2, drawY - Size, pincel);
                    }

                } else if (drawY < limit) {
                    pincel.setAlpha((int) (alpha * 0.25f));
                    canvas.drawBitmap(_scaledBmp, drawX, UITools.SegmentSize / 10, pincel);
                } else if ((drawY - Size) > Metrics.Height - limit) {
                    pincel.setAlpha((int) (alpha * 0.25f));
                    canvas.drawBitmap(_scaledBmp, drawX, Metrics.Height - limit, pincel);
                }

            }

        } catch (Exception ex) {
            //Log.e(Consts.LOG_TAG, "Error on ArPointOfInterest.onDraw: " + ex.getMessage());
        }
    }

    public static float GetVisibilityForPoiType(int type) {
        if (type == 1) {
            return 0.1f;
        } else if (type == 2) {
            return 0.1f;
        } else if (type == 3) {
            return 0.05f;
        } else if (type == 4) {
            return 0.03f;
        } else if (type == 5) {
            return 0.05f;
        } else if (type == 6) {
            return 0.1f;
        } else if (type == 7) {
            return 0.1f;
        } else if (type == 8) {
            return 0.05f;
        } else if (type == 9) {
            return 0.1f;
        } else if (type == 10) {
            return 0.05f;
        } else if (type == 11) {
            return 0.05f;
        } else if (type == 12) {
            return 0.03f;
        } else if (type == 13) {
            return 0.03f;
        }

        return 0.25f;
    }
}


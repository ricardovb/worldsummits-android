package ramLabs.namespace.common.offlineMaps;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Paint.Style;
import android.os.Handler;

import java.util.List;

import ramLabs.namespace.common.util.Log;
import ramLabs.namespace.common.util.Metrics;

public class MapDrawer {

    private static Paint paint;
    private static Bitmap tmpBmp;
    private final static float XyRatio = 0.75f;
    private static Boolean anyMapDrawn = false;

    public static void DrawMap(Canvas canvas, float NWLat, float NWLng, float SELat, float SELng, int mapWidth, int mapHeight, boolean provideImages, Handler downloadHandler) {
        try {
            //Log.i("MapDrawer: DrawMap started!!!");

            if (paint == null)
            {
                paint = new Paint(Paint.ANTI_ALIAS_FLAG);
                paint.setStrokeWidth(Metrics.Density);
                paint.setTextSize(7 * Metrics.Density);
                paint.setStyle(Style.FILL_AND_STROKE);
                paint.setColor(Color.WHITE);
            }

            if (OfflineMapsMgr.GetInstance().IsLoaded)
            {
                List<MapImage> mapImagesToDraw = OfflineMapsMgr.GetInstance().GetMaps(NWLat, NWLng, SELat, SELng, provideImages, downloadHandler);

                if (mapImagesToDraw != null)
                {
                    for (MapImage mapImg : mapImagesToDraw)
                    {
                        try {
                            //Log.i("MapDrawer: Drawing " + mapImg.GetId());

                            final double scale = ((float) (mapImg.SELng - mapImg.NWLng) / (SELng - NWLng));
                            if (scale <= 1)
                            {
                                final int size = (int) (mapWidth * scale);
                                final float x = (float) TranslateLngToX(mapImg.NWLng, NWLng, SELng, mapWidth);
                                final float y = (float) TranslateLatToY(mapImg.NWLat, NWLat, SELat, mapHeight);

                                //Log.i("MapDrawer: Drawing " + mapImg.GetId() + " - scale: " + scale + " - size: " + size + " - x: " + x + " - y: " + y);

                                if (scale > 0.025)
                                {
                                    tmpBmp = mapImg.GetBitmap();
                                    if (tmpBmp != null)
                                    {
                                        tmpBmp = Bitmap.createScaledBitmap(tmpBmp, size, (int) (size * XyRatio), false);
                                        canvas.drawBitmap(tmpBmp, x, y, paint);
                                        anyMapDrawn = true;
                                        //paint.setColor(Color.RED);
                                    }
                                    //else
                                    //    paint.setColor(Color.YELLOW);
                                }
                                //else
                                    //paint.setColor(Color.BLACK);

                                //canvas.drawRect(x, y, x + size, y + (int)(size * 0.75), paint);
                            }
                            else
                            {
                                tmpBmp = mapImg.GetBitmap();
                                if (tmpBmp != null)
                                {
                                    final float ssX = (float) (tmpBmp.getWidth() / (mapImg.SELng - mapImg.NWLng));
                                    final float ssY = (float) (tmpBmp.getHeight() / (mapImg.NWLat - mapImg.SELat));

                                    final int cx = Metrics.CropValue((int) ((NWLng - mapImg.NWLng) * ssX), 0, tmpBmp.getWidth());
                                    final int cy = Metrics.CropValue((int) ((mapImg.NWLat - NWLat) * ssY), 0, tmpBmp.getHeight());

                                    if ((cx >= 0) && (cy >= 0))
                                    {
                                        int cwX = (int) ((SELng - NWLng) * ssX);
                                        int cwY = (int) ((NWLat - SELat) * ssY);

                                        int fwx = mapWidth;
                                        if (cwX > tmpBmp.getWidth() - cx) {
                                            final int prev_cwX = cwX;
                                            cwX = tmpBmp.getWidth() - cx;
                                            fwx = mapWidth * cwX / prev_cwX;
                                        }

                                        int fwy = mapHeight;
                                        if (cwY > tmpBmp.getHeight() - cy) {
                                            final int prev_cwY = cwY;
                                            cwY = tmpBmp.getHeight() - cy;
                                            fwy = mapHeight * cwY / prev_cwY;
                                        }

                                        final float x = (float) TranslateLngToX(mapImg.NWLng + (cx / ssX), NWLng, SELng, mapWidth);
                                        final float y = (float) TranslateLatToY(mapImg.NWLat - (cy / ssY), NWLat, SELat, mapHeight);

                                        if ((cwX > 0) && (cwY > 0))
                                        {
                                            tmpBmp = Bitmap.createBitmap(tmpBmp, cx, cy, cwX, cwY);
                                            tmpBmp = Bitmap.createScaledBitmap(tmpBmp, fwx, fwy, false);
                                            canvas.drawBitmap(tmpBmp, x, y, paint);
                                            anyMapDrawn = true;

                                            //paint.setColor(Color.GREEN);
                                            //canvas.drawRect(x, y, x + fwx, y + fwy, paint);
                                        }
                                    }
                                }
                            }

                        } catch (OutOfMemoryError ex) {
                            Log.e("MapDrawer.DrawMap inner OutOfMemoryError: ", ex);
                        } catch (Exception ex) {
                            Log.e("MapDrawer.DrawMap inner Error: ", ex);
                        }
//						
//						paint.setColor(Color.CYAN);
//						canvas.drawText("INSIDE", 35, 35, paint);
                    }
                }
//				else
//					Log.e("MapDrawer: mapImagesToDraw IS NULL!!");
            }
//			else
//			{
//				Log.i("MapDrawer: OfflineMapsMgr not ready yet!!");
//			}

            if (tmpBmp != null) {
                tmpBmp.recycle();
                tmpBmp = null;
            }

            // Free unused images
            OfflineMapsMgr.GetInstance().Dispose(false);

        } catch (OutOfMemoryError ex) {
            Log.e("MapDrawer.DrawMap OutOfMemoryError: ", ex);
        } catch (Exception ex) {
            Log.e("MapDrawer.DrawMap Error: ", ex);
        }
    }

    public static boolean AnyMapDrawn() {
        return anyMapDrawn;
    }

    public static String getCopyright() {
        return OfflineMapsMgr.GetInstance().GetCopyright();
    }

    public static void OnStop() {
        if (tmpBmp != null) {
            tmpBmp.recycle();
            tmpBmp = null;
        }

        OfflineMapsMgr.GetInstance().OnStop();
    }

    private static int TranslateLngToX(double lng, double NWLng, double SELng, int mapSize) {
        return (int) (((NWLng - lng) * mapSize) / (NWLng - SELng));
    }

    private static int TranslateLatToY(double lat, double NWLat, double SELat, int mapSize) {
        return mapSize - (int) (((lat - SELat) * mapSize) / (NWLat - SELat));
    }

}

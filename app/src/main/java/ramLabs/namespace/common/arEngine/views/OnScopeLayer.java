package ramLabs.namespace.common.arEngine.views;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.os.SystemClock;

import java.util.Locale;

import ramLabs.namespace.common.arEngine.ArEngine;
import ramLabs.namespace.common.helpers.PoiBitmapsHelper;
import ramLabs.namespace.common.util.Metrics;
import ramLabs.namespace.common.util.UITools;

public class OnScopeLayer implements ARLayer {

    private Bitmap onScopeSummitScaledBmp;
    private String lastOnScopeSummit = "";
    private long _onScopeSummitMilis;
    private Bitmap selectedSummitScaledBmp;
    private String lastSelectedSummit = "";

    private Paint bckpincel;
    private Paint pincel3;
    private Paint pincelLine;

    private boolean blink = false;
    private long lastBlinkMilis = 0;

    private final int distanceTextKey;

    private final Context context;
    private Bitmap scaledBitmap;

    public OnScopeLayer(Context context, int distanceTextKey) {

        this.context = context;
        this.distanceTextKey = distanceTextKey;

        bckpincel = new Paint(Paint.ANTI_ALIAS_FLAG);
        bckpincel.setColor(Color.BLACK);
        bckpincel.setStrokeWidth(Metrics.Density);
        bckpincel.setStyle(Paint.Style.FILL_AND_STROKE);

        pincel3 = new Paint(Paint.ANTI_ALIAS_FLAG);
        pincel3.setColor(Color.WHITE);
        pincel3.setStrokeWidth(Metrics.Density);
        pincel3.setStyle(Paint.Style.FILL_AND_STROKE);
        pincel3.setTextSize(UITools.TextSize);

        pincelLine = new Paint(Paint.ANTI_ALIAS_FLAG);
        pincelLine.setStrokeWidth(Metrics.Density);
        pincelLine.setStyle(Paint.Style.STROKE);
        pincelLine.setColor(Color.WHITE);

    }

    @Override
    public void drawOnCanvas(Canvas canvas) {

        boolean _showSummitDetails = false;

        if ((ArEngine.OnScopePoint != null)) {
            if (!lastOnScopeSummit.equals(ArEngine.OnScopePoint.Id)) {
                _onScopeSummitMilis = SystemClock.uptimeMillis();
            } else {
                _showSummitDetails = (SystemClock.uptimeMillis() - _onScopeSummitMilis > 1150);
            }
        } else {
            _onScopeSummitMilis = 0;
        }

        Metrics.ScopeX = -1;
        Metrics.ScopeY = -1;

        if (ArEngine.OnScopePoint != null) {
            try {

                Metrics.ScopeX = (int) ArEngine.OnScopePoint.drawX;
                Metrics.ScopeY = (int) ArEngine.OnScopePoint.drawY;

                bckpincel.setColor(Color.RED);

                if (onScopeSummitScaledBmp != null) {
                    if (!lastOnScopeSummit.equals(ArEngine.OnScopePoint.Id)) {
                        onScopeSummitScaledBmp.recycle();
                        onScopeSummitScaledBmp = null;
                        lastOnScopeSummit = "";
                    }
                }

                if (onScopeSummitScaledBmp == null) {
                    onScopeSummitScaledBmp = ArEngine.OnScopePoint.GetScaledBitmap(1);
                }

                final float y = (ArEngine.OnScopePoint.drawY - ((ArEngine.OnScopePoint.Type > 0) ? ArEngine.OnScopePoint.GetZoomedSize() / 2f : ArEngine.OnScopePoint.GetZoomedSize()));

                if (onScopeSummitScaledBmp != null) {
                    canvas.drawBitmap(onScopeSummitScaledBmp, (ArEngine.OnScopePoint.drawX - ArEngine.OnScopePoint.GetZoomedSize() / 2f), y, pincel3);
                    lastOnScopeSummit = ArEngine.OnScopePoint.Id;
                }

                if (_showSummitDetails) {
                    RuleDrawer.drawRule(ArEngine.OnScopePoint.Id, ArEngine.OnScopePoint.drawX, ArEngine.OnScopePoint.drawY, ArEngine.OnScopePoint.distance, canvas);
                }
                UITools.drawTextLegend(ArEngine.OnScopePoint.GetName(), ArEngine.OnScopePoint.drawX, y, UITools.RectHeight * 1.5f, canvas, pincel3, pincelLine, bckpincel);

            } catch (Exception ex) {
                ////Log.e(TAG, "Error on onDraw _onScopeSummit: " + ex.getMessage());
            }
        } else if (onScopeSummitScaledBmp != null) {
            onScopeSummitScaledBmp.recycle();
            onScopeSummitScaledBmp = null;
            lastOnScopeSummit = "";
        }

        if (ArEngine.SelectedPoint != null) {
            try {

                if ((ArEngine.SelectedPoint.drawX > -1) && (ArEngine.SelectedPoint.drawX < canvas.getWidth()) && ((ArEngine.SelectedPoint.drawY > 0) && (ArEngine.SelectedPoint.drawY < canvas.getHeight()))) {

                    Metrics.ScopeX = (int) ArEngine.SelectedPoint.drawX;
                    Metrics.ScopeY = (int) ArEngine.SelectedPoint.drawY;

                    bckpincel.setColor(Color.BLUE);

                    if (selectedSummitScaledBmp != null) {
                        if (!lastSelectedSummit.equals(ArEngine.SelectedPoint.Id)) {
                            selectedSummitScaledBmp.recycle();
                            selectedSummitScaledBmp = null;
                            lastSelectedSummit = "";
                        }
                    }

                    if (selectedSummitScaledBmp == null)
                    {
                        selectedSummitScaledBmp = ArEngine.SelectedPoint.GetScaledBitmap(2);
                    }

                    final float y = (ArEngine.SelectedPoint.drawY - ((ArEngine.SelectedPoint.Type > 0) ? ArEngine.SelectedPoint.GetZoomedSize() / 2f : ArEngine.SelectedPoint.GetZoomedSize()));

                    if (selectedSummitScaledBmp != null) {
                        canvas.drawBitmap(selectedSummitScaledBmp, ArEngine.SelectedPoint.drawX - ArEngine.SelectedPoint.GetZoomedSize() / 2f, y, pincel3);
                    }

                    String poiTxt = ArEngine.SelectedPoint.GetName() + "\n" + context.getString(distanceTextKey, String.format(Locale.getDefault(), "%.3f", ArEngine.SelectedPoint.distance));
                    UITools.drawTextLegend(poiTxt, ArEngine.SelectedPoint.drawX, y, UITools.RectHeight * 1.5f, canvas, pincel3, pincelLine, bckpincel);

                } else {

                    final double X = Metrics.CenterX - ArEngine.SelectedPoint.drawX;
                    final double Y = Metrics.CenterY - ArEngine.SelectedPoint.drawY;

                    int angle;

                    if (ArEngine.SelectedPoint.drawX > Metrics.CenterX)
                        angle = -(int) Math.toDegrees(Math.asin(Y / Math.sqrt((X * X) + (Y * Y))));
                    else
                        angle = (int) Math.toDegrees(Math.asin(Y / Math.sqrt((X * X) + (Y * Y)))) - 180;

                    if (blink)
                        scaledBitmap = Bitmap.createScaledBitmap(PoiBitmapsHelper.GetBlueBitmap(), (int) UITools.RectHeight, (int) UITools.RectHeight, false);
                    else
                        scaledBitmap = Bitmap.createScaledBitmap(PoiBitmapsHelper.GetLightBlueBitmap(), (int) UITools.RectHeight, (int) UITools.RectHeight, false);

                    // create a matrix object
                    Matrix matrix = new Matrix();
                    matrix.setRotate(angle - 90, 15, 15);// anti-clockwise by 90 degrees

                    // create a new bitmap from the original using the matrix to transform the result
                    Bitmap rotatedBitmap = Bitmap.createBitmap(scaledBitmap, 0, 0, scaledBitmap.getWidth(), scaledBitmap.getHeight(), matrix, true);

                    //Draws the arrow
                    canvas.drawBitmap(rotatedBitmap, (float) (Metrics.CenterX + (Math.cos(Math.toRadians(angle)) * (UITools.RectHeight * 3))) - (UITools.RectHeight / 2), (float) (Metrics.CenterY + (Math.sin(Math.toRadians(angle)) * (UITools.RectHeight * 3))) - (UITools.RectHeight / 2), pincel3);

                    scaledBitmap.recycle();

                    // Blink every 500ms
                    if ((SystemClock.uptimeMillis() - lastBlinkMilis) > 500) {
                        blink = !blink;
                        lastBlinkMilis = SystemClock.uptimeMillis();
                    }
                }
            } catch (Exception ex) {
                ////Log.e(TAG, "Error on onDraw ArEngine.SelectedPoint: " + ex.getMessage());
            }

        } else {

            clearSelectedPoiBitmaps();
            lastSelectedSummit = "";
        }


        //Ruler
        RuleDrawer.onDraw(canvas);
    }

    @Override
    public void destroy() {
        if (onScopeSummitScaledBmp != null) {
            onScopeSummitScaledBmp.recycle();
            onScopeSummitScaledBmp = null;
        }

        clearSelectedPoiBitmaps();
    }

    private void clearSelectedPoiBitmaps () {
        if (selectedSummitScaledBmp != null) {
            selectedSummitScaledBmp.recycle();
            selectedSummitScaledBmp = null;
        }

        if (scaledBitmap != null) {
            scaledBitmap.recycle();
            scaledBitmap = null;
        }
    }

}

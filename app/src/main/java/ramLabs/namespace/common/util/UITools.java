package ramLabs.namespace.common.util;

import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ListAdapter;

public class UITools {

    private static AlertDialog alertDialog;

    public static void Alert(Context context, String title, String msg) {
        try {
            alertDialog = new AlertDialog.Builder(context).create();
            alertDialog.setTitle(title);
            alertDialog.setMessage(msg);
            alertDialog.setButton(context.getString(android.R.string.ok), new DialogInterface.OnClickListener() {
                public void onClick(DialogInterface dialog, int which) {
                    alertDialog.hide();
                }
            });
            alertDialog.setIcon(ResourcesTool.Instance.icon);
            alertDialog.show();
        } catch (Exception ex) {
            //Log.e(TAG, "Error on Alert,  " + ex.getMessage());
        }
    }

    public static void DismissDialog(Dialog dialog) {
        if (dialog != null) {
            try {
                if (dialog.isShowing()) {
                    dialog.dismiss();
                }
            } catch (final IllegalArgumentException e) {
                // Handle or log or ignore
            } catch (final Exception e) {
                // Handle or log or ignore
            }
        }
    }

    public static void DismissDialog(DialogInterface dialog) {
        if (dialog != null) {
            try {
                dialog.dismiss();
            } catch (final IllegalArgumentException e) {
                // Handle or log or ignore
            } catch (final Exception e) {
                // Handle or log or ignore
            }
        }
    }

    public static int measureContentWidth(Context context, ListAdapter listAdapter) {
        ViewGroup mMeasureParent = null;
        int maxWidth = 0;
        View itemView = null;
        int itemType = 0;

        final int widthMeasureSpec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED);
        final int heightMeasureSpec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED);
        final int count = listAdapter.getCount();
        for (int i = 0; i < count; i++) {
            final int positionType = listAdapter.getItemViewType(i);
            if (positionType != itemType) {
                itemType = positionType;
                itemView = null;
            }

            if (mMeasureParent == null) {
                mMeasureParent = new FrameLayout(context);
            }

            itemView = listAdapter.getView(i, itemView, mMeasureParent);
            itemView.measure(widthMeasureSpec, heightMeasureSpec);

            final int itemWidth = itemView.getMeasuredWidth();

            if (itemWidth > maxWidth) {
                maxWidth = itemWidth;
            }
        }

        return maxWidth;
    }



    //VIEWER UTILS
    // -----------------------------------------------------------------

    public static float TextSize = 16;
    public static float RectHeight = (int) (16 * 1.6);
    public static float Radious = 16 / 2;
    public static int SegmentSize = 10;

    public static void setTextSize(int size) {
        UITools.TextSize = size * Metrics.Density;
        UITools.RectHeight = (int) (size * 1.6 * Metrics.Density);
        UITools.Radious = size / 2 * Metrics.Density;
    }

    public static void drawTextLegend(String text, float x, float y, float offsetY, Canvas canvas, Paint textPincel, Paint linePincel, Paint bckPincel) {

        float textLen = 0;

        String[] lines = text.split("\\n");
        for (String line : lines) {
            final float lineLen = textPincel.measureText(line) * 1.1f;
            if (lineLen > textLen) {
                textLen = lineLen;
            }
        }

        final float textLenHalf = textLen / 2f;

        final float bottomY = y - offsetY;

        RectF TmpRect = new RectF();

        final int prevAlpha = linePincel.getAlpha();
        linePincel.setAlpha(100);
        linePincel.setStrokeWidth(3 * Metrics.Density);
        canvas.drawLine(x, bottomY + Radious, x, y - Radious, linePincel);
        linePincel.setAlpha(prevAlpha);
        linePincel.setStrokeWidth(1 * Metrics.Density);

        TmpRect.set(x - textLenHalf, bottomY - (RectHeight * lines.length), x + textLenHalf, bottomY);
        canvas.drawRoundRect(TmpRect, Radious, Radious, bckPincel);
        canvas.drawRoundRect(TmpRect, Radious, Radious, linePincel);

        final float lineHeight = RectHeight * 0.9f;
        final float textX = (x - textLenHalf + Radious);
        final float textY = bottomY - (Radious * 0.8f);

        for (int lineNum = 0; lineNum < lines.length; lineNum++) {
            canvas.drawText(lines[lineNum], textX, textY - (lineHeight * (lines.length - (lineNum + 1))), textPincel);
        }
    }
}

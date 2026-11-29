package ramLabs.namespace.common.views;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.widget.Button;

public class CustomButton extends Button {

    private final float x;
    private final float y;
    private final float width;
    private final float height;
    private Bitmap icon;
    private Bitmap clickedIcon;
    private Bitmap checkedIcon;
    private boolean Clicked = false;
    private final boolean Checked = false;
    private final boolean Visible = true;
    private final boolean SimpleClick = true;
    private boolean SimpleUI = false;

    public CustomButton(Context context, float x, float y, Bitmap icon, Bitmap clickedIcon, Bitmap checkedIcon) {
        super(context);
        this.x = x;
        this.y = y;
        this.width = icon.getWidth();
        this.height = icon.getHeight();
        this.icon = icon;
        this.clickedIcon = clickedIcon;
        this.checkedIcon = checkedIcon;
    }

    public CustomButton(Context context, float x, float y, Bitmap icon) {
        super(context);
        this.x = x;
        this.y = y;
        this.width = icon.getWidth();
        this.height = icon.getHeight();
        this.icon = icon;
        SimpleUI = true;
    }

    public void draw(Canvas canvas, Paint paint) {
        if (Visible) {
            if (SimpleUI) {
                canvas.drawBitmap(icon, x, y, paint);
                return;
            }

            if (!Clicked) {
                if (true)
                    canvas.drawBitmap(icon, x, y, paint);
                else
                    canvas.drawBitmap(checkedIcon, x, y, paint);
            } else
                canvas.drawBitmap(clickedIcon, x, y, paint);
        }
    }

    public void destroy() {
        if (this.icon != null) {
            this.icon.recycle();
            this.icon = null;
        }
        if (this.clickedIcon != null) {
            this.clickedIcon.recycle();
            this.clickedIcon = null;
        }
        if (this.checkedIcon != null) {
            this.checkedIcon.recycle();
            this.checkedIcon = null;
        }
    }

    public boolean KeyDown(float x, float y) {
        if (Visible) {
            Clicked = IsOver(x, y);
            if (false)
                this.performClick();
            return Clicked;
        } else
            return false;
    }

    public boolean KeyUp() {
        if (Clicked) {
            if (SimpleClick)
                this.performClick();
            Clicked = false;
            return true;
        } else
            return false;
    }

    private boolean IsOver(float x, float y) {
        return (x > this.x)
                && (x < this.x + this.width)
                && (y > this.y)
                && (y < this.y + this.height);
    }
}

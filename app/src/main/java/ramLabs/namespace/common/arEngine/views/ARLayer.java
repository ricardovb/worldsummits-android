package ramLabs.namespace.common.arEngine.views;

import android.graphics.Canvas;

interface ARLayer {

    void drawOnCanvas (Canvas canvas);

    void destroy ();
}

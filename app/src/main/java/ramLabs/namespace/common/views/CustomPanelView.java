package ramLabs.namespace.common.views;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Paint.Style;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import ramLabs.namespace.common.arEngine.entities.ArPointOfInterest;
import ramLabs.namespace.common.arEngine.orientation.OrientationEngine;
import ramLabs.namespace.common.util.Metrics;
import ramLabs.namespace.common.util.ResourcesTool;
import ramLabs.namespace.common.util.UITools;
import ramLabs.namespace.common.util.image.ImageUtils;

//import android.util.Log;

public class CustomPanelView extends View {

    private String _comment = "";
    private String _msgTxt = "";

    private Bitmap _zoomSliderBitmap;
    private Bitmap _zoomInBitmap;
    private Bitmap _zoomPointerBitmap;
    private Bitmap _menuBitmap;
    private Bitmap _cameraBitmap;
    private Bitmap _mapBitmap;
    private Bitmap _adjustBitmap;
    private Bitmap _adjustBtnBitmap;
    private Bitmap _adjustSettedBtnBitmap;
    private Bitmap _adjustSetBtnBitmap;
    private Bitmap _adjustCancelBtnBitmap;
    private Bitmap _adjustResetBtnBitmap;
    private Bitmap _adjustRotateBtnBitmap;
    private Bitmap _compassBitmap;
    private Bitmap _poiListBitmap;
    private Bitmap _searchPoiBitmap;

    private boolean _showCamera = false;
    private RectF backGround;
    public static boolean ShowAdjust = false;
    private boolean _adjustSetted = false;

    private static Paint _txtpincel;
    private static Paint _pincelFloor;

    private static String _altitudetxt = "";
    private static String _calibratetxt = "";
    private static String _calibrateHelptxt = "";
    public float ClickedX = -1f;
    public float ClickedY = -1f;
    public int PointerOpacity = 0;

    public CustomPanelView(Context context) {
        super(context);
        InstantiateIt();
    }

    public CustomPanelView(Context context, AttributeSet attrs) {
        super(context, attrs);
        InstantiateIt();
    }

    private void InstantiateIt() {
        try {
            _txtpincel = new Paint(Paint.ANTI_ALIAS_FLAG);
            _txtpincel.setColor(Color.WHITE);
            _txtpincel.setStrokeWidth(1);
            _txtpincel.setStyle(Style.FILL_AND_STROKE);
            _txtpincel.setTextSize(UITools.TextSize);

            _pincelFloor = new Paint(Paint.ANTI_ALIAS_FLAG);
            _pincelFloor.setColor(Color.rgb(200, 200, 200));
            _pincelFloor.setStrokeWidth(Metrics.Density);
            _pincelFloor.setStyle(Style.STROKE);

        } catch (Exception ex) {
            ////Log.e(TAG, "Error on InstantiateIt: " + ex.getMessage());
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        try {
//			Log.i(Consts.LOG_TAG, Calendar.getInstance().getTimeInMillis() + " - CustomPanelView.onDraw... ");

            canvas.save();

            if (OrientationEngine.IsOnCalibrateMode) {
                final float radious = canvas.getHeight() * 0.3f;
                final float m = 360f / OrientationEngine.numSlots;

                final int currBearing = (int) (OrientationEngine.Bearing / m);
                final int currHeading = (int) (OrientationEngine.Heading / m);
                final int currGliding = (int) (OrientationEngine.Gliding / m);

                final int touchedAlpha = 235;
                final int cleanAlpha = 110;
                final int whiteAlpha = 160;
                final int blackAlpha = 50;

                final int totalProgress = (int) (OrientationEngine.numSlots * 2.4);
                int progress = 0;

                if (!_calibratetxt.equals("")) {
                    final RectF backGround = new RectF();
                    backGround.set(0, 0, canvas.getWidth(), canvas.getHeight() * 0.15f);
                    _txtpincel.setColor(Color.BLACK);
                    _txtpincel.setAlpha(100);
                    _txtpincel.setStyle(Style.FILL_AND_STROKE);
                    canvas.drawRect(backGround, _txtpincel);
                }

                final RectF boval = new RectF();
                boval.set((canvas.getWidth() / 2) - radious,
                        (canvas.getHeight() / 2) - radious / 2,
                        (canvas.getWidth() / 2) + radious,
                        (canvas.getHeight() / 2) + radious / 2);

                final RectF hoval = new RectF();
                hoval.set((canvas.getWidth() / 2),
                        (canvas.getHeight() / 2) - radious,
                        (canvas.getWidth() / 2),
                        (canvas.getHeight() / 2) + radious);

                final RectF goval = new RectF();
                goval.set((canvas.getWidth() / 2) - radious,
                        (canvas.getHeight() / 2) - radious,
                        (canvas.getWidth() / 2) + radious,
                        (canvas.getHeight() / 2) + radious);

                _txtpincel.setStrokeWidth(12 * Metrics.Density);
                _txtpincel.setStyle(Style.STROKE);

                for (int i = 0; i < OrientationEngine.numSlots; i++) {
                    if (i != currBearing) {
                        if (OrientationEngine.TouchedBearings[i]) {
                            _txtpincel.setARGB(touchedAlpha, whiteAlpha, whiteAlpha, touchedAlpha);
                            progress++;
                        } else {
                            _txtpincel.setARGB(cleanAlpha, blackAlpha, blackAlpha, cleanAlpha);
                        }
                    } else {
                        _txtpincel.setColor(Color.WHITE);
                        _txtpincel.setAlpha(touchedAlpha);
                    }
                    canvas.drawArc(boval, (i * m) + 1, m - 1, false, _txtpincel);

                    if ((i <= OrientationEngine.numSlots / 4) || (i >= (OrientationEngine.numSlots * 3) / 4)) {
                        if (i != currHeading) {
                            _txtpincel.setColor(Color.GREEN);

                            if (OrientationEngine.TouchedHeadings[i]) {
                                _txtpincel.setARGB(touchedAlpha, whiteAlpha, touchedAlpha, whiteAlpha);
                                progress++;
                            } else {
                                _txtpincel.setARGB(cleanAlpha, blackAlpha, cleanAlpha, blackAlpha);
                            }
                        } else {
                            _txtpincel.setColor(Color.WHITE);
                            _txtpincel.setAlpha(touchedAlpha);
                        }
                        canvas.drawArc(hoval, (-i * m) - 1, -(m - 1), false, _txtpincel);
                    }

                    if (i != currGliding) {
                        _txtpincel.setColor(Color.RED);

                        if (OrientationEngine.TouchedGlidings[i]) {
                            _txtpincel.setARGB(touchedAlpha, touchedAlpha, whiteAlpha, whiteAlpha);
                            progress++;
                        } else {
                            _txtpincel.setARGB(cleanAlpha, cleanAlpha, blackAlpha, blackAlpha);
                        }
                    } else {
                        _txtpincel.setColor(Color.WHITE);
                        _txtpincel.setAlpha(touchedAlpha);
                    }
                    canvas.drawArc(goval, ((-i * m) - 1) + 180, -(m - 1), false, _txtpincel);
                }

                _txtpincel.setColor(Color.WHITE);
                _txtpincel.setAlpha(255);
                _txtpincel.setStrokeWidth(1);
                _txtpincel.setStyle(Style.FILL_AND_STROKE);

                if (!_calibratetxt.equals("")) {
                    final int calcProgress = (int) (((float) progress / (float) totalProgress) * 100f);

                    canvas.drawText(_calibratetxt + calcProgress + "%", canvas.getWidth() * 0.03f, canvas.getHeight() * 0.06f, _txtpincel);
                    canvas.drawText(_calibrateHelptxt, canvas.getWidth() * 0.03f, canvas.getHeight() * 0.13f, _txtpincel);

                    if (calcProgress > 85) {
                        OrientationEngine.IsOnCalibrateMode = false;
                        invalidate();
                    }
                }
            } else {
                canvas.drawCircle(canvas.getWidth() / 2, canvas.getHeight() / 2, 17 * Metrics.Density, _pincelFloor);

                if (ShowAdjust) {
                    if (_adjustBitmap != null) {
                        try {
                            canvas.drawBitmap(_adjustBitmap, 0f, 0f, _txtpincel);
                            canvas.drawText("X: " + (int) OrientationEngine.GetInstance().GetOrientationAdjust().Bearing + ", Y: " + (int) OrientationEngine.GetInstance().GetOrientationAdjust().Heading, canvas.getWidth() / 2.3f, canvas.getHeight() / 2f, _txtpincel);
                            canvas.drawText("V: " + (int) Metrics.VCameraAngle, canvas.getWidth() / 16f, canvas.getHeight() * 0.75f, _txtpincel);
                            canvas.drawText("H: " + (int) Metrics.HCameraAngle, canvas.getWidth() * 0.77f, canvas.getHeight() * 0.75f, _txtpincel);
                        } catch (Exception ex) {
                            ////Log.e(TAG, "Error on onDraw compassRotatedBitmap: " + ex.getMessage());
                        }
                    }

                    if (_adjustSetBtnBitmap == null) {
                        Bitmap mBitmap = ImageUtils.decodeResource(getResources(), ResourcesTool.Instance.saveadjust);
                        _adjustSetBtnBitmap = Bitmap.createScaledBitmap(mBitmap, canvas.getWidth() / Metrics.ButtonControlSize, canvas.getWidth() / Metrics.ButtonControlSize, false);
                        mBitmap.recycle();
                        System.gc();
                    }
                    canvas.drawBitmap(_adjustSetBtnBitmap, canvas.getWidth() - (3 * (canvas.getWidth() / Metrics.ButtonControlSize)), 0, _txtpincel);

                    if (_adjustCancelBtnBitmap == null) {
                        Bitmap mBitmap = ImageUtils.decodeResource(getResources(), ResourcesTool.Instance.canceladjust);
                        _adjustCancelBtnBitmap = Bitmap.createScaledBitmap(mBitmap, canvas.getWidth() / Metrics.ButtonControlSize, canvas.getWidth() / Metrics.ButtonControlSize, false);
                        mBitmap.recycle();
                        System.gc();
                    }
                    canvas.drawBitmap(_adjustCancelBtnBitmap, canvas.getWidth() - (2 * (canvas.getWidth() / Metrics.ButtonControlSize)), 0, _txtpincel);

                    if (_adjustResetBtnBitmap == null) {
                        Bitmap mBitmap = ImageUtils.decodeResource(getResources(), ResourcesTool.Instance.resetadjust);
                        _adjustResetBtnBitmap = Bitmap.createScaledBitmap(mBitmap, canvas.getWidth() / Metrics.ButtonControlSize, canvas.getWidth() / Metrics.ButtonControlSize, false);
                        mBitmap.recycle();
                        System.gc();
                    }
                    canvas.drawBitmap(_adjustResetBtnBitmap, canvas.getWidth() - (canvas.getWidth() / Metrics.ButtonControlSize), 0, _txtpincel);

                    if (_adjustRotateBtnBitmap == null) {
                        Bitmap mBitmap = ImageUtils.decodeResource(getResources(), ResourcesTool.Instance.rotatescreen);
                        _adjustRotateBtnBitmap = Bitmap.createScaledBitmap(mBitmap, canvas.getWidth() / Metrics.ButtonControlSize, canvas.getWidth() / Metrics.ButtonControlSize, false);
                        mBitmap.recycle();
                        System.gc();
                    }
                    canvas.drawBitmap(_adjustRotateBtnBitmap, 0, 0, _txtpincel);
                } else {
                    if (backGround == null) {
                        backGround = new RectF();
                        backGround.set(0, 0, canvas.getWidth(), canvas.getHeight() * 0.08f);
                    }
                    _txtpincel.setColor(Color.BLACK);
                    _txtpincel.setAlpha(100);
                    _txtpincel.setStyle(Style.FILL_AND_STROKE);
                    canvas.drawRect(backGround, _txtpincel);
                    _txtpincel.setColor(Color.WHITE);
                    _txtpincel.setAlpha(255);

                    int despX = 0;
                    if (Metrics.ShowCompass)
                        despX = (int) (canvas.getWidth() / (Metrics.ButtonControlSize / 1.2));

                    if (!_comment.isEmpty()) {
                        //Draw comment
                        canvas.drawText(_comment, despX + canvas.getWidth() * 0.03f, canvas.getHeight() * 0.06f, _txtpincel);
                    } else {
                        //Draw altitude
                        canvas.drawText(_altitudetxt, despX + canvas.getWidth() * 0.03f, canvas.getHeight() * 0.06f, _txtpincel);
                    }

                    if (!_msgTxt.isEmpty()) {
                        _txtpincel.setColor(Color.argb(255, 240, 240, 240));
                        _txtpincel.setStyle(Style.FILL_AND_STROKE);
                        canvas.drawText(_msgTxt, canvas.getWidth() / 2 - (_txtpincel.measureText(_msgTxt) * 1.1f / 2), (float) (canvas.getHeight() * 3 / 4), _txtpincel);
                    }

                    //				canvas.drawText("-- " + _bearing + "  " + Metrics.IsWideScreen + " " + Metrics.Width + "X" + Metrics.Height , canvas.getWidth() * 0.03f, canvas.getHeight() * 0.16f, _txtpincel);

                    if (Metrics.ShowCompass) {
                        if (_compassBitmap == null) {
                            Bitmap mBitmap = ImageUtils.decodeResource(getResources(), ResourcesTool.Instance.compass);
                            _compassBitmap = Bitmap.createScaledBitmap(mBitmap, (int) (canvas.getWidth() / (Metrics.ButtonControlSize / 1.5)), (int) (canvas.getWidth() / (Metrics.ButtonControlSize / 1.5)), false);
                            mBitmap.recycle();
                            System.gc();
                        }
                        canvas.drawBitmap(_compassBitmap, 0, 0, _txtpincel);
                    }

                    //Draw poi list button
                    if (_poiListBitmap == null) {
                        Bitmap mBitmap = ImageUtils.decodeResource(getResources(), ResourcesTool.Instance.poilist);
                        _poiListBitmap = Bitmap.createScaledBitmap(mBitmap, canvas.getWidth() / Metrics.ButtonControlSize, canvas.getWidth() / Metrics.ButtonControlSize, false);
                        mBitmap.recycle();
                        System.gc();
                    }
                    canvas.drawBitmap(_poiListBitmap, 0, (float) (canvas.getWidth() / (Metrics.ButtonControlSize / 1.5)), _txtpincel);

                    //Draw search poi button
                    if (_searchPoiBitmap == null) {
                        Bitmap mBitmap = ImageUtils.decodeResource(getResources(), ResourcesTool.Instance.searchpoi);
                        _searchPoiBitmap = Bitmap.createScaledBitmap(mBitmap, canvas.getWidth() / Metrics.ButtonControlSize, canvas.getWidth() / Metrics.ButtonControlSize, false);
                        mBitmap.recycle();
                        System.gc();
                    }
                    canvas.drawBitmap(_searchPoiBitmap, 0, (float) (canvas.getWidth() / (Metrics.ButtonControlSize / 2.5)), _txtpincel);

                    //Draw menu button
                    if (_menuBitmap == null) {
                        Bitmap mBitmap = ImageUtils.decodeResource(getResources(), ResourcesTool.Instance.menubutton);
                        _menuBitmap = Bitmap.createScaledBitmap(mBitmap, canvas.getWidth() / Metrics.ButtonControlSize, canvas.getWidth() / Metrics.ButtonControlSize, false);
                        mBitmap.recycle();
                        System.gc();
                    }
                    canvas.drawBitmap(_menuBitmap, canvas.getWidth() - (canvas.getWidth() / Metrics.ButtonControlSize), 0, _txtpincel);

                    //Draw adjust button
                    if (!_adjustSetted) {
                        if (_adjustBtnBitmap == null) {
                            Bitmap mBitmap = ImageUtils.decodeResource(getResources(), ResourcesTool.Instance.adjust);
                            _adjustBtnBitmap = Bitmap.createScaledBitmap(mBitmap, canvas.getWidth() / Metrics.ButtonControlSize, canvas.getWidth() / Metrics.ButtonControlSize, false);
                            mBitmap.recycle();
                            System.gc();
                        }
                        canvas.drawBitmap(_adjustBtnBitmap, canvas.getWidth() - (3 * (canvas.getWidth() / Metrics.ButtonControlSize)), 0, _txtpincel);
                    } else {
                        if (_adjustSettedBtnBitmap == null) {
                            Bitmap mBitmap = ImageUtils.decodeResource(getResources(), ResourcesTool.Instance.adjustsetted);
                            _adjustSettedBtnBitmap = Bitmap.createScaledBitmap(mBitmap, canvas.getWidth() / Metrics.ButtonControlSize, canvas.getWidth() / Metrics.ButtonControlSize, false);
                            mBitmap.recycle();
                            System.gc();
                        }
                        canvas.drawBitmap(_adjustSettedBtnBitmap, canvas.getWidth() - (3 * (canvas.getWidth() / Metrics.ButtonControlSize)), 0, _txtpincel);
                    }

                    //Draw camera button
                    if (_showCamera && (_cameraBitmap != null)) {
                        canvas.drawBitmap(_cameraBitmap, canvas.getWidth() - (2 * (canvas.getWidth() / Metrics.ButtonControlSize)), 0, _txtpincel);
                    }

                    //Draw map button
                    if (_mapBitmap == null) {
                        Bitmap mBitmap = ImageUtils.decodeResource(getResources(), ResourcesTool.Instance.mapa);
                        _mapBitmap = Bitmap.createScaledBitmap(mBitmap, canvas.getWidth() / Metrics.ButtonControlSize, canvas.getWidth() / Metrics.ButtonControlSize, false);
                        mBitmap.recycle();
                        System.gc();
                    }
                    canvas.drawBitmap(_mapBitmap, 0, canvas.getHeight() - (canvas.getWidth() / Metrics.ButtonControlSize), _txtpincel);

                    //Draw zoom controls
                    if (_showCamera && Metrics.IsZoomSupported) {

                        float zoomRatio = (float) Metrics.Zoom / (float) Metrics.MaxZoom;

                        if (Metrics.Zoom <= 1) {
                            if (_zoomInBitmap == null) {
                                Bitmap mBitmap = ImageUtils.decodeResource(getResources(), ResourcesTool.Instance.zoom_in);
                                _zoomInBitmap = Bitmap.createScaledBitmap(mBitmap, canvas.getWidth() / Metrics.ZoomControlSize, canvas.getWidth() / Metrics.ZoomControlSize, false);
                                mBitmap.recycle();
                                System.gc();
                            }

                            canvas.drawBitmap(_zoomInBitmap, canvas.getWidth() - (canvas.getWidth() / Metrics.ZoomControlSize), canvas.getHeight() - ((canvas.getWidth() / Metrics.ZoomControlSize)), _txtpincel);
                        } else {
                            if (_zoomSliderBitmap == null) {
                                Bitmap mBitmap = ImageUtils.decodeResource(getResources(), ResourcesTool.Instance.zoom_slider);
                                _zoomSliderBitmap = Bitmap.createScaledBitmap(mBitmap, canvas.getWidth() / Metrics.ZoomControlSize, canvas.getWidth() * 3 / Metrics.ZoomControlSize, false);
                                mBitmap.recycle();
                                System.gc();
                            }

                            canvas.drawBitmap(_zoomSliderBitmap, canvas.getWidth() - (canvas.getWidth() / Metrics.ZoomControlSize), canvas.getHeight() - ((canvas.getWidth() / Metrics.ZoomControlSize) * 3), _txtpincel);

                            if (_zoomPointerBitmap == null) {
                                Bitmap mBitmap = ImageUtils.decodeResource(getResources(), ResourcesTool.Instance.zoom_pointer);
                                _zoomPointerBitmap = Bitmap.createScaledBitmap(mBitmap, (int) (canvas.getWidth() * 0.367f) / Metrics.ZoomControlSize, (int) ((canvas.getWidth() * 0.218f) / Metrics.ZoomControlSize), false);
                                mBitmap.recycle();
                                System.gc();
                            }

                            final float pointerX = canvas.getWidth() - (canvas.getWidth() / (Metrics.ZoomControlSize * 2.72f));
                            final float pointerY = canvas.getHeight() - (((canvas.getWidth() * 0.9f) / Metrics.ZoomControlSize)) - (((canvas.getWidth() / Metrics.ZoomControlSize) * 1.9f) * zoomRatio);
                            canvas.drawBitmap(_zoomPointerBitmap, pointerX, pointerY, _txtpincel);
                        }

                        _txtpincel.setColor(Color.WHITE);
                        _txtpincel.setStyle(Style.FILL_AND_STROKE);
                        canvas.drawText(Metrics.distanceToString(Metrics.DistanceOfView * Metrics.CropValue(zoomRatio, ArPointOfInterest.GetVisibilityForPoiType(0), 1.0f)), canvas.getWidth() - ((canvas.getWidth() / Metrics.ZoomControlSize) * 1.8f), canvas.getHeight() * 0.95f, _txtpincel);

                    }
                }

                if ((ClickedX > -1) && (ClickedY > -1)) {
                    _txtpincel.setColor(Color.YELLOW);
                    _txtpincel.setStyle(Style.STROKE);
                    _txtpincel.setAlpha(PointerOpacity);

                    final float radius = (1f - ((float)PointerOpacity / 255f)) * canvas.getWidth() / (Metrics.ButtonControlSize * 2.5f);
                    canvas.drawCircle(ClickedX, ClickedY, radius, _txtpincel);

                    _txtpincel.setStyle(Style.FILL_AND_STROKE);
                    canvas.drawCircle(ClickedX, ClickedY, 4f * Metrics.Density, _txtpincel);
                    _txtpincel.setColor(Color.WHITE);

                    if (PointerOpacity < 15) {
                        ClickedX = -1;
                        ClickedY = -1;
                        PointerOpacity = 0;
                    } else {
                        PointerOpacity -= 10;
                    }

                    invalidate();
                }
            }
        } catch (OutOfMemoryError | Exception e) {
//	        Log.e(Metrics.LOG_TAG, "Error on CustomPanelView.onDraw", e);
        }

//		Log.i(Consts.LOG_TAG, Calendar.getInstance().getTimeInMillis() + " - CustomPanelView.onDraw... FINISH");
    }

    public void SetComment(String msg) {
        if (!msg.equals(_comment)) {
            _comment = msg;
            invalidate();
        }
    }

    public void SetText(String msg) {
        if (!msg.equals(_msgTxt)) {
            _msgTxt = msg;
            invalidate();
        }
    }

    public boolean hasText () {
        return !_msgTxt.isEmpty();
    }

    public void SetCameraReady(boolean cameraIsReady) {

        if (_showCamera != cameraIsReady) {
            _showCamera = cameraIsReady;

            if (cameraIsReady) {
                if (_cameraBitmap == null) {
                    Bitmap mBitmap = ImageUtils.decodeResource(getResources(), ResourcesTool.Instance.camera);
                    _cameraBitmap = Bitmap.createScaledBitmap(mBitmap, Metrics.Width / Metrics.ButtonControlSize, Metrics.Width / Metrics.ButtonControlSize, false);
                    mBitmap.recycle();
                    System.gc();
                }
            }

            invalidate();
        }
    }

    public void SetShowAdjust(boolean showAdjust) {
        try {
            if (ShowAdjust != showAdjust) {
                ShowAdjust = showAdjust;

                if (ShowAdjust && (_adjustBitmap == null)) {
                    Bitmap mBitmap = ImageUtils.decodeResource(getResources(), ResourcesTool.Instance.adjustarrows);
                    _adjustBitmap = Bitmap.createScaledBitmap(mBitmap, Metrics.Width, Metrics.Height, false);
                    mBitmap.recycle();
                    System.gc();
                }
            }
        } catch (OutOfMemoryError e) {
            ShowAdjust = false;
//	        Log.e(Metrics.LOG_TAG, "Error on CustomPanelView.onDraw OutOfMemoryError", e);
        } catch (Exception ex) {
            ////Log.e(TAG, "Main Error: " + ex.getMessage());
        }
    }

    public void SetAltitude(int altitude, int accuracy) {
        try {
            _comment = "";
            _altitudetxt = getContext().getString(ResourcesTool.Instance.app_cust_panel_view_altitudetxt, altitude, accuracy);

            if (_calibratetxt.equals("")) {
                _calibratetxt = getContext().getString(ResourcesTool.Instance.app_cust_panel_view_calibratingtxt);
                _calibrateHelptxt = getContext().getString(ResourcesTool.Instance.app_cust_panel_view_calibratehelptxt);
            }

            invalidate();
        } catch (Exception ex) {
            //Log.e(TAG, "Error on SetBearing: " + ex.getMessage());
        }
    }

    public void SetAdjustSetted(boolean setted) {
        _adjustSetted = setted;
    }

    public void Destroy() {
        if (_zoomSliderBitmap != null) {
            _zoomSliderBitmap.recycle();
            _zoomSliderBitmap = null;
        }

        if (_zoomInBitmap != null) {
            _zoomInBitmap.recycle();
            _zoomInBitmap = null;
        }

        if (_zoomPointerBitmap != null) {
            _zoomPointerBitmap.recycle();
            _zoomPointerBitmap = null;
        }

        if (_menuBitmap != null) {
            _menuBitmap.recycle();
            _menuBitmap = null;
        }

        if (_cameraBitmap != null) {
            _cameraBitmap.recycle();
            _cameraBitmap = null;
        }

        if (_mapBitmap != null) {
            _mapBitmap.recycle();
            _mapBitmap = null;
        }

        if (_adjustBitmap != null) {
            _adjustBitmap.recycle();
            _adjustBitmap = null;
        }

        if (_adjustBtnBitmap != null) {
            _adjustBtnBitmap.recycle();
            _adjustBtnBitmap = null;
        }

        if (_adjustSettedBtnBitmap != null) {
            _adjustSettedBtnBitmap.recycle();
            _adjustSettedBtnBitmap = null;
        }

        if (_adjustSetBtnBitmap != null) {
            _adjustSetBtnBitmap.recycle();
            _adjustSetBtnBitmap = null;
        }

        if (_adjustCancelBtnBitmap != null) {
            _adjustCancelBtnBitmap.recycle();
            _adjustCancelBtnBitmap = null;
        }

        if (_adjustResetBtnBitmap != null) {
            _adjustResetBtnBitmap.recycle();
            _adjustResetBtnBitmap = null;
        }

        if (_compassBitmap != null) {
            _compassBitmap.recycle();
            _compassBitmap = null;
        }

        if (_poiListBitmap != null) {
            _poiListBitmap.recycle();
            _poiListBitmap = null;
        }

        if (_searchPoiBitmap != null) {
            _searchPoiBitmap.recycle();
            _searchPoiBitmap = null;
        }
    }

    public void setClickedPoint(float touchedX, float touchedY) {
        ClickedX = touchedX;
        ClickedY = touchedY;
        PointerOpacity = 255;
        invalidate();
    }
}



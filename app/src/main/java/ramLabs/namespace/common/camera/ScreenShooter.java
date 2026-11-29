package ramLabs.namespace.common.camera;

import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Paint.Style;
import android.graphics.RectF;
import android.media.ExifInterface;
import android.os.Build;
import android.os.Environment;
import android.os.Handler;
import android.util.Log;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;

import ramLabs.namespace.common.arEngine.entities.ArPointOfInterest;
import ramLabs.namespace.common.arEngine.entities.ArRoute;
import ramLabs.namespace.common.arEngine.orientation.OrientationEngine;
import ramLabs.namespace.common.util.Metrics;
import ramLabs.namespace.common.util.ResourcesTool;
import ramLabs.namespace.common.util.image.ImageUtils;

public class ScreenShooter {

    private static Resources res;
    private static Handler photoHandler;

    public static List<ArPointOfInterest> TargetedPoints;
    public static HashMap<String, ArRoute> TargetedRoutes;
    public static int Floor;

    public static String LastPhotoUri;

    public static void DoScreenShoot(Preview preview, Handler photoHandler, List<ArPointOfInterest> targetedPoints, HashMap<String, ArRoute> targetedRoutes, int floor, Resources res) {
        try {
            if ((preview != null) && (targetedPoints != null)) {
                Preview.IsCameraReady = false;

                ScreenShooter.res = res;

                ScreenShooter.LastPhotoUri = "";

                ScreenShooter.TargetedPoints = targetedPoints;
                ScreenShooter.TargetedRoutes = targetedRoutes;
                ScreenShooter.Floor = floor;

                ScreenShooter.photoHandler = photoHandler;
                ScreenShooter.photoHandler.sendEmptyMessage(-1);

                if (preview.takePhoto())
                    return;
            }
        } catch (Exception ex) {
            Log.e(Metrics.LOG_TAG, "DoScreenShoot Error: " + ex.getMessage());
        }

        if (!Preview.IsCameraReady) {
            Preview.IsCameraReady = true;

            ScreenShooter.LastPhotoUri = "";
            photoHandler.sendEmptyMessage(0);
        }
    }

    public static void DoScreenShootCallback(byte[] photoData) {
        class OneShootTask implements Runnable {
            byte[] _photoData;

            OneShootTask(byte[] photoData) {
                _photoData = photoData;
            }

            public void run() {
                DoScreenShootCallbackTask(_photoData);
            }
        }

        Thread t = new Thread(new OneShootTask(photoData));
        t.start();
    }

    private static void DoScreenShootCallbackTask(byte[] photoData) {
        try {
            //Log.i(Metrics.LOG_TAG, "DoScreenShootCallback called ...");

            // Some constants
            final String SCREENSHOTS_LOCATIONS = (new File(Environment.getExternalStorageDirectory(), ScreenShooter.res.getString(ResourcesTool.Instance.photo_folder))).getAbsolutePath();

            //Log.i(TAG, "DoScreenShootCallback decodeByteArray");
            Bitmap bmp = ImageUtils.decodeByteArray(photoData);
            if (bmp != null) {

                // Create the bitmap to use to draw the screenshot
                final Bitmap bitmap = Bitmap.createBitmap(bmp.getWidth(), bmp.getHeight(), Bitmap.Config.ARGB_4444);
                final Canvas canvas = new Canvas(bitmap);

                final float sX = (float) bmp.getWidth() / Metrics.Width;
                final float sY = (float) bmp.getHeight() / Metrics.Height;


                // Draw background
                //background.draw(canvas);
                //Log.i(TAG, "DoScreenShootCallback drawBitmap");
                canvas.drawBitmap(bmp, 0, 0, null);

                // Draw summits
                //Log.i(TAG, "DoScreenShootCallback drawing summits:  sX: " + sX + " , sY: " + sY);

                Paint pincel3 = new Paint(Paint.ANTI_ALIAS_FLAG);
                pincel3.setStrokeWidth(1);
                pincel3.setStyle(Style.FILL_AND_STROKE);
                pincel3.setTextSize(Metrics.TextSize * Metrics.Density * sX * 0.75f);
                pincel3.setColor(Color.WHITE);

                Paint pincel4 = new Paint(Paint.ANTI_ALIAS_FLAG);
                pincel4.setAlpha(128);

                canvas.drawText(ScreenShooter.res.getString(ResourcesTool.Instance.app_name), canvas.getWidth() * 0.03f, canvas.getHeight() * 0.06f, pincel3);

                canvas.rotate(-(float) (OrientationEngine.GetInstance().getOrientation().GetFinalGliding()),
                        Metrics.CenterX * sX, Metrics.CenterY * sY);

                pincel3.setColor(Color.RED);

                List<RectF> rectangles = new ArrayList<>();

                final float rectHeight = (Metrics.TextSize * Metrics.Density * sY);

                if (TargetedPoints != null) {
                    Collections.sort(TargetedPoints, new Comparator<ArPointOfInterest>() {
                        @Override
                        public int compare(ArPointOfInterest lhs, ArPointOfInterest rhs) {
                            return rhs.compareTo(lhs);
                        }
                    });

                    for (ArPointOfInterest targetedSummit : TargetedPoints) {
                        try {
                            //Log.i(TAG, "DoScreenShootCallback summit: " + summit.Name + " dist: " + summit.TmpDistance);

                            final int size = (int) (targetedSummit.GetSize() * sX * 0.90f);

                            final String summitTxt = targetedSummit.GetName();
                            float textLen = pincel3.measureText(summitTxt) * 1.2f;

                            float top = (float) ((targetedSummit.drawY * sY) - (size * 1.3) - ((size / 4)));
                            float bottom = top + rectHeight;
                            float left = (float) ((targetedSummit.drawX * sX) - (textLen / 1.9) + (size / 2));
                            float right = left + textLen;

                            RectF rect = new RectF();
                            rect.set(left, top, right, bottom);

                            if (rect.top < 0)
                                rect.offset(0, -rect.top);

                            if (rect.bottom > canvas.getHeight())
                                rect.offset(0, canvas.getHeight() - rect.bottom);

                            if (rect.left < 0)
                                rect.offset(-rect.left, 0);

                            if (rect.right > canvas.getWidth())
                                rect.offset(canvas.getWidth() - rect.right, 0);

                            if (!rectangles.contains(rect)) {
                                Iterator<RectF> rectIt = rectangles.iterator();

                                int tries = 0;
                                final int maxTries = 30;
                                while (rectIt.hasNext() && tries < maxTries) {
                                    RectF tmpRect = rectIt.next();

                                    if (tmpRect.intersect(rect)) {
                                        if (tmpRect.top > rect.top) {
                                            rect.offset(0, -rectHeight / 2);
                                        } else {
                                            rect.offset(0, rectHeight / 2);
                                        }

                                        rectIt = rectangles.iterator();
                                        tries++;
                                    }
                                }

                                if (tries < maxTries) {
                                    rectangles.add(rect);
                                    canvas.drawBitmap(targetedSummit.GetBitmap(size, 0, true), ((targetedSummit.drawX * sX) - (size / 2)), ((targetedSummit.drawY * sY) - size), pincel4);
                                    canvas.drawText(summitTxt, rect.left, rect.centerY(), pincel3);
                                }
                            }
                        } catch (OutOfMemoryError e) {
                            Log.e(Metrics.LOG_TAG, "DoScreenShootCallback: Error... OutOfMemoryError", e);
                        } catch (Exception ex) {
                            Log.e(Metrics.LOG_TAG, "Error on DoScreenShootCallback summit: " + ex.getMessage());
                        }
                    }
                }

//                if (tarjetedWaypoints != null) {
//                    ArWayPoint prevWayPoint = null;
//
//                    //pincelLine.setColor(Color.RED);
//
//                    for (ArWayPoint wayPoint : CustomView.TargetedRoutes) {
//                        try {
//                            //canvas.drawText(wayPoint.Altitude + " . " + wayPoint.Index, (float)(wayPoint.TmpPosX - Radious), (float)(wayPoint.TmpY - (wayPoint.GetSize() * 1.3) - (Radious/2)), pincel3);
//
//                            if ((wayPoint != null) && (prevWayPoint != null)) {
//                                if (wayPoint.Index == (prevWayPoint.Index + 1)) {
//                                    if (((Math.abs((wayPoint.TmpPosX * sX) - Metrics.CenterX) < canvas.getWidth() * 1.5) && (Math.abs((prevWayPoint.TmpPosX * sX) - Metrics.CenterX) < canvas.getWidth() * 1.5) && (wayPoint.TmpDistance < 3f)) || (wayPoint.IsOver) || (prevWayPoint.IsOver)) {
//                                        int green = 255 - (int) (255f * (wayPoint.TmpDistance / 8f));
//                                        if (green < 25)
//                                            green = 25;
//
//                                        pincel3.setColor(Color.argb(green, 0, green, 0));
//
//                                        if (prevWayPoint.TmpDistance < 0.15f) {
//                                            pincel3.setStrokeWidth((green * Metrics.Density * sX) / 40f);
//
//                                            if (wayPoint.IsOver) {
//                                                //pincelLine.setColor(Color.YELLOW);
//
//                                                canvas.drawLine(((float) prevWayPoint.TmpPosX - (prevWayPoint.GetSize() * 0.35f)) * sX, (float) (prevWayPoint.TmpY * sY), (float) ((canvas.getWidth() - (canvas.getWidth() / 2)) - (canvas.getWidth() / 4)), (float) ((canvas.getHeight() * 1.5)), pincel3);
//                                                canvas.drawLine(((float) prevWayPoint.TmpPosX + (prevWayPoint.GetSize() * 0.35f)) * sX, (float) (prevWayPoint.TmpY * sY), (float) ((canvas.getWidth() - (canvas.getWidth() / 2)) + (canvas.getWidth() / 4)), (float) ((canvas.getHeight() * 1.5)), pincel3);
//                                            } else {
//                                                if (prevWayPoint.IsOver) {
//                                                    //pincelLine.setColor(Color.BLUE);
//
//                                                    canvas.drawLine(((float) wayPoint.TmpPosX - (wayPoint.GetSize() * 0.35f)) * sX, (float) (wayPoint.TmpY * sY), (float) ((canvas.getWidth() - (canvas.getWidth() / 2)) - (canvas.getWidth() / 4)), (float) ((canvas.getHeight() * 1.5)), pincel3);
//                                                    canvas.drawLine(((float) wayPoint.TmpPosX + (wayPoint.GetSize() * 0.35f)) * sX, (float) (wayPoint.TmpY * sY), (float) ((canvas.getWidth() - (canvas.getWidth() / 2)) + (canvas.getWidth() / 4)), (float) ((canvas.getHeight() * 1.5)), pincel3);
//                                                } else {
//                                                    //pincelLine.setColor(Color.GREEN);
//
//                                                    canvas.drawLine(((float) prevWayPoint.TmpPosX - (prevWayPoint.GetSize() * 0.35f)) * sX, (float) (prevWayPoint.TmpY * sY), ((float) wayPoint.TmpPosX - (wayPoint.GetSize() * 0.35f)) * sX, (float) (wayPoint.TmpY * sY), pincel3);
//                                                    canvas.drawLine(((float) prevWayPoint.TmpPosX + (prevWayPoint.GetSize() * 0.35f)) * sX, (float) (prevWayPoint.TmpY * sY), ((float) wayPoint.TmpPosX + (wayPoint.GetSize() * 0.35f)) * sX, (float) (wayPoint.TmpY * sY), pincel3);
//
//                                                    //canvas.drawCircle((float)wayPoint.TmpPosX, (float)(wayPoint.TmpY), wayPoint.GetSize() * 0.3f, pincelLine);
//                                                }
//                                            }
//                                        } else {
//                                            pincel3.setStrokeWidth(wayPoint.GetSize() * sX);
//                                            //pincelLine.setColor(Color.RED);
//                                            canvas.drawLine((float) prevWayPoint.TmpPosX * sX, (float) (prevWayPoint.TmpY * sY), (float) wayPoint.TmpPosX * sX, (float) (wayPoint.TmpY * sY), pincel3);
//                                        }
//                                    }
//                                }
//                                //else
//                                //	Log.e(Metrics.LOG_TAG, "Wrong indexes, wayPoint.Index " + wayPoint.Index + " , prv: " + prevWayPoint.Index);
//                            }
//
//                            prevWayPoint = wayPoint;
//                        } catch (OutOfMemoryError e) {
//                            Log.e(Metrics.LOG_TAG, "DoScreenShootCallback: Error... OutOfMemoryError", e);
//                        } catch (Exception ex) {
//                            Log.e(Metrics.LOG_TAG, "Error on onDraw waypoint: " + ex.getMessage());
//                        }
//                    }
//                }

                // Save the screenshot to the file system
                FileOutputStream fos;
                try {
                    final File sddir = new File(SCREENSHOTS_LOCATIONS);
                    if (!sddir.exists()) {
                        sddir.mkdirs();
                    }

                    //Log.i(Metrics.LOG_TAG, "DoScreenShootCallback Folder ready ... SCREENSHOTS_LOCATIONS: " + SCREENSHOTS_LOCATIONS);

                    String tmpUri = SCREENSHOTS_LOCATIONS + "/" + System.currentTimeMillis() + ".jpg";
                    fos = new FileOutputStream(tmpUri);
                    if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 90, fos)) {
                        //Log.i(TAG, "Compress/Write failed");
                    }
                    fos.flush();
                    fos.close();

                    ScreenShooter.LastPhotoUri = tmpUri;

                    ScreenShooter.photoHandler.sendEmptyMessage(0);
                    //Log.i(Metrics.LOG_TAG, "DoScreenShootCallback Done ...");
                    return;

                } catch (FileNotFoundException e) {
                    Log.e(Metrics.LOG_TAG, "DoScreenShootCallback Error FileNotFoundException: " + e.getMessage());
                } catch (OutOfMemoryError e) {
                    Log.e(Metrics.LOG_TAG, "DoScreenShootCallback: Error... OutOfMemoryError", e);
                } catch (IOException e) {
                    Log.e(Metrics.LOG_TAG, "DoScreenShootCallback Error IOException: " + e.getMessage());
                }

            } else {
                Log.e(Metrics.LOG_TAG, "DoScreenShootCallback: Error... Can't create bitmap from photodata.");
            }


        } catch (OutOfMemoryError e) {
            Log.e(Metrics.LOG_TAG, "DoScreenShootCallback: Error... OutOfMemoryError", e);
        } catch (Exception ex) {
            Log.e(Metrics.LOG_TAG, "DoScreenShootCallback Error: " + ex.getMessage());
        }

        ScreenShooter.LastPhotoUri = "";
        ScreenShooter.photoHandler.sendEmptyMessage(0);
    }

    public static Bitmap rotateBitmap(String src, Bitmap bitmap) {
        try {
            int orientation = getExifOrientation(src);

            if (orientation == 1) {
                //Log.i(Metrics.LOG_TAG, "rotateBitmap: Not rotated...");
                return null;
            }

            Matrix matrix = new Matrix();
            switch (orientation) {
                case ExifInterface.ORIENTATION_FLIP_HORIZONTAL:
                    //Log.i(Metrics.LOG_TAG, "rotateBitmap: ORIENTATION_FLIP_HORIZONTAL...");
                    matrix.setScale(-1, 1);
                    break;
                case ExifInterface.ORIENTATION_ROTATE_180:
                    //Log.i(Metrics.LOG_TAG, "rotateBitmap: ORIENTATION_ROTATE_180...");
                    matrix.setRotate(180);
                    break;
                case ExifInterface.ORIENTATION_FLIP_VERTICAL:
                    //Log.i(Metrics.LOG_TAG, "rotateBitmap: ORIENTATION_FLIP_VERTICAL...");
                    matrix.setRotate(180);
                    matrix.postScale(-1, 1);
                    break;
                case ExifInterface.ORIENTATION_TRANSPOSE:
                    //Log.i(Metrics.LOG_TAG, "rotateBitmap: ORIENTATION_TRANSPOSE...");
                    matrix.setRotate(90);
                    matrix.postScale(-1, 1);
                    break;
                case ExifInterface.ORIENTATION_ROTATE_90:
                    //Log.i(Metrics.LOG_TAG, "rotateBitmap: ORIENTATION_ROTATE_90...");
                    matrix.setRotate(90);
                    break;
                case ExifInterface.ORIENTATION_TRANSVERSE:
                    //Log.i(Metrics.LOG_TAG, "rotateBitmap: ORIENTATION_TRANSVERSE...");
                    matrix.setRotate(-90);
                    matrix.postScale(-1, 1);
                    break;
                case ExifInterface.ORIENTATION_ROTATE_270:
                    //Log.i(Metrics.LOG_TAG, "rotateBitmap: ORIENTATION_ROTATE_270...");
                    matrix.setRotate(-90);
                    break;
                default:
                    //Log.i(Metrics.LOG_TAG, "rotateBitmap: default...");
                    return null;
            }

            try {
                Bitmap oriented = Bitmap.createBitmap(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), matrix, true);
                bitmap.recycle();
                Log.i(Metrics.LOG_TAG, "rotateBitmap: Rotated and finished...");
                return oriented;
            } catch (OutOfMemoryError e) {
                e.printStackTrace();
                Log.e(Metrics.LOG_TAG, "rotateBitmap: Error... OutOfMemoryError", e);
                return null;
            }
        } catch (Exception e) {
            Log.e(Metrics.LOG_TAG, "rotateBitmap: Error... Exception", e);
            e.printStackTrace();
        }

        //Log.i(Metrics.LOG_TAG, "rotateBitmap: default...");
        return null;
    }

    private static int getExifOrientation(String src) {
        int orientation = 1;

        try {
            /**
             * if your are targeting only api level >= 5
             * ExifInterface exif = new ExifInterface(src);
             * orientation = exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, 1);
             */
            if (Build.VERSION.SDK_INT >= 5) {
                Class<?> exifClass = Class.forName("android.media.ExifInterface");
                Constructor<?> exifConstructor = exifClass.getConstructor(String.class);
                Object exifInstance = exifConstructor.newInstance(src);
                Method getAttributeInt = exifClass.getMethod("getAttributeInt", String.class, int.class);
                Field tagOrientationField = exifClass.getField("TAG_ORIENTATION");
                String tagOrientation = (String) tagOrientationField.get(null);
                orientation = (Integer) getAttributeInt.invoke(exifInstance, tagOrientation, 1);
            }
        } catch (ClassNotFoundException e) {
            e.printStackTrace();
        } catch (SecurityException e) {
            e.printStackTrace();
        } catch (NoSuchMethodException e) {
            e.printStackTrace();
        } catch (IllegalArgumentException e) {
            e.printStackTrace();
        } catch (InstantiationException e) {
            e.printStackTrace();
        } catch (IllegalAccessException e) {
            e.printStackTrace();
        } catch (InvocationTargetException e) {
            e.printStackTrace();
        } catch (NoSuchFieldException e) {
            e.printStackTrace();
        }

        return orientation;
    }
}

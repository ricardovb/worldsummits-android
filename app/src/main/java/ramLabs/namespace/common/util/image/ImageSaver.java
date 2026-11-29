package ramLabs.namespace.common.util.image;

import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Handler;
import android.util.Log;

import java.io.File;
import java.io.FileOutputStream;

import ramLabs.namespace.common.camera.ScreenShooter;
import ramLabs.namespace.common.util.FileTools;
import ramLabs.namespace.common.util.Metrics;

public class ImageSaver {

    private static Handler photoHandler;
    public static Uri LastPhotoUri;

    public static void Save(Uri imageUri, Handler photoHandler) {
        ImageSaver.photoHandler = photoHandler;
        ImageSaver.LastPhotoUri = null;

        class SaveImageTask implements Runnable {
            Uri _imageUri;

            SaveImageTask(Uri imageUri) {
                _imageUri = imageUri;
            }

            public void run() {
                SaveImageTaskProcess(_imageUri);
            }
        }

        Thread t = new Thread(new SaveImageTask(imageUri));
        t.start();
    }

    private static void SaveImageTaskProcess(Uri imageUri) {
        try {
            File file = new File(imageUri.getPath());
            if (file.exists()) {
                Bitmap capBmp = FileTools.decodeScaledFile(file, Metrics.MaxImagePixels);
                if (capBmp != null) {
                    Bitmap rotatedBmp = ScreenShooter.rotateBitmap(imageUri.getPath(), capBmp);

                    if (rotatedBmp == null)
                        rotatedBmp = capBmp;

                    FileOutputStream fos = new FileOutputStream(file);

                    rotatedBmp.compress(Bitmap.CompressFormat.JPEG, 90, fos);
                    fos.close();


                    ImageSaver.LastPhotoUri = imageUri;

                    rotatedBmp.recycle();
                    capBmp.recycle();
                    System.gc();

                    if (ImageSaver.photoHandler != null)
                        ImageSaver.photoHandler.sendEmptyMessage(1);

                    return;
                }
            }
        } catch (OutOfMemoryError e) {
            Log.e(Metrics.LOG_TAG, "DoScreenShootCallback: Error... OutOfMemoryError", e);
        } catch (Exception ex) {
            Log.e(Metrics.LOG_TAG, "DoScreenShootCallback Error: " + ex.getMessage());
        }

        try {
            ImageSaver.LastPhotoUri = null;
            if (ImageSaver.photoHandler != null)
                ImageSaver.photoHandler.sendEmptyMessage(0);

            System.gc();
        } catch (Exception ex) {
            Log.e(Metrics.LOG_TAG, "DoScreenShootCallback Error 2: " + ex.getMessage());
        }
    }

    public static void Clear() {
        ImageSaver.LastPhotoUri = null;
        ImageSaver.photoHandler = null;
    }
}

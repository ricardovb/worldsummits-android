package ramLabs.namespace.common.util.image;

import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URL;

import ramLabs.namespace.common.util.ArrayTools;
import ramLabs.namespace.common.util.Log;

public class ImageUtils {

    private static BitmapFactory.Options opts;

    public static Bitmap decodeResource (Resources res, int id){
        if (opts == null) {
            opts = new BitmapFactory.Options();
            opts.inPreferredConfig = Bitmap.Config.ARGB_8888;
        }

        return BitmapFactory.decodeResource(res, id, opts);
    }

    public static Bitmap getBitmap(String url) {
        File f = new File(url);

        //from SD cache
        Bitmap b = decodeFile(f);
        if (b != null)
            return b;

        //from web
        try {
            Bitmap bitmap;
            InputStream is = new URL(url).openStream();
            OutputStream os = new FileOutputStream(f);
            ArrayTools.CopyStream(is, os);
            os.close();
            bitmap = decodeFile(f);
            return bitmap;
        } catch (OutOfMemoryError ex) {
            Log.e("Error on ImageUtils.getBitmap OutOfMemoryError: ", ex);
            return null;
        } catch (Exception ex) {
            Log.e("Error on ImageUtils.getBitmap Error: ", ex);
            return null;
        }
    }

    //decodes image and scales it to reduce memory consumption
    private static Bitmap decodeFile(File f) {
        try {
            //decode image size
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeStream(new FileInputStream(f), null, o);

            //Find the correct scale value. It should be the power of 2.
            final int REQUIRED_SIZE = 120;
            int width_tmp = o.outWidth, height_tmp = o.outHeight;
            int scale = 1;
            while (true) {
                if (width_tmp / 2 < REQUIRED_SIZE || height_tmp / 2 < REQUIRED_SIZE)
                    break;
                width_tmp /= 2;
                height_tmp /= 2;
                scale *= 2;
            }

            //decode with inSampleSize
            BitmapFactory.Options o2 = new BitmapFactory.Options();
            o2.inSampleSize = scale;
            return BitmapFactory.decodeStream(new FileInputStream(f), null, o2);
        } catch (FileNotFoundException ex) {
            Log.e("Error on ImageUtils.decodeFile FileNotFoundException: ", ex);
        } catch (OutOfMemoryError ex) {
            Log.e("Error on ImageUtils.decodeFile OutOfMemoryError: ", ex);
        }
        return null;
    }

    //decodes image and scales it to reduce memory consumption
    public static Bitmap decodeByteArray(byte[] data) {
        try {
            //decode image size
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeByteArray(data, 0, data.length, o);

            //decode with inSampleSize
            BitmapFactory.Options o2 = new BitmapFactory.Options();
            o2.inSampleSize = calculateInSampleSize(o2, o.outWidth, o.outHeight);;
            return BitmapFactory.decodeByteArray(data, 0, data.length, o2);
        } catch (OutOfMemoryError ex) {
            Log.e("Error on ImageUtils.decodeFile OutOfMemoryError: ", ex);
        }
        return null;
    }

    public static int calculateInSampleSize(
            BitmapFactory.Options options, int reqWidth, int reqHeight) {
        // Raw height and width of image
        final int height = options.outHeight;
        final int width = options.outWidth;
        int inSampleSize = 1;

        if (height > reqHeight || width > reqWidth) {

            final int halfHeight = height / 2;
            final int halfWidth = width / 2;

            // Calculate the largest inSampleSize value that is a power of 2 and keeps both
            // height and width larger than the requested height and width.
            while ((halfHeight / inSampleSize) > reqHeight
                    && (halfWidth / inSampleSize) > reqWidth) {
                inSampleSize *= 2;
            }
        }

        return inSampleSize;
    }


    public static boolean SaveBitmap(Uri imageUri, Bitmap image) {
        try {
            File file = new File(imageUri.getPath());

            if (image != null) {
                FileOutputStream fos = new FileOutputStream(file);

                image.compress(Bitmap.CompressFormat.JPEG, 90, fos);
                fos.close();

                return true;
            }
        } catch (OutOfMemoryError ex) {
            Log.e("Error on ImageUtils.SaveBitmap OutOfMemoryError: ", ex);
        } catch (Exception ex) {
            Log.e("Error on ImageUtils.SaveBitmap Error: ", ex);
        }

        return false;
    }
}

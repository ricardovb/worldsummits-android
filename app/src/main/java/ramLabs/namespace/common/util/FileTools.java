package ramLabs.namespace.common.util;

import android.content.ContentUris;
import android.content.Context;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.Bitmap.CompressFormat;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.DocumentsContract;
import android.provider.MediaStore;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.zip.Inflater;

public class FileTools {

    public static String readTextFile(InputStream inputStream) {
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();

        byte[] buf = new byte[1024];
        int len;

        try {
            while ((len = inputStream.read(buf)) != -1) {
                outputStream.write(buf, 0, len);
            }

            outputStream.close();
            inputStream.close();
        } catch (Exception ex) {
            Log.e("FileTools.readTextFile error: ", ex);
        }

        return outputStream.toString();
    }

    public static String readTextFile(String filePath) {
        try {
            File file = new File(filePath);

            if (file.exists()) {
                InputStream stream = new FileInputStream(file);
                return FileTools.readTextFile(stream);
            }
        } catch (Exception ex) {
            if (!filePath.endsWith(".log"))
                Log.e("FileTools.readTextFile 2 error: ", ex);
        }

        return "";
    }

    public static boolean writeTextFile(String data, String filePath) {
        try {
            File file = new File(filePath);

            FileOutputStream stream = new FileOutputStream(file);
            try {
                stream.write(data.getBytes());
            } finally {
                stream.close();
            }
            return true;
        } catch (IOException ex) {
            if (!filePath.endsWith(".log"))
                Log.e("File write failed: ", ex);
            return false;
        }
    }

    public static void MoveToOlderFile(String filePath, String newfilePath) {
        try {
            final File file = new File(filePath);
            if (file.exists()) {
                if (file.length() > 65536) {
                    final File destFile = new File(newfilePath);
                    file.renameTo(destFile);
                }
            }
        } catch (Exception ignored) {
        }
    }

    public static String getImageBytes(String imagePath) {
        try {
            File imagefile = new File(imagePath);

            Bitmap bm = decodeScaledFile(imagefile, Metrics.MaxImagePixels);
            if (bm != null) {
                ByteArrayOutputStream stream = new ByteArrayOutputStream();
                bm.compress(CompressFormat.JPEG, 90, stream);

                // get the base 64 string
                return android.util.Base64.encodeToString(stream.toByteArray(), android.util.Base64.NO_WRAP);
            }
        } catch (OutOfMemoryError e) {
//	        Log.e(Metrics.LOG_TAG, "Error on CustomPanelView.onDraw OutOfMemoryError", e);
        } catch (Exception ex) {
            //Log.e(TAG, "ArUpdateDataWithLocationTask readTextFile error: " + ex.getMessage());
        }

        return "";
    }

    //decodes image and scales it to reduce memory consumption
    public static Bitmap decodeScaledFile(File f, int maxSize) {
        try {
            //decode image size
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeStream(new FileInputStream(f), null, o);

            int reqWidth = o.outWidth;
            int reqHeight = o.outHeight;

            if ((reqWidth > reqHeight) && (reqWidth > maxSize)) {
                reqHeight = (reqHeight * maxSize) / reqWidth;
                reqWidth = maxSize;
            } else if ((reqHeight >= reqWidth) && (reqHeight > maxSize)) {
                reqWidth = (reqWidth * maxSize) / reqHeight;
                reqHeight = maxSize;
            }

            //decode with inSampleSize
            BitmapFactory.Options o2 = new BitmapFactory.Options();
            o2.inSampleSize = calculateInSampleSize(o, reqWidth, reqHeight);
            return BitmapFactory.decodeStream(new FileInputStream(f), null, o2);
        } catch (FileNotFoundException ignored) {
        } catch (OutOfMemoryError e) {
//	        Log.e(Metrics.LOG_TAG, "Error on decodeFile OutOfMemoryError", e);
        }
        return null;
    }

    private static int calculateInSampleSize(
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


//	//decodes image and scales it to reduce memory consumption
//	public static Bitmap getScaledBitmap2(String path, int newSize) {
//		try
//		{
//		    File image = new File(path);
//	
//		    BitmapFactory.Options options = new BitmapFactory.Options();
//		    options.inJustDecodeBounds = true;
//		    options.inInputShareable = true;
//		    options.inPurgeable = true;
//	
//		    BitmapFactory.decodeFile(image.getPath(), options);
//		    if ((options.outWidth == -1) || (options.outHeight == -1))
//		        return null;
//	
//		    int originalSize = (options.outHeight > options.outWidth) ? options.outHeight
//		            : options.outWidth;
//	
//		    BitmapFactory.Options opts = new BitmapFactory.Options();
//		    opts.inSampleSize = originalSize / newSize;
//	
//		    Bitmap scaledBitmap = BitmapFactory.decodeFile(image.getPath(), opts);
//	
//		    return scaledBitmap;     
//		}
//		catch (OutOfMemoryError e) {
////	        Log.e(Metrics.LOG_TAG, "Error on PointOfInterestMgr(Resources res) OutOfMemoryError", e);
//  	    }
//   	    catch (Exception ex)
//   	    {
//   		  //Log.e(TAG, "Error on PointOfInterestMgr(Resources res), err: " + ex.getMessage());
//   	    }
//		
//		return null;
//	}

    public static String getRealPathFromURI(final Context context, final Uri uri) {

        // DocumentProvider
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
            if (DocumentsContract.isDocumentUri(context, uri)) {
                // ExternalStorageProvider
                if (isExternalStorageDocument(uri)) {
                    final String docId = DocumentsContract.getDocumentId(uri);
                    final String[] split = docId.split(":");
                    final String type = split[0];

                    if ("primary".equalsIgnoreCase(type)) {
                        return Environment.getExternalStorageDirectory() + "/" + split[1];
                    }
                }
                // DownloadsProvider
                else if (isDownloadsDocument(uri)) {

                    final String id = DocumentsContract.getDocumentId(uri);
                    final Uri contentUri = ContentUris.withAppendedId(Uri.parse("content://downloads/public_downloads"), Long.valueOf(id));

                    return getDataColumn(context, contentUri, null, null);
                }
                // MediaProvider
                else if (isMediaDocument(uri)) {
                    final String docId = DocumentsContract.getDocumentId(uri);
                    final String[] split = docId.split(":");
                    final String type = split[0];

                    Uri contentUri = null;
                    if ("image".equals(type)) {
                        contentUri = MediaStore.Images.Media.EXTERNAL_CONTENT_URI;
                    } else if ("video".equals(type)) {
                        contentUri = MediaStore.Video.Media.EXTERNAL_CONTENT_URI;
                    } else if ("audio".equals(type)) {
                        contentUri = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI;
                    }

                    final String selection = "_id=?";
                    final String[] selectionArgs = new String[] {
                            split[1]
                    };

                    return getDataColumn(context, contentUri, selection, selectionArgs);
                }
            }
            // MediaStore (and general)
            else if ("content".equalsIgnoreCase(uri.getScheme())) {
                return getDataColumn(context, uri, null, null);
            }
            // File
            else if ("file".equalsIgnoreCase(uri.getScheme())) {
                return uri.getPath();
            }
        }
        else
        {
            // MediaStore (and general)
            if ("content".equalsIgnoreCase(uri.getScheme())) {
                return getDataColumn(context, uri, null, null);
            }
            // File
            else if ("file".equalsIgnoreCase(uri.getScheme())) {
                return uri.getPath();
            }
        }

        return null;
    }

    public static String getDataColumn(Context context, Uri uri, String selection,
                                       String[] selectionArgs) {

        Cursor cursor = null;
        final String column = "_data";
        final String[] projection = {
                column
        };

        try {
            cursor = context.getContentResolver().query(uri, projection, selection, selectionArgs,
                    null);
            if (cursor != null && cursor.moveToFirst()) {
                final int column_index = cursor.getColumnIndexOrThrow(column);
                return cursor.getString(column_index);
            }
        } finally {
            if (cursor != null)
                cursor.close();
        }
        return null;
    }

    public static boolean isExternalStorageDocument(Uri uri) {
        return "com.android.externalstorage.documents".equals(uri.getAuthority());
    }

    public static boolean isDownloadsDocument(Uri uri) {
        return "com.android.providers.downloads.documents".equals(uri.getAuthority());
    }

    public static boolean isMediaDocument(Uri uri) {
        return "com.android.providers.media.documents".equals(uri.getAuthority());
    }

    public static long getDirSize(File dir) {

        if (dir.exists()) {
            long result = 0;

            if (dir.isDirectory()) {
                for (File file : dir.listFiles()) {
                    // Recursive call if it's a directory
                    if (file.isDirectory()) {
                        result += getDirSize(file);
                    } else {
                        // Sum the file size in bytes
                        result += file.length();
                    }
                }
            } else
                result += dir.length();

            return result; // return the file size
        }

        return 0;
    }

    public static void removeAllDir(File dir) {
        if (dir.exists()) {
            if (dir.isDirectory()) {
                for (File file : dir.listFiles()) {
                    // Recursive call if it's a directory
                    if (file.isDirectory()) {
                        removeAllDir(file);
                    } else {
                        file.delete();
                    }
                }
            }

            dir.delete();
        }
    }

    public static  String unZip(byte[] zippedData)
    {
        try {
            // Decompress the bytes
            java.io.ByteArrayInputStream bytein = new java.io.ByteArrayInputStream(zippedData);
            java.util.zip.GZIPInputStream gzin = new java.util.zip.GZIPInputStream(bytein);
            java.io.ByteArrayOutputStream byteout = new java.io.ByteArrayOutputStream();

            int res = 0;
            byte buf[] = new byte[1024];
            while (res >= 0) {
                res = gzin.read(buf, 0, buf.length);
                if (res > 0) {
                    byteout.write(buf, 0, res);
                }
            }
            byte uncompressed[] = byteout.toByteArray();

            // Decode the bytes into a String
            String outputString = new String(uncompressed, 0, uncompressed.length, "UTF-8");
            return outputString;

        } catch (IOException ex) {
            Log.e("unZip failed IOException: ", ex);
        } catch (Exception ex) {
            Log.e("unZip failed: ", ex);
        }

        return "";
    }
}

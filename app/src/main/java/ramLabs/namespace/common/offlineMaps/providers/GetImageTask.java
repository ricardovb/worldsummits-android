package ramLabs.namespace.common.offlineMaps.providers;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.AsyncTask;
import android.os.Handler;
import android.os.Message;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Calendar;

import ramLabs.namespace.common.util.Log;

class GetImageTask extends AsyncTask<Void, Void, Bitmap> {

    static Bitmap DownloadedBitmap;
    static long LastDownloadMilis = 0;

    private final static long WaitTimeMilis = 250; //750;

    private static long taskCount = 0;

    private final String _requestUrl;
    private final IBaseMapProviderRequest _request;
    private final Handler _mHandler;

    private static final String RequestAccept = "*/*";

    GetImageTask(String requestUrl, IBaseMapProviderRequest request, Handler mHandler) {
        super();
        _requestUrl = requestUrl;
        _request = request;
        _mHandler = mHandler;

        DownloadedBitmap = null;

        taskCount++;

        //Log.i("GetImageTask taskCount: " + taskCount);
    }

    @Override
    protected Bitmap doInBackground(Void... params) {
        try {

            Thread.currentThread().setName("GetImageTask");

            if (LastDownloadMilis + WaitTimeMilis > Calendar.getInstance().getTimeInMillis()) {
                Thread.sleep(WaitTimeMilis - (Calendar.getInstance().getTimeInMillis() - LastDownloadMilis));
            }

            Bitmap image = downloadImage(_requestUrl, _request);

            if (image != null) {
                //Log.i("GetImageTask image downloaded... ");
                return image;
            } else
                Log.i("GetImageTask.doInBackground, NO IMAGE DOWNLOADED!!!");

        } catch (Exception ex) {
            Log.e("Error on GetImageTask.doInBackground, err: ", ex);
        }

        return null;
    }

    @Override
    protected void onPostExecute(Bitmap image) {
        try {

            taskCount--;

            if (image == null) {
                SendMessage(-1);
                return;
            }

            System.gc();

            DownloadedBitmap = image;

            LastDownloadMilis = Calendar.getInstance().getTimeInMillis();

            SendMessage(0);

        } catch (Exception ex) {
            Log.e("Error on GetImageTask.onPostExecute, err: ", ex);
            SendMessage(-1);
        }
    }

    private Bitmap downloadImage(String requestUrl, IBaseMapProviderRequest request) {
        Bitmap image;

        try {

            URL imageUrl = new URL(requestUrl);

            //Log.i("GetImageTask downloadImage: " + imageUrl);

            HttpURLConnection conn = (HttpURLConnection) imageUrl.openConnection();
            conn.setRequestProperty("User-Agent", request.getUserAgent());
            conn.setRequestProperty("Accept", RequestAccept);
            conn.setRequestProperty("Referer", request.getReferer());
            conn.connect();

            image = BitmapFactory.decodeStream(conn.getInputStream());

        } catch (IOException ex) {
            Log.e("GetImageTask.doInBackground downloadImage IOException error ...", ex);
            image = null;
        } catch (OutOfMemoryError ex) {
            Log.e("GetImageTask.doInBackground downloadImage OutOfMemoryError error ... ");
            image = null;
        } catch (Exception ex) {
            Log.e("GetImageTask.doInBackground downloadImage error: ", ex);
            image = null;
        }

        return image;
    }

    private void SendMessage(int val) {
        if (_mHandler != null) {
            Message msg = Message.obtain();
            msg.what = val;
            msg.obj = _request.getKey();
            msg.setTarget(_mHandler);
            msg.sendToTarget();
        }
    }
}
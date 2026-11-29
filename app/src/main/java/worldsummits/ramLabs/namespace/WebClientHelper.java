package worldsummits.ramLabs.namespace;

import android.content.Context;
import android.graphics.Bitmap;
import android.os.Handler;
import android.text.format.DateUtils;
import android.view.View;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import java.io.File;
import java.util.Date;

//import android.util.Log;

class WebClientHelper extends WebViewClient {

    private static int tries = 0;
    public static String retryUrl = "";
    private static String currentUrl = "";
    private static String backUrl = "";
    private static Handler _handler;
    private static boolean withoutErrors = true;
    private static boolean IsOnHeader = false;

    public WebClientHelper(Handler handler, boolean isOnHEader) {
        _handler = handler;
        tries = 0;
        retryUrl = "";
        currentUrl = "";
        backUrl = "";
        withoutErrors = true;
        IsOnHeader = isOnHEader;
    }

    @Override
    public boolean shouldOverrideUrlLoading(WebView view, String url) {
        if (!url.toLowerCase().contains(Consts.FROMAPP_PARAM.toLowerCase())) {
            if (!url.contains("?"))
                url = url + "?" + Consts.FROMAPP_PARAM;
            else
                url = url + "&" + Consts.FROMAPP_PARAM;
        }

        if (IsOnHeader && (!url.toLowerCase().contains(Consts.FROMHEADER_PARAM.toLowerCase()))) {
            if (!url.contains("?"))
                url = url + "?" + Consts.FROMHEADER_PARAM;
            else
                url = url + "&" + Consts.FROMHEADER_PARAM;
        }

        view.loadUrl(url);
        view.loadUrl("javascript:onWorldSummitsAppDetected()");
        return true;
    }

    @Override
    public void onPageStarted(WebView view, String url, Bitmap favicon) {
//    	Log.e(Consts.LOG_TAG, "WebView onPageStarted url: " + url);

        retryUrl = url;
        withoutErrors = true;

        if (_handler != null)
            _handler.sendEmptyMessage(-1);
    }

    public void onPageFinished(WebView view, String url) {

//    	Log.i(Consts.LOG_TAG, "WebView onPageFinished url: " + url);

        if (!currentUrl.equals(url)) {
            backUrl = currentUrl;
            currentUrl = url;
        }

        if (withoutErrors) {
            WebClientHelper.tries = 0;
            view.loadUrl("javascript:onWorldSummitsAppDetected()");
            if (_handler != null)
                _handler.sendEmptyMessage(0);
        } else
            view.setVisibility(View.GONE);
    }

    public void onReceivedError(WebView view, int errorCode, String description, String failingUrl) {

//    	Log.e(Consts.LOG_TAG, "WebView onReceivedError errorCode: " + errorCode + ", description: " + description + ", failingUrl: " + failingUrl + " , tries: " + WebClientHelper.tries);

        withoutErrors = false;

        if (WebClientHelper.tries < 2) {
            if (_handler != null)
                _handler.sendEmptyMessage(-2);

            WebClientHelper.tries++;
            view.loadUrl(failingUrl);
        } else {
            if (_handler != null)
                _handler.sendEmptyMessage(-3);
        }
    }

    public static boolean canGoBack() {
        return !((backUrl.toLowerCase().contains("login.aspx"))
                || (backUrl.toLowerCase().contains("register.aspx"))
                || (backUrl.toLowerCase().contains("loginsplitted.aspx"))
                || (backUrl.toLowerCase().contains("newroute.aspx"))
                || (backUrl.toLowerCase().contains("myaccount.aspx")));
    }

    //helper method for clearCache() , recursive
    //returns number of deleted files
    private static int clearCacheFolder(final File dir, final int numDays) {

        int deletedFiles = 0;
        if (dir != null && dir.isDirectory()) {
            try {
                for (File child : dir.listFiles()) {

                    //first delete subdirectories recursively
                    if (child.isDirectory()) {
                        deletedFiles += clearCacheFolder(child, numDays);
                    }

                    //then delete the files and subdirectories in this dir
                    //only empty directories can be deleted, so subdirs have been done first
                    if (child.lastModified() < new Date().getTime() - numDays * DateUtils.DAY_IN_MILLIS) {
                        if (child.delete()) {
                            deletedFiles++;
                        }
                    }
                }
            } catch (Exception e) {
                //Log.e(TAG, String.format("Failed to clean the cache, error %s", e.getMessage()));
            }
        }
        return deletedFiles;
    }

    /*
     * Delete the files older than numDays days from the application cache
     * 0 means all files.
     */
    public static void clearCache(final Context context, final int numDays) {
        //Log.i(TAG, String.format("Starting cache prune, deleting files older than %d days", numDays));
        clearCacheFolder(context.getCacheDir(), numDays);
        //Log.i(TAG, String.format("Cache pruning completed, %d files deleted", numDeletedFiles));
    }
}
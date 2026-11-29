package worldsummits.ramLabs.namespace;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.AlertDialog.Builder;
import android.app.Dialog;
import android.app.ProgressDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.location.Location;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Message;
import android.provider.MediaStore;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.View.OnClickListener;
import android.view.ViewGroup;
import android.view.ViewGroup.LayoutParams;
import android.webkit.ConsoleMessage;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebView;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.lang.ref.WeakReference;

import ramLabs.namespace.common.camera.ScreenShooter;
import ramLabs.namespace.common.engines.AscendedPoisManager;
import ramLabs.namespace.common.engines.GpsEngine;
import ramLabs.namespace.common.engines.RouteManager;
import ramLabs.namespace.common.engines.WorldSummitsAPI;
import ramLabs.namespace.common.helpers.InternetConnectionHelper;
import ramLabs.namespace.common.util.FileTools;
import ramLabs.namespace.common.util.LocationTools;
import ramLabs.namespace.common.util.Log;
import ramLabs.namespace.common.util.Metrics;
import ramLabs.namespace.common.util.ResourcesTool;
import ramLabs.namespace.common.util.UITools;
import worldsummits.ramLabs.namespace.mvp.views.activities.BaseActivity;

public abstract class WebActivity extends BaseActivity {

    private static final int PHOTO_ACTIVITY = 1;
    private static final int GALLERY_ACTIVITY = 2;

    static boolean WaitingForActivity = false;
    static boolean FromAppGoBackEnabled = false;
    private static boolean locationJustSendeded = false;

    boolean WebViewEmbbebedOnHeader = false;
    boolean AvoidResumeAndStop = false;
    private boolean HasPendingUpload = false;
    boolean IsUploading = false;
    boolean FinishOnLogin = false;

    private FrameLayout webViewPlaceholder;
    WebView webView;
    private ProgressBar progressBar;
    private WebClientHandler handler;

    private Uri lastImageUri;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (!WebViewEmbbebedOnHeader)
            setContentView(R.layout.web_framelayout);
    }

    @SuppressLint("AddJavascriptInterface")
    void initUI() {
        try {
            // Retrieve UI elements
            webViewPlaceholder = ((FrameLayout) findViewById(R.id.webViewPlaceholder));

            // Initialize the WebView if necessary
            if (webView == null) {
                FromAppGoBackEnabled = false;

                // Create the webview
                webView = new WebView(this);
                webView.setLayoutParams(new ViewGroup.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
                webView.getSettings().setSupportZoom(!WebViewEmbbebedOnHeader);
                webView.getSettings().setBuiltInZoomControls(!WebViewEmbbebedOnHeader);
                if (!WebViewEmbbebedOnHeader) {
                    webView.setScrollBarStyle(WebView.SCROLLBARS_OUTSIDE_OVERLAY);
                    webView.setScrollbarFadingEnabled(true);
                } else {
                    webView.setVerticalScrollBarEnabled(false);
                    webView.setHorizontalScrollBarEnabled(false);
                }
                webView.getSettings().setLoadsImagesAutomatically(true);

                // Load the URLs inside the WebView, not in the external web browser
                webView.getSettings().setJavaScriptEnabled(true);
                //webView.getSettings().setJavaScriptCanOpenWindowsAutomatically(true);

                handler = new WebClientHandler(this);
                webView.setWebViewClient(new WebClientHelper(handler, WebViewEmbbebedOnHeader));

                webView.setOnTouchListener(new View.OnTouchListener() {
                    public boolean onTouch(View v, MotionEvent event) {
                        switch (event.getAction()) {
                            case MotionEvent.ACTION_DOWN:
                            case MotionEvent.ACTION_UP:
                                if (!v.hasFocus()) {
                                    v.requestFocus();
                                }
                                break;
                        }
                        return false;
                    }
                });

                final JavaScriptInterface myJavaScriptInterface = new JavaScriptInterface(this);
                webView.addJavascriptInterface(myJavaScriptInterface, "AndroidFunction");

                progressBar = (ProgressBar) findViewById(R.id.webprogressbar);
                if (progressBar != null) {
                    webView.setWebChromeClient(new WebChromeClient() {
                        @Override
                        public void onProgressChanged(WebView view, int progress) {
                            try {
                                if (progressBar != null) {
                                    if (progress == 100) {
                                        progressBar.setVisibility(View.GONE);
                                        WebActivity.this.setProgress(10000);
                                    } else {
                                        progressBar.setProgress(0);

                                        if (!WebViewEmbbebedOnHeader)
                                            progressBar.setVisibility(View.VISIBLE);

                                        progressBar.incrementProgressBy(progress);

                                        WebActivity.this.setProgress(progress * 100);
                                    }
                                }
                            } catch (Exception ex) {
//		        			  	   Log.e(Consts.LOG_TAG, "Error on onProgressChanged, err: " + ex.getMessage());
                            }
                        }

                        @Override
                        public void onConsoleMessage(String message, int lineNumber, String sourceID) {
//			            	  	Log.e(Consts.LOG_TAG, "Console Message: " + message + " -- From line " + lineNumber + " of " + sourceID);
                            AnalizeMessage(message);
                            super.onConsoleMessage(message, lineNumber, sourceID);
                        }

                        @Override
                        public boolean onConsoleMessage(ConsoleMessage cm) {
//				    	    	Log.e(Consts.LOG_TAG, "Console Message: " + cm.message() + " -- From line " + cm.lineNumber() + " of " + cm.sourceId());
                            AnalizeMessage(cm.message());
                            return true;
                        }

                        private void AnalizeMessage(String message) {
                            if (message.startsWith("Uncaught ReferenceError:")) {
                                if (!message.contains("onWorldSummitsAppDetected")) {
                                    if (handler != null)
                                        handler.sendEmptyMessage(-4);
                                }
                            } else if (message.startsWith("Uncaught NetworkError:")) {
                                if (handler != null)
                                    handler.sendEmptyMessage(-4);
                            } else if (message.contains("Web creation error")) {
                                if (handler != null)
                                    handler.sendEmptyMessage(-4);
                            }
                        }
                    });
                }

                loadUrl();
            }

            // Attach the WebView to its placeholder
            if (webViewPlaceholder != null)
                webViewPlaceholder.addView(webView);
        } catch (Exception ex) {
//		 Log.e(Consts.LOG_TAG, "Error on InitUI(), err: " + ex.getMessage());
        }
    }

    @Override
    public void onResume() {
        super.onResume();

        if (AvoidResumeAndStop)
            return;

        try {
//	   		Log.i(Consts.LOG_TAG, "onResume() called...");

            if (!InternetConnectionHelper.isConnectedToInternet(this)) {
                PageCantLoad();
            } else {
                initUI();
                if (webView != null)
                    webView.onResume();
            }
        } catch (Exception ex) {
//			  Log.e(Consts.LOG_TAG, "Error on onResume, err: " + ex.getMessage());
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        try {
            if (webView != null) {
                Class.forName("android.webkit.WebView").getMethod("onPause", (Class[]) null).invoke(webView, (Object[]) null);
                webView = null;
            }
        } catch (Exception ex) {
//				  Log.e(Consts.LOG_TAG, "Error on onResume, err: " + ex.getMessage());
        }
    }

    @Override
    protected void onStop() {
        super.onStop();

        if (AvoidResumeAndStop)
            return;

        if (webViewPlaceholder != null)
            webViewPlaceholder.removeAllViews();

        if (webView != null) {
            webView.destroy();
            webView = null;
        }

        System.gc();
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        try {
            if (webView != null) {
                // Remove the WebView from the old placeholder
                webViewPlaceholder.removeView(webView);
            }

            super.onConfigurationChanged(newConfig);

            // Load the layout resource for the new configuration
            setContentView(R.layout.web_framelayout);

            // Reinitialize the UI
            initUI();
        } catch (Exception ex) {
//			  Log.e(Consts.LOG_TAG, "Error on onConfigurationChanged, err: " + ex.getMessage());
            finish();
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        try {
            super.onSaveInstanceState(outState);

            // Save the state of the WebView
            if (webView != null)
                webView.saveState(outState);
        } catch (Exception ex) {
//			  Log.e(Consts.LOG_TAG, "Error on onSaveInstanceState, err: " + ex.getMessage());
            finish();
        }
    }

    @Override
    protected void onRestoreInstanceState(Bundle savedInstanceState) {
        try {
            super.onRestoreInstanceState(savedInstanceState);

            // Restore the state of the WebView
            if (webView != null)
                webView.restoreState(savedInstanceState);
        } catch (Exception ex) {
//			  Log.e(Consts.LOG_TAG, "Error on onRestoreInstanceState, err: " + ex.getMessage());
            finish();
        }
    }

    long lastGoBackMilis = 0;

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (event.getAction() == KeyEvent.ACTION_DOWN) {
            switch (keyCode) {
                case KeyEvent.KEYCODE_BACK: {
                    if (lastGoBackMilis + 1000 > System.currentTimeMillis()) {
                        finish();
                        return true;
                    }

                    lastGoBackMilis = System.currentTimeMillis();

                    if (!IsUploading) {
                        if (webView != null) {
                            if (!FromAppGoBackEnabled || (!SendGoBackToWebView())) {
                                if (webView.canGoBack()) {
                                    if (WebClientHelper.canGoBack()) {
                                        //	            				Log.i(Consts.LOG_TAG, "webView.goBack();");
                                        GoBackOrClose();
                                        return true;
                                    }
                                }
                            } else
                                return true;
                        }

                        //	            	Log.i(Consts.LOG_TAG, "webView.finish();");
                        finish();
                    } else {
                        ReallyGoBack();
                    }

                    return true;
                }
            }

        }
        return super.onKeyDown(keyCode, event);
    }

    static class WebClientHandler extends Handler {
        private final WeakReference<WebActivity> mThis;

        WebClientHandler(WebActivity _this) {
            mThis = new WeakReference<>(_this);
        }

        @Override
        public void handleMessage(Message msg) {
            WebActivity _this = mThis.get();
            if (_this != null) {
                if (msg.what == -1) {
                    //Page started from WebClientHelper
                    _this.PageStarted();
                } else if (msg.what == -2) {
                    //Page error from WebClientHelper
                    _this.PageError();
                } else if (msg.what == -3) {
                    //Page cant load from WebClientHelper
                    _this.PageCantLoad();
                } else if (msg.what == -4) {
                    //Page cant load from WebClientHelper
                    _this.ReloadPage();
                } else if (msg.what == 0) {
                    //Page loaded from WebClientHelper
                    _this.onPageLoaded();
                }
            }
        }
    }

    private void ReloadPage() {
//		Log.e(Consts.LOG_TAG, "ReloadPage: " + WebClientHelper.retryUrl);

        PageError();

        if (webView != null)
            webView.loadUrl(WebClientHelper.retryUrl);
    }

    private void PageError() {
        if (!WebViewEmbbebedOnHeader) {
            Toast.makeText(this, getString(R.string.app_connectionerror), Toast.LENGTH_LONG).show();
        }
    }

    void PageCantLoad() {
        HideProgress();

        if (!WebViewEmbbebedOnHeader) {
            AlertDialog alertDialog = new AlertDialog.Builder(this).create();

            // Setting Dialog Title
            alertDialog.setTitle(getString(R.string.app_name));

            // Setting Dialog Message
            alertDialog.setMessage(getString(R.string.internet_connectionerror));

            // Setting alert dialog icon
            alertDialog.setIcon(R.drawable.icon);

            // Setting OK Button
            alertDialog.setButton(getString(R.string.back), new DialogInterface.OnClickListener() {
                public void onClick(DialogInterface dialog, int which) {
                    UITools.DismissDialog(dialog);
                    ConnectionErrorClicked();
                }
            });

            alertDialog.setOnKeyListener(new Dialog.OnKeyListener() {
                public boolean onKey(DialogInterface arg0, int keyCode,
                                     KeyEvent event) {
                    if (keyCode == KeyEvent.KEYCODE_BACK) {
                        UITools.DismissDialog(arg0);
                        ConnectionErrorClicked();
                    }
                    return true;
                }
            });

            // Showing Alert Message
            alertDialog.show();
        }
    }

    boolean SendGoBackToWebView() {
        if (webView != null) {
            webView.loadUrl("javascript:OnAppGoBackPressed()");
            return true;
        }

        return false;
    }

    private void GoBack(final boolean finishIfNotAvaliable) {
        if (webView != null) {
            webView.post(new Runnable() {
                @Override
                public void run() {
                    if (webView.canGoBack()) {
                        if (WebClientHelper.canGoBack()) {
//	            	Log.i(Consts.LOG_TAG, "webView.goBack();");
                            webView.goBack();
                        }
                    } else if (finishIfNotAvaliable)
                        finish();
                }
            });
        } else {
            finish();
        }
    }

    void GoBackOrClose() {
        // Show a confirmation dialog
        Builder confirmationDialogBuilder = new AlertDialog.Builder(this);
        confirmationDialogBuilder.setMessage(R.string.app_main_close_desc);
        confirmationDialogBuilder.setCancelable(true);

        confirmationDialogBuilder.setNegativeButton(R.string.back, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface dialog, int which) {
                GoBack(false);
            }
        });

        confirmationDialogBuilder.setPositiveButton(getString(R.string.app_main_close_title).replace("WorldSummits: ", ""), new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface dialog, int which) {
                finish();
            }
        });
        confirmationDialogBuilder.create().show();
    }

    void ReallyGoBack() {
        // Show a confirmation dialog
        Builder confirmationDialogBuilder = new AlertDialog.Builder(this);
        confirmationDialogBuilder.setMessage(R.string.app_main_close_desc);
        confirmationDialogBuilder.setCancelable(false);
        confirmationDialogBuilder.setNegativeButton(android.R.string.no, null);
        confirmationDialogBuilder.setPositiveButton(android.R.string.yes, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface dialog, int which) {
                finish();
            }
        });
        confirmationDialogBuilder.create().show();
    }

    void ConnectionErrorClicked() //Overrided from implemented activities, find references will fail.
    {
        finish();
    }

    private void PageStarted() {
        if (!WebViewEmbbebedOnHeader) {
            if (webView != null)
                webView.setVisibility(View.GONE);
            PublishResults(getString(R.string.expansions_activity_pleasewait));
        }
    }

    void onPageLoaded() {
        try {
            if (!WebViewEmbbebedOnHeader) {
                if (webView != null) {
                    webView.setVisibility(View.VISIBLE);

                    if (presenter != null) {
                        presenter.sendGAEvent("onPageLoaded", webView.getUrl());
                    }
                }

                HideProgress();
            }
        }
        catch (Exception ex)
        {
            Log.e("onPageLoaded",ex);
        }
    }

    private ProgressDialog m_ProgressDialog = null;

    private void PublishResults(String msg) {
        try {
            if ((m_ProgressDialog == null) && (!this.isFinishing())) {
                m_ProgressDialog = new ProgressDialog(this);
                m_ProgressDialog.setCancelable(false);
                m_ProgressDialog.setCanceledOnTouchOutside(false);

                m_ProgressDialog.setTitle(getString(R.string.app_main_msg_preparing_view));
                m_ProgressDialog.setMessage(getString(R.string.expansions_activity_pleasewait));

                m_ProgressDialog.setButton(ProgressDialog.BUTTON_NEUTRAL,
                        getString(android.R.string.cancel), (DialogInterface.OnClickListener) null);

                m_ProgressDialog.show();

                Button dialogButton = m_ProgressDialog.getButton(DialogInterface.BUTTON_NEUTRAL);

                dialogButton.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View dialog) {
                        if (webView != null) {
                            webView.clearCache(true);
                            webView.clearHistory();
                        }

                        UITools.DismissDialog(m_ProgressDialog);
                        finish();
                    }
                });
            }

            if (m_ProgressDialog != null) {
                m_ProgressDialog.setMessage(msg);
            }
        } catch (Exception e) {
            //Log.e(Consts.LOG_TAG, "PublishResults..", e);
        }
    }

    private void HideProgress() {
        UITools.DismissDialog(m_ProgressDialog);
    }

    public class JavaScriptInterface {
        final Context mContext;

        JavaScriptInterface(Context c) {
            mContext = c;
        }

        @JavascriptInterface
        public void onTicketFound(String ticket) {
            WorldSummitsAPI wsApi = WorldSummitsAPI.GetInstance();

            wsApi.SetTicket(ticket);

            if (FinishOnLogin) {
                if (wsApi.IsLogged())
                    finish();
            }

            if (HasPendingUpload) {
                webView.postDelayed(() -> webView.loadUrl("javascript:UploadProfileImageFromApp('" + lastImageUri.getPath() + "')"), 750);
                IsUploading = true;
            }

            HasPendingUpload = false;
        }

        @JavascriptInterface
        public void onTicketFoundForceRefresh(String ticket) {
            WorldSummitsAPI wsApi = WorldSummitsAPI.GetInstance();

            wsApi.RefreshTicket(ticket);

            if (FinishOnLogin) {
                if (wsApi.IsLogged())
                    finish();
            }
        }

        @JavascriptInterface
        public void ForceTicketRefresh(String ticket) {
            WorldSummitsAPI wsApi = WorldSummitsAPI.GetInstance();
            wsApi.RefreshTicket(ticket);
        }

        @JavascriptInterface
        public String GetTicket() {
            return WorldSummitsAPI.GetInstance().Ticket;
        }

        @JavascriptInterface
        public void onPasswordFound(String password) {
            WorldSummitsAPI.GetInstance().SetPassword(password);
        }

        @JavascriptInterface
        public String GetPassword() {
            return WorldSummitsAPI.GetInstance().Password;
        }

        @JavascriptInterface
        public void SetAscentAsRegistered(String ascentId) {
            AscendedPoisManager.GetInstance().RemovePendingAscent(ascentId);
        }

        @JavascriptInterface
        public String GetDownloadedRouteIdsFromApp() {
            return RouteManager.GetInstance().GetRouteIds();
        }

        @JavascriptInterface
        public void DownloadRoute(String jsonRoute) {

            if (RouteManager.GetInstance().SaveRoute(jsonRoute)) {
                Toast toast = Toast.makeText(mContext, getString(R.string.app_route_downloaded), Toast.LENGTH_LONG);
                toast.show();
            } else {
                Toast toast = Toast.makeText(mContext, getString(R.string.app_route_download_error), Toast.LENGTH_LONG);
                toast.show();
            }
        }

        @JavascriptInterface
        public void ShowFileChooser() {
            UploadContentDialog();
        }

        @JavascriptInterface
        public void ShowDirections(String currentLattitude, String currentLongitude, String targetLat, String targetLng) {
            ShowDirectionsIntent(currentLattitude, currentLongitude, targetLat, targetLng);
        }

        @JavascriptInterface
        public String GetImageBytes(String imagePath) {
            return FileTools.getImageBytes(imagePath);
        }

        @JavascriptInterface
        public void UploadImageFinish() {
            IsUploading = false;
        }

        @JavascriptInterface
        public String GetDeviceInfo() {
            try {
                //VERSION NEED TO BE SENDED ALLWAYS, IF LOCATION SENDED THEN IS STORED ON SERVER (avoid repeats)
                PackageInfo manager = getPackageManager().getPackageInfo(getPackageName(), 0);
                String res = "{\"Location\":null,\"Version\":\"" + manager.versionName + "\"}";

                if (!locationJustSendeded) {
                    Location loc = GpsEngine.GetLastLocation(WebActivity.this);
                    res = "{\"Location\":" + LocationTools.LocationToJson(loc) + ",\"Version\":\"" + manager.versionName + "\",\"W\":\"" + WebActivity.this.getResources().getDisplayMetrics().widthPixels + "\",\"H\":\"" + WebActivity.this.getResources().getDisplayMetrics().heightPixels + "\"}";

                    locationJustSendeded = true;
                }

                return res;

            } catch (Exception ignored) {
            }

            return "";
        }

        @JavascriptInterface
        public void FromAppGoBack() {
            GoBack(true);
        }

        @JavascriptInterface
        public void FromAppGoBackEnabled() {
            FromAppGoBackEnabled = true;
        }

        @JavascriptInterface
        public void ShareUrlOnApp(String url) {
            ShowShareUrl(url);
        }

        @JavascriptInterface
        public void LaunchUrlActivity(String url) {
            WebActivity.this.LaunchUrlActivity(url);
        }

        @JavascriptInterface
        public void LaunchExpansionsActivity() {
            WebActivity.this.showExpansions();
        }

        @JavascriptInterface
        public void LaunchProfileActivity(String showNotifications) {
            WebActivity.this.ShowProfile(showNotifications.toLowerCase().equals("true"));
        }

        //Header webView Methods
        @JavascriptInterface
        public boolean IsOnHeader() {
            return WebActivity.this.WebViewEmbbebedOnHeader;
        }

        @JavascriptInterface
        public boolean IsHeaderVisible() {
            return WebActivity.this.isHeaderVisible();
        }

        @JavascriptInterface
        public void ShowHeader() {
            WebActivity.this.showHeader();
        }

        @JavascriptInterface
        public void HideHeader() {
            WebActivity.this.hideHeader();
        }

        @JavascriptInterface
        public void SetHeaderHeight(int height) {
            WebActivity.this.setHeaderHeight((int) (height * Metrics.Density));
        }

        @JavascriptInterface
        public int GetHeaderHeight() {
            return WebActivity.this.getHeaderHeight();
        }

        @JavascriptInterface
        public void SetHeaderTop(int top) {
            WebActivity.this.setHeaderTop((int) (top * Metrics.Density));
        }

        @JavascriptInterface
        public int GetHeaderTop() {
            return WebActivity.this.getHeaderTop();
        }

        @JavascriptInterface
        public void ShowHeaderCloseBtn() {
            WebActivity.this.showHeaderCloseBtn();
        }

        @JavascriptInterface
        public void HideHeaderCloseBtn() {
            WebActivity.this.hideHeaderCloseBtn();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        try {

            HasPendingUpload = false;

            if (requestCode == PHOTO_ACTIVITY) {
                if (resultCode == Activity.RESULT_OK) {
                    int tries = 0;
                    while (tries < 2) {
                        try {
                            File file = new File(lastImageUri.getPath());

                            if (file.exists()) {
                                Bitmap capBmp = FileTools.decodeScaledFile(file, Metrics.MaxImagePixels);
                                if (capBmp != null) {
                                    Bitmap rotatedBmp = ScreenShooter.rotateBitmap(lastImageUri.getPath(), capBmp);

                                    if (rotatedBmp == null)
                                        rotatedBmp = capBmp;

                                    FileOutputStream fos = new FileOutputStream(file);

                                    if (fos != null) {
                                        rotatedBmp.compress(Bitmap.CompressFormat.JPEG, 90, fos);
                                        fos.close();

                                        Toast.makeText(this, getString(R.string.tracker_phototaken), Toast.LENGTH_LONG).show();
                                        sendBroadcast(new Intent(Intent.ACTION_MEDIA_SCANNER_SCAN_FILE, lastImageUri));

                                        HasPendingUpload = true;
                                        tries = 3;

                                        rotatedBmp.recycle();
                                        capBmp.recycle();

                                        return;
                                    }
                                }
                            } else
                                return;
                        } catch (OutOfMemoryError e) {
//			    	            Log.e(Consts.LOG_TAG, "Error on onActivityResult: Error... OutOfMemoryError", e);
                        } catch (Exception ex) {
                            return;
//		        		    	Log.e(Consts.LOG_TAG, "Error on onActivityResult,  " + ex.getMessage());
                        }

                        tries++;
                        System.gc();
                    }
                } else {
                    File file = new File(lastImageUri.getPath());
                    if (file.exists())
                        file.delete();
                }
            } else if (requestCode == GALLERY_ACTIVITY) {
                File file = new File(FileTools.getRealPathFromURI(this, data.getData()));
                if (file.exists()) {
                    lastImageUri = Uri.fromFile(file);
                    HasPendingUpload = true;
                    Toast.makeText(this, getString(R.string.tracker_phototaken), Toast.LENGTH_LONG).show();
                }
            }
        } catch (OutOfMemoryError e) {
//	              Log.e(Consts.LOG_TAG, "Error on onActivityResult: Error... OutOfMemoryError", e);
        } catch (Exception ex) {
//		    	Log.e(Consts.LOG_TAG, "Error on onActivityResult,  " + ex.getMessage());
        }
    }

    private void UploadContentDialog() {
        final Dialog dialog = new Dialog(this);
        dialog.setCanceledOnTouchOutside(false);
        dialog.setTitle(getString(R.string.app_name));

        LinearLayout ll = new LinearLayout(this);
        ll.setOrientation(LinearLayout.VERTICAL);

        TextView tv = new TextView(this);
        tv.setText(getString(R.string.upload_content_dialog_message));
        tv.setWidth(240);
        tv.setTextColor(Color.LTGRAY);
        tv.setPadding(4, 0, 4, 10);
        ll.addView(tv);

        Button b1 = new Button(this);
        b1.setText(getString(R.string.upload_content_dialog_camera));
        b1.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                UITools.DismissDialog(dialog);
                try {
                    final File SCREENSHOTS_LOCATIONS = (new File(Environment.getExternalStorageDirectory(), getString(ResourcesTool.Instance.photo_folder)));

                    if (!SCREENSHOTS_LOCATIONS.exists()) {
                        SCREENSHOTS_LOCATIONS.mkdirs();
                    }

                    // Create an image file name
                    File image = File.createTempFile(
                            "ProfileImage",
                            ".jpg",
                            SCREENSHOTS_LOCATIONS
                    );

                    lastImageUri = Uri.fromFile(image);
                    Intent takePictureIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
                    takePictureIntent.putExtra(MediaStore.EXTRA_OUTPUT, lastImageUri);
                    startActivityForResult(takePictureIntent, PHOTO_ACTIVITY);
                } catch (Exception ex) {
                    //Log.e(TAG, "Error on launchTakePictureIntent(),  " + ex.getMessage());
                }
            }
        });
        ll.addView(b1);

        Button b2 = new Button(this);
        b2.setText(getString(R.string.upload_content_dialog_gallery));
        b2.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                UITools.DismissDialog(dialog);
                Intent i = new Intent(Intent.ACTION_GET_CONTENT);
                i.addCategory(Intent.CATEGORY_OPENABLE);
                i.setType("image/*");
                WebActivity.this.startActivityForResult(Intent.createChooser(i, getString(R.string.upload_content_dialog_gallery)), GALLERY_ACTIVITY);
            }
        });
        ll.addView(b2);

        dialog.setOnKeyListener(new Dialog.OnKeyListener() {
            public boolean onKey(DialogInterface arg0, int keyCode,
                                 KeyEvent event) {
                if (keyCode == KeyEvent.KEYCODE_BACK) {
                    UITools.DismissDialog(arg0);
                }
                return true;
            }
        });

        // Showing Alert Message
        dialog.setContentView(ll);
        dialog.show();
    }

    private void ShowDirectionsIntent(String currentLattitude, String currentLongitude, String targetLat, String targetLng) {
        try {
            WaitingForActivity = true;
            String url = "http://maps.google.com/maps?saddr=" + currentLattitude + "," + currentLongitude + "&daddr=" + targetLat + "," + targetLng;
            Intent intent = new Intent(android.content.Intent.ACTION_VIEW, Uri.parse(url));
            intent.setClassName("com.google.android.apps.maps", "com.google.android.maps.MapsActivity");
            startActivity(intent);
        } catch (Exception ex) {
            //Log.e(TAG, "Error on ShowDirections(),  " + ex.getMessage());
        }
    }

    private void ShowShareUrl(String url) {

        //Launch share dialog
        Intent share = new Intent(android.content.Intent.ACTION_SEND);
        share.setType("text/plain");
        share.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);

        // Add data to the intent, the receiving app will decide
        // what to do with it.
        share.putExtra(Intent.EXTRA_SUBJECT, "");
        share.putExtra(Intent.EXTRA_TEXT, url);

        startActivity(Intent.createChooser(share, getString(R.string.routes_activity_share)));
    }

    private void LaunchUrlActivity(String url) {
        try {
            ShowUrlActivity.URL = url;
            Intent searchIntent = new Intent(getBaseContext(), ShowUrlActivity.class);
            startActivityForResult(searchIntent, 0);
        } catch (Exception ex) {
            //Log.e(TAG, "Error on ShowSearch,  " + ex.getMessage());
        }
    }

    void showExpansions() {};

    void ShowProfile(boolean showNotifications) {};

    void loadUrl() {}

    boolean isHeaderVisible() {
        return false;
    }

    void showHeader() {}

    void hideHeader() {}

    void setHeaderHeight(int heigth) { }

    int getHeaderHeight() {
        return -1;
    }

    void setHeaderTop(int top) {}

    int getHeaderTop() {
        return -1;
    }

    void showHeaderCloseBtn() {}

    void hideHeaderCloseBtn() {}
}

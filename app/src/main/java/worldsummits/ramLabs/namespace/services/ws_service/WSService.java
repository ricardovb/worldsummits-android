package worldsummits.ramLabs.namespace.services.ws_service;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.app.TaskStackBuilder;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.media.RingtoneManager;
import android.os.AsyncTask;
import android.os.Binder;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Message;
import android.os.SystemClock;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;

import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;
import ramLabs.namespace.common.engines.RouteManager;
import ramLabs.namespace.common.engines.location.PointOfInterestMgr;
import ramLabs.namespace.common.entities.Photo;
import ramLabs.namespace.common.entities.PointOfInterest;
import ramLabs.namespace.common.entities.Route;
import ramLabs.namespace.common.util.Log;
import worldsummits.ramLabs.namespace.MainActivity;
import worldsummits.ramLabs.namespace.R;
import worldsummits.ramLabs.namespace.RoutesActivity;
import worldsummits.ramLabs.namespace.services.ws_service.publishtasks.PublishPhotoTask;
import worldsummits.ramLabs.namespace.services.ws_service.publishtasks.PublishPoiTask;
import worldsummits.ramLabs.namespace.services.ws_service.publishtasks.PublishRouteTask;

public class WSService extends Service {
    private static WSService thisService = null;

    private final static int myID = 2306821;
    private static final int REQUEST_CODE_BASE = 2361001;

    public static boolean IsRunning = false;
    public static boolean IsRecovering = false;
    private static boolean IsCancelled = false;

    private static String _ticket;
    private static PublishStatusManager _pubMgr = null;
    private static RouteManager _routeManager = null;
    private static PointOfInterestMgr _poiMgr = null;
    private static List<String> RouteIds = new ArrayList<>();
    private static Route currentRoute;

    private static List<Photo> PendingImages = new ArrayList<>();
    private boolean UploadingImage = false;

    private static List<PointOfInterest> PendingPois = new ArrayList<>();
    private boolean UploadingPoi = false;

    private final IBinder mBinder = new WSBinder();

    private int waitTime = 1000;

    private Handler mHandler;
    private Runnable mTimerTask;

    private PublishRouteTaskHandler publishRouteHandler;
    private PublishPhotoTaskHandler publishPhotoTaskHandler;
    private PublishPoiTaskHandler publishPoiTaskHandler;

    private PublishRouteTask publishRouteTask;
    private PublishPhotoTask publishPhotoTask;
    private PublishPoiTask publishPoiTask;

    private static int TotalWorks = 0;

    public class WSBinder extends Binder {
        public WSService getService() {
            return WSService.this;
        }
    }

    @Override
    public IBinder onBind(Intent intent) {
        //Log.e(Consts.LOG_TAG, "WSService onBind");
        return mBinder;
    }

    public static void SetWsAPI(String ticket, PublishStatusManager pubMgr, RouteManager routeManager, PointOfInterestMgr poiMgr) {

        _ticket = ticket;

        if (WSService._pubMgr == null) {
            WSService._pubMgr = pubMgr;
            WSService._routeManager = routeManager;
            WSService._poiMgr = poiMgr;
            RouteIds = pubMgr.LoadPendingRouteIds();
            PendingImages = pubMgr.LoadPendingImages();
            PendingPois = poiMgr.LoadPendingPois();
        } else {
            WSService._poiMgr = poiMgr;
            PendingPois = poiMgr.LoadPendingPois();
            refreshTotalWorks();
        }
    }

    public static void PublishRoute(String routeId) {
        if (!RouteIds.contains(routeId)) {
            Route route = _routeManager.GetRoute(routeId);

            if (route != null) {
                RouteIds.add(routeId);

                for (Photo photo : route.Images) {
                    if (!photo.Uploaded)
                        WSService.publishPhoto(photo);
                }
            }

            WSService.IsCancelled = false;

            refreshTotalWorks();

            Log.i("WSService PublishRoute: " + routeId);
        }
    }

    public static boolean IsRouteWaiting(String routeId) {
        for (Photo photo : PendingImages) {
            if (photo.Id.equals(routeId) && photo.RelationType.equals("ROUTE"))
                return true;
        }

        return RouteIds.contains(routeId);
    }

    public static void ClearWaitingRoutes() {

        if (hasPendingWork()) {
            NotificationManager mNotificationManager = (NotificationManager) thisService
                    .getSystemService(Context.NOTIFICATION_SERVICE);
            mNotificationManager.cancel(myID);
        }

        if (PendingImages.size() > 0) {
            List<Photo> deleteImages = new ArrayList<>();

            for (Photo photo : PendingImages) {
                if (photo.RelationType.equals("ROUTE"))
                    deleteImages.add(photo);
            }

            for (Photo photo : deleteImages) {
                PendingImages.remove(photo);
            }
        }

        RouteIds.clear();

        WSService._pubMgr.SavePendingRouteIds(RouteIds);
        WSService._pubMgr.SavePendingImages(PendingImages);

        WSService.IsCancelled = true;
    }

    private static void publishPhoto(Photo newPhoto) {

        boolean isWaiting = false;
        for (Photo photo : PendingImages) {
            if (photo.Path.equals(newPhoto.Path) && photo.Id.equals(newPhoto.Id))
                isWaiting = true;
        }

        if (!isWaiting) {
            PendingImages.add(newPhoto);

            WSService.IsCancelled = false;

            refreshTotalWorks();

            Log.i("WSService publishPhoto: " + newPhoto.Path);
        }
    }

    public static void publishPhotos(List<Photo> photos) {
        if (photos != null) {
            for (Photo photo : photos) {
                WSService.publishPhoto(photo);
            }

            WSService._pubMgr.SavePendingImages(PendingImages);
        }
    }

    public int onStartCommand(Intent intent, int flags, int startId) {

        if (!WSService.hasPendingWork()) {
            Log.i("WSService: No pending tasks!!!");
            stop();
            return START_STICKY;
        }

        if (WSService.IsRunning) {
            Log.i("WSService: Already running!!!");
            return START_STICKY;
        }

        Log.i("WSService onStartCommand");

        showNotification(getString(R.string.wsservice_publishing) + " ...", 0);

        WSService.IsRunning = true;
        WSService.IsRecovering = false;
        WSService.IsCancelled = false;

        enableTimer();

        thisService = this;

        return START_STICKY;
    }

    @Override
    public void onCreate() {
        Log.i("WSService onCreate");
    }

    @Override
    public void onDestroy() {
        Log.i("WSService onDestroy");

        WSService.IsRunning = false;
        WSService.IsRecovering = false;

        super.onDestroy();
    }

    public void stop() {
        Log.i("WSService stop");

        disableTimer();

        if (publishRouteTask != null) {
            publishRouteTask.cancel(true);
            publishRouteTask = null;
        }

        if (publishPhotoTask != null) {
            publishPhotoTask.cancel(true);
            publishPhotoTask = null;
        }

        if (publishPoiTask != null) {
            publishPoiTask.cancel(true);
            publishPoiTask = null;
        }

        if (currentRoute != null) {
            WSService._routeManager.SaveRoute(currentRoute);
            currentRoute = null;
        }

        UploadingImage = false;

        WSService._pubMgr.SavePendingRouteIds(RouteIds);
        WSService._pubMgr.SavePendingImages(PendingImages);
        WSService._pubMgr.SetHasPendigUploads(hasPendingWork());

        if (hasPendingWork() || WSService.IsCancelled) {
            NotificationManager mNotificationManager = (NotificationManager) this
                    .getSystemService(Context.NOTIFICATION_SERVICE);
            mNotificationManager.cancel(myID);
        }

        if (WSService.IsCancelled)
            WSService._pubMgr.NotifyUpload(-1);

        WSService.IsCancelled = false;
        WSService.IsRunning = false;
        WSService.IsRecovering = false;

        stopSelf();
        stopForeground(true);
    }

    private static boolean hasPendingWork() {
        return (RouteIds.size() > 0) || (PendingImages.size() > 0) || (PendingPois.size() > 0);
    }

    private static boolean checkStop() {
        Log.d("WSService checkStop...  Pending routes: " + RouteIds.size() + "  Pending images: " + PendingImages.size() + "  Pending pois: " + PendingPois.size());
        if (!hasPendingWork()) {
            forceStop();
            return true;
        }

        return false;
    }

    public static void forceStop() {
        Log.i("WSService forceStop");
        if (thisService != null)
            thisService.stop();
    }

    private void enableTimer() {
        Log.i("WSService enableTimer");
        //Create timer
        waitTime = 1000;

        if (mTimerTask == null) {
            mHandler = new Handler();

            // Prepares view updates
            mTimerTask = new Runnable() {

                int idleLoops = 0;

                public void run() {
                    try {

                        if (!WSService.IsRunning) {
                            Log.i("WSService abort timer.");
                            return;
                        }

                        if ((currentRoute == null) && (RouteIds.size() > 0) && !UploadingImage) {
                            currentRoute = _routeManager.GetRoute(RouteIds.get(0));

                            if (currentRoute != null) {

                                idleLoops = 0;

                                if (publishRouteHandler == null)
                                    publishRouteHandler = new PublishRouteTaskHandler(WSService.this);

                                publishRouteTask = new PublishRouteTask(_ticket, currentRoute, publishRouteHandler);
                                publishRouteTask.executeOnExecutor(AsyncTask.THREAD_POOL_EXECUTOR);

                            } else
                                RouteIds.remove(0);

                        } else if (currentRoute == null) {

                            if (!UploadingImage && (PendingImages.size() > 0)) {

                                UploadingImage = true;
                                idleLoops = 0;

                                Photo image = PendingImages.get(0);

                                if (publishPhotoTaskHandler == null)
                                    publishPhotoTaskHandler = new PublishPhotoTaskHandler(WSService.this);

                                publishPhotoTask = new PublishPhotoTask(_ticket, image.Path, image.Id, image.RelationType, image.Description, publishPhotoTaskHandler);
                                publishPhotoTask.executeOnExecutor(AsyncTask.THREAD_POOL_EXECUTOR);

                            } else if (!UploadingImage) {

                                if (!UploadingPoi && (PendingPois.size() > 0)) {

                                    UploadingPoi = true;
                                    idleLoops = 0;

                                    if (publishPoiTaskHandler == null)
                                        publishPoiTaskHandler = new PublishPoiTaskHandler(WSService.this);

                                    publishPoiTask = new PublishPoiTask(_ticket, PendingPois.get(0), publishPoiTaskHandler);
                                    publishPoiTask.executeOnExecutor(AsyncTask.THREAD_POOL_EXECUTOR);

                                } else {

                                    idleLoops++;
                                    if (idleLoops > 5)
                                        if (checkStop()) {
                                            Log.i("WSService last timer action.");
                                            return;
                                        }
                                }
                            }
                        }

                        mHandler.postAtTime(this, SystemClock.uptimeMillis() + waitTime);

                        Log.i("WSService Timer Executed, waitTime: " + waitTime);
                    } catch (Exception ex) {
                        Log.e("Error on mTimerTask,  " + ex.getMessage());
                    }
                }
            };

            mTimerTask.run();
        }
    }

    private void disableTimer() {
        Log.i("WSService disableTimer");
        if (mTimerTask != null) {
            mHandler.removeCallbacks(mTimerTask);
            mTimerTask = null;
        }
    }

    private void showNotification(String msg, int progress) {
        //The intent to launch when the user clicks the expanded notification
        Intent mainIntent = new Intent(this, MainActivity.class);
        Intent routesIntent = new Intent(this, RoutesActivity.class);
        routesIntent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);

        TaskStackBuilder stackBuilder = TaskStackBuilder.create(this);
        stackBuilder.addNextIntent(mainIntent);
        stackBuilder.addNextIntent(routesIntent);

        PendingIntent contentIntent = stackBuilder.getPendingIntent(REQUEST_CODE_BASE, PendingIntent.FLAG_UPDATE_CURRENT);

        //Notification.Builder builder = new Notification.Builder(this);

        NotificationCompat.Builder builder;
        String NOTIFICATION_CHANNEL_ID = "publisher.worldsummits.ramLabs.namespace";

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            NotificationChannel chan = new NotificationChannel(NOTIFICATION_CHANNEL_ID, getString(R.string.app_name), NotificationManager.IMPORTANCE_LOW);
            chan.setLightColor(Color.BLUE);
            chan.setLockscreenVisibility(Notification.VISIBILITY_PRIVATE);

            NotificationManager manager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            manager.createNotificationChannel(chan);

            builder = new NotificationCompat.Builder(this, NOTIFICATION_CHANNEL_ID);
            builder.setPriority(NotificationManager.IMPORTANCE_LOW);
            builder.setCategory(Notification.CATEGORY_SERVICE);

        } else {
            builder = new NotificationCompat.Builder(this, NOTIFICATION_CHANNEL_ID);
        }

        builder.setAutoCancel(true);
        builder.setOngoing(true);

        if (progress == 100) {
            builder.setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION));
            builder.setOngoing(false);
        } else if (progress == -1) {
            builder.setProgress(0, 0, true);
        } else {
            builder.setAutoCancel(false);
            builder.setProgress(100, progress, false);
        }

        builder.setTicker(msg);
        builder.setContentTitle(getString(R.string.app_name));
        builder.setContentText(msg);
        builder.setSmallIcon(getNotificationIcon());
        builder.setColor(ContextCompat.getColor(getApplicationContext(), R.color.primary));
        builder.setContentIntent(contentIntent);

        // Gets an instance of the NotificationManager service
        NotificationManager mNotifyMgr = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);

        Notification notice = builder.build();
        mNotifyMgr.notify(myID, notice);
    }

    private int getNotificationIcon() {
        boolean useWhiteIcon = (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP);
        return useWhiteIcon ? R.drawable.icon_white : R.drawable.icon;
    }

    private void updateProgres(int p) {
        //Log.i(Consts.LOG_TAG, "WSService updateProgres: " + p);

        if (p == 100) {
            if (currentRoute != null) {
                WSService._routeManager.SaveRoute(currentRoute);
            }

            currentRoute = null;
            if (RouteIds.size() > 0) {
                RouteIds.remove(0);
            }

            waitTime = 1000;

            CheckCompleteProgress();
            checkStop();
        } else if (p < 0) {
            if (p > -3) {
                currentRoute = null;
                waitTime *= 2;
                if (waitTime > 600000)
                    waitTime = 600000;
            }

            NotifyError();
        } else {
            notifyProgress(p);
        }
    }

    private void updatePhotoProgres(int p) {
        //Log.i(Consts.LOG_TAG, "WSService updatePhotoProgres: " + p);

        if (p == 100) {
            UploadingImage = false;

            if (PendingImages.size() > 0) {

                Photo uploadedImage = PendingImages.get(0);
                switch (uploadedImage.RelationType) {

                    case "ROUTE":
                        WSService._routeManager.SetPhotoRouteAsUploaded(uploadedImage);
                        break;

                    case "POI":
                        WSService._routeManager.SetPhotoPoiAsUploaded(uploadedImage);
                        break;

                }

                Log.i("WSService Image Published: " + uploadedImage.Path);

                PendingImages.remove(0);
            }

            waitTime = 1000;

            CheckCompleteProgress();
            checkStop();

        } else if (p < 0) {
            if (p > -3) {
                UploadingImage = false;
                waitTime *= 2;
                if (waitTime > 600000)
                    waitTime = 600000;
            }

            NotifyError();
        } else {
            notifyProgress(p);
        }
    }

    private void updatePoiProgres(int p) {
        //Log.i(Consts.LOG_TAG, "WSService updatePoiProgres: " + p);

        if (p == 100) {
            UploadingPoi = false;

            if (PendingPois.size() > 0) {
                PointOfInterest poi = PendingPois.get(0);

                WSService._poiMgr.SetPendingPoiAsPublished(poi.Id);

                PendingPois.remove(0);

                Log.i("WSService Poi Published: " + poi.Name);
            }

            waitTime = 1000;

            CheckCompleteProgress();
            checkStop();

        } else if (p < 0) {
            if (p > -3) {
                UploadingPoi = false;
                waitTime *= 2;
                if (waitTime > 600000)
                    waitTime = 600000;
            }

            NotifyError();
        } else {
            notifyProgress(p);
        }
    }

    private static void refreshTotalWorks() {
        TotalWorks = RouteIds.size() + PendingImages.size() + PendingPois.size();
    }

    private void notifyProgress(int p) {
        WSService.IsRecovering = false;
        waitTime = 1000;
        int currentProgress = 100;

        if (TotalWorks > 0)
            currentProgress = (int) ((((float) (TotalWorks - (RouteIds.size() + PendingImages.size() + PendingPois.size())) / (float) TotalWorks) * 100f) + ((((float) p / 100f) * (1f / (float) TotalWorks)) * 100f));

        //Log.i(Consts.LOG_TAG, "WSService notifyProgress: " + currentProgress + "  --  " + (((float)(TotalWorks - (RouteIds.size() + PendingImages.size()))/(float)TotalWorks) * 100f) + " -- " + ((((float)p/100f) * (1f/(float)TotalWorks)) * 100f));

        String msg = getString(R.string.wsservice_publishing) + ": " + currentProgress + "%, " + getString(R.string.wsservice_pending) + ": ";

        if (RouteIds.size() > 0)
            msg += RouteIds.size() + " " + getString(R.string.wsservice_routes) + ",";

        if (PendingImages.size() > 0)
            msg += PendingImages.size() + " " + getString(R.string.wsservice_images) + ",";

        if (PendingPois.size() > 0)
            msg += PendingPois.size() + " " + getString(R.string.wsservice_points) + ".";

        showNotification(msg, currentProgress);
    }

    private void NotifyError() {
        WSService.IsRecovering = true;
        //Log.i(Consts.LOG_TAG, "WSService NotifyError...");
        showNotification(getString(R.string.wsservice_connectionerror, (int) (waitTime / 1000)), -1);
    }

    private void CheckCompleteProgress() {
        if ((RouteIds.size() == 0) && (PendingImages.size() == 0) && (PendingPois.size() == 0)) {
            WSService.IsRecovering = false;
            refreshTotalWorks();
            showNotification(getString(R.string.wsservice_completed), 100);
            WSService._pubMgr.NotifyUpload(1);
        }
    }

    static class PublishRouteTaskHandler extends Handler {
        private final WeakReference<WSService> mThis;

        PublishRouteTaskHandler(WSService _this) {
            mThis = new WeakReference<>(_this);
        }

        @Override
        public void handleMessage(Message msg) {
            try {
                WSService _this = mThis.get();
                if (_this != null) {
                    _this.updateProgres(msg.what);
                }
            } catch (Exception ex) {
                Log.e("PublishRouteTaskHandler handleMessage error: ", ex);
            }
        }
    }

    static class PublishPhotoTaskHandler extends Handler {
        private final WeakReference<WSService> mThis;

        PublishPhotoTaskHandler(WSService _this) {
            mThis = new WeakReference<>(_this);
        }

        @Override
        public void handleMessage(Message msg) {
            try {
                WSService _this = mThis.get();
                if (_this != null) {
                    _this.updatePhotoProgres(msg.what);
                }
            } catch (Exception ex) {
                Log.e("PublishRouteTaskHandler handleMessage error: ", ex);
            }
        }
    }

    static class PublishPoiTaskHandler extends Handler {
        private final WeakReference<WSService> mThis;

        PublishPoiTaskHandler(WSService _this) {
            mThis = new WeakReference<>(_this);
        }

        @Override
        public void handleMessage(Message msg) {
            try {
                WSService _this = mThis.get();
                if (_this != null) {
                    _this.updatePoiProgres(msg.what);
                }
            } catch (Exception ex) {
                Log.e("PublishRouteTaskHandler handleMessage error: ", ex);
            }
        }
    }
}

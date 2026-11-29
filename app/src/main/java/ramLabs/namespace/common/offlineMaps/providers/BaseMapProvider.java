package ramLabs.namespace.common.offlineMaps.providers;

import android.graphics.RectF;
import android.os.AsyncTask;
import android.os.Handler;
import android.os.Message;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

import ramLabs.namespace.common.offlineMaps.MapImage;
import ramLabs.namespace.common.offlineMaps.OfflineMapsMgr;
import ramLabs.namespace.common.offlineMaps.MercatorProjection;
import ramLabs.namespace.common.offlineMaps.Point;
import ramLabs.namespace.common.util.LocationTools;
import ramLabs.namespace.common.util.Log;
import ramLabs.namespace.common.util.Metrics;

public abstract class BaseMapProvider implements IMapProvider {

    private static final int MapSize = 256;
    protected final static String UserAgent = "Mozilla/5.0 (Windows; U; Windows NT 6.0; en-US; rv:1.9.1.7) Gecko/20091221 Firefox/3.5.7";
    protected final static int MinZoom = 2;
    protected final static int MaxZoom = 17;
    private final static float MinAreaDistance = 3.0f; // Minimum area to download, diagonal longitude of area in KM

    private GetImageTask _getImgTsk = null;
    private static GetImageTaskHandler _getImageTaskHandler = null;
    private Handler _downloadedHandler;

    private int qualityZoom = 15;
    private int previewZoom = 12;

    private List<IBaseMapProviderRequest> _pendingRequests;
    private List<String> _requestedUrls;
    private RectF _requestedArea;
    private int _numRequestedRequests;

    protected MercatorProjection _projection;

    private final Object _lock = new Object();

    protected BaseMapProvider(IMapProvider.ZoomQuality zoomQuality, Handler downloadedHandler) {
        _pendingRequests = new ArrayList<>();
        _requestedUrls = new ArrayList<>();
        _numRequestedRequests = 0;
        _downloadedHandler = downloadedHandler;
        _getImageTaskHandler = new GetImageTaskHandler(this);
        _projection = new MercatorProjection();
        setZoomQuality(zoomQuality);
    }

    @Override
    public void ProvideMapImages(float nWLat, float nWLng, float sELat, float sELng, String mapType)
    {
        final float centerLat = (nWLat + sELat)/2.0f;
        final float centerLng = (nWLng + sELng)/2.0f;

        // Check if requested area is smaller than 2km of diagonal distance
        final float diagonalDist = (float)LocationTools.Distance(nWLat, nWLng, sELat, sELng, 'K');
        if (diagonalDist < MinAreaDistance)
        {
            // Resize area to have at least 2km of diagonal
            final float distRatio = MinAreaDistance/diagonalDist;
            nWLat = centerLat + ((nWLat - centerLat) * distRatio);
            sELat = centerLat + ((sELat - centerLat) * distRatio);
            nWLng = centerLng + ((nWLng - centerLng) * distRatio);
            sELng = centerLng + ((sELng - centerLng) * distRatio);
        }

        _requestedArea = MapImage.getArea(nWLat, nWLng, sELat, sELng);

        ProvideMapImagesWithGivenZoom (centerLat, centerLng, getPreviewZoom(), mapType);
        ProvideMapImagesWithGivenZoom (centerLat, centerLng, getQualityZoom(), mapType);

        _numRequestedRequests = getRequestCount();

        ProvideNextMapImage();
    }

    private void ProvideMapImagesWithGivenZoom(float centerLat, float centerLng, int zoom, String mapType)
    {
        final Point centerLatLng = new Point(centerLat, centerLng);
        final Point centerPx = _projection.fromLatLngToPoint(centerLatLng, zoom);

        final float halfMapSize = (float)MapSize / 2f;
        centerPx.Latitude += halfMapSize;
        centerPx.Longitude += halfMapSize;

        Point SWPoint = new Point(centerPx.Latitude + halfMapSize, centerPx.Longitude - halfMapSize);
        Point SWLatLon = _projection.fromPointToLatLng(SWPoint, zoom);

        Point NEPoint = new Point(centerPx.Latitude - halfMapSize, centerPx.Longitude + halfMapSize);
        Point NELatLon = _projection.fromPointToLatLng(NEPoint, zoom);

        final double prevLatDiff = (NELatLon.Latitude - SWLatLon.Latitude);
        final double prevLngDiff = (NELatLon.Longitude - SWLatLon.Longitude);

        EnqueueRequests(centerLat, centerLng, prevLatDiff, prevLngDiff, zoom, mapType);
    }

    private void ProvideNextMapImage() {
        synchronized (_lock)
        {
            if (_pendingRequests.size() > 0)
            {
                //Log.i("ProvideMapImages Key: " + req.getKey() + " X: " + req.getX() + " Y: " + req.getY());

                IBaseMapProviderRequest req = _pendingRequests.get(0);

                final String requestUrl = req.getURL();
                //Log.i("ProvideMapImages requestUrl: " + requestUrl);

                if (!_requestedUrls.contains(requestUrl))
                {
                    _requestedUrls.add(requestUrl);

                    _getImgTsk = new GetImageTask(requestUrl, req, _getImageTaskHandler);
                    _getImgTsk.executeOnExecutor(AsyncTask.THREAD_POOL_EXECUTOR);
                }
                else
                {
                    Log.e("ProvideMapImages already requested, DISCARDED!. Key: " + req.getKey() + ", requestUrl: " + requestUrl);
                    removeRequest(req.getKey());
                    ProvideNextMapImage();
                }
            }
            else
            {
                // All requests provided
                NotifyCaller(0);
            }
        }
    }

    private void Abort() {
        Log.i("GoogleMapProvider ABORTED!!");
        Stop();
        NotifyCaller(0);
    }

    @Override
    public void Stop() {
        synchronized (_lock)
        {
            _pendingRequests.clear();
            _requestedUrls.clear();
            _numRequestedRequests = 0;
            _getImgTsk = null;
            _requestedArea = null;
        }
    }

    public abstract String getCopyright();

    static class GetImageTaskHandler extends Handler {
        private final WeakReference<BaseMapProvider> mThis;

        GetImageTaskHandler(BaseMapProvider _this) {
            mThis = new WeakReference<>(_this);
        }

        @Override
        public void handleMessage(Message msg) {
            try {
                BaseMapProvider _this = mThis.get();
                if (_this != null) {
                    if (msg.what == 0) {
                        //MAP IMAGE DOWNLOADED
                        _this.MapImageDownloaded((String)msg.obj);
                    } else if (msg.what == 1) {
                        //MAP IMAGE DOWNLOAD ERROR
                        _this.Abort();
                    }
                }
            } catch (Exception ex) {
                Log.e("GetImageTaskHandler.handleMessage Error: ", ex);
            }
        }
    }

    private IBaseMapProviderRequest GetRequest(String key) {
        try {
            synchronized (_lock)
            {
                for (IBaseMapProviderRequest req : _pendingRequests) {
                    if (req.getKey().equals(key)) {
                        return req;
                    }
                }
            }
        } catch (Exception ex) {
            Log.e("OfflineMapsMgr.HasRequest Error: ", ex);
        }

        return null;
    }

    private void EnqueueRequests(double centerLat, double centerLng, double latDiff, double lngDiff, int zoom, String mapType) {

        IBaseMapProviderRequest request;

        // Add center tile request
        final double nWLat = centerLat + (latDiff / 2.0);
        final double nWLng = centerLng - (lngDiff / 2.0);
        final double sELat = centerLat - (latDiff / 2.0);
        final double sELng = centerLng + (lngDiff / 2.0);

        // Add center request
        request = createRequest(nWLat, nWLng, sELat, sELng, zoom, mapType);
        if (!OfflineMapsMgr.GetInstance().HasMap((float)centerLat, (float)centerLng, request.getZoom(), request.getMapType())) {
            synchronized (_lock) {
                _pendingRequests.add(request);
            }
        }


        // Loop from center tile to outside following a spiral in clockwise direction
        // Nomenclature: n_i_steps_round
        //
        //        23_7_4_1   8_4_2_1  9_4_2_1  10_4_2_1 11_5_3_1
        //        22_7_4_1   7_3_2_0  0_0_0_0  1_1_1_0  12_5_3_1
        //        21_7_4_1   6_3_2_0  CENTER   2_1_1_0  13_5_3_1
        //        20_7_4_1   5_3_2_0  4_2_1_0  3_2_1_0  14_5_3_1
        //        19_7_4_1  18_6_3_1 17_6_3_1  16_6_3_1 15_6_3_1
        //

        int i = 0;
        int steps = 0;
        int rounds = 0;
        int x = 0;
        int y = 1;

        double latOffset;
        double lngOffset;
        double reqNWLat;
        double reqNWLng;
        double reqSELat;
        double reqSELng;

        boolean anyReqAddedInRound = false;
        boolean abortRound = false;

        OfflineMapsMgr offlineMapsMgr = OfflineMapsMgr.GetInstance();

        while (!abortRound || rounds < 2)
        {
            // Request a line of the spiral of length "steps"
            for (int j = 0; j <= steps; j++)
            {
                latOffset = (latDiff * (double) y);
                lngOffset = (lngDiff * (double) x);

                reqNWLat = nWLat + latOffset;
                reqNWLng = nWLng + lngOffset;
                reqSELat = sELat + latOffset;
                reqSELng = sELng + lngOffset;

                RectF area = MapImage.getArea(reqNWLat, reqNWLng, reqSELat, reqSELng);

                if (_requestedArea != null)
                {
                    if (RectF.intersects(_requestedArea, area) || rounds < 2) {
                        anyReqAddedInRound = true;

                        request = createRequest(reqNWLat, reqNWLng, reqSELat, reqSELng, zoom, mapType);

                        if (!offlineMapsMgr.HasMap((float) (centerLat + latOffset), (float) (centerLng + lngOffset), request.getZoom(), request.getMapType())) {
                            synchronized (_lock) {
                                _pendingRequests.add(request);
                            }
                        }
                    }
                }
                else
                {
                    // Provider.Stop() has been called. Abort!
                    return;
                }

                switch (i % 4)
                {
                    case 0:
                        x++;
                        break;
                    case 1:
                        y--;
                        break;
                    case 2:
                        x--;
                        break;
                    case 3:
                        y++;
                        break;
                }
            }

            if (i % 2 == 0) {
                steps++;

                if ((i > 0) && (i % 4 == 0)) {
                    // Round completed
                    rounds++;
                    abortRound = !anyReqAddedInRound;
                    anyReqAddedInRound = false;
                }
            }

            i++;
        }
    }

    private void MapImageDownloaded(String requestKey) {

        IBaseMapProviderRequest request = GetRequest(requestKey);

        if (request != null)
        {
            final Point centerTile = new Point(request.getY(), request.getX());
            final Point centerPx = _projection.fromTileXYToPixel(centerTile);

            final float halfMapSize = (float)MapSize / 2f;
            centerPx.Latitude += halfMapSize;
            centerPx.Longitude += halfMapSize;

            Point SWPoint = new Point(centerPx.Latitude + halfMapSize, centerPx.Longitude - halfMapSize);
            Point SWLatLon = _projection.fromPointToLatLng(SWPoint, request.getZoom());

            Point NEPoint = new Point(centerPx.Latitude - halfMapSize, centerPx.Longitude + halfMapSize);
            Point NELatLon = _projection.fromPointToLatLng(NEPoint, request.getZoom());

            OfflineMapsMgr.GetInstance().AddMapImage(GetImageTask.DownloadedBitmap, NELatLon.Latitude, SWLatLon.Longitude, SWLatLon.Latitude, NELatLon.Longitude, request.getZoom(), request.getMapType());

            removeRequest(requestKey);
            _getImgTsk = null;

            if (IsIdle())
            {
                //All images provided
                NotifyCaller(0);
            }
            else
            {
                ProvideNextMapImage();
                NotifyCaller(1);
            }
        }
        else
        {
            Log.e("GoogleMapProvider.MapImageDownloaded REQUEST NOT FOUND!!");
        }
    }

    private void removeRequest(String requestKey){
        synchronized (_lock)
        {
            if (_pendingRequests.size() > 0) {
                int removeIdx = -1;

                for (int i = 0; i < _pendingRequests.size(); i++) {
                    if (_pendingRequests.get(i).getKey().equals(requestKey)) {
                        removeIdx = i;
                        break;
                    }
                }

                if (removeIdx >= 0) {
                    _pendingRequests.remove(removeIdx);
                }
            }
        }
    }

    private void NotifyCaller(int msg) {
        if (_downloadedHandler != null)
            _downloadedHandler.sendEmptyMessage(msg);
    }

    @Override
    public void Continue()
    {
        int requestCount = getRequestCount();
        if (requestCount > 0)
        {
            Log.i("GoogleMapProvider Continue!!!!: " + requestCount);
            if (_getImgTsk == null)
            {
                ProvideNextMapImage();
            }
            else
            {
                Log.i("GoogleMapProvider Continue Refused...");

                if (GetImageTask.LastDownloadMilis + 60000 < Calendar.getInstance().getTimeInMillis())
                {
                    Log.i("GoogleMapProvider: GetImageTask is taking too much time!!");
                    Abort();
                }
            }
        }
        else
        {
            NotifyCaller(0);
        }
    }

    @Override
    public boolean IsIdle() {
        //Log.i("GoogleMapProvider IsIdle: " + _pendingRequests.size());
        return getRequestCount() == 0;
    }

    @Override
    public int GetProgress() {
        return 100 - (int)(100.0 * ((float)getRequestCount()/(float)_numRequestedRequests));
    }

    private int getRequestCount()
    {
        int requestCount;
        synchronized (_lock)
        {
            requestCount = _pendingRequests.size();
        }

        return requestCount;
    }

    public int getMaxZoom() {
        return MaxZoom;
    }

    private int getQualityZoom() {
        return qualityZoom;
    }

    private int getPreviewZoom() {
        return previewZoom;
    }

    protected void setZoomQuality(IMapProvider.ZoomQuality zoomQuality) {
        switch (zoomQuality)
        {
            case LOW:
                qualityZoom = (int)(getMaxZoom() * 0.75);
                previewZoom = (int)(getMaxZoom() * 0.55);
                break;

            case MEDIUM:
                qualityZoom = (int)(getMaxZoom() * 0.9);
                previewZoom = (int)(getMaxZoom() * 0.75);
                break;

            case HIGH:
                qualityZoom = getMaxZoom();
                previewZoom = (int)(getMaxZoom() * 0.85);
                break;
        }
    }

    protected int getZoom(int zoom)
    {
        return Metrics.CropValue(zoom, MinZoom, getMaxZoom());
    }

    protected abstract IBaseMapProviderRequest createRequest(double nWLat, double nWLng,
                                                             double sELat, double sELng,
                                                             int zoom, String mapType);

    public abstract String getRefererUrl();

    public abstract String getUrlFormat();
}

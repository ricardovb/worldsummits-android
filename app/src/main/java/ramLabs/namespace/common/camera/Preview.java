package ramLabs.namespace.common.camera;

import android.content.Context;
import android.hardware.Camera;
import android.view.SurfaceHolder;
import android.view.SurfaceView;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.List;

import ramLabs.namespace.common.util.Log;
import ramLabs.namespace.common.util.Metrics;
//import android.util.Log;

public class Preview extends SurfaceView implements SurfaceHolder.Callback {

    public interface OnCustomEventListener {
        void onEvent();
    }

    private SurfaceHolder mHolder;
    private OnCustomEventListener cameraAnglesDetectedListener;
    private int cameraId = -1;
    private Camera camera;
    private Camera.PictureCallback mPictureCallback;

    public static boolean IsCameraReady = false;
    public static float HCameraAngle = 0;
    public static float VCameraAngle = 0;
    private static List<Integer> ratios;
    private static boolean isTakingPicture = false;
    private static Preview _me = null;

    public Preview(Context context) {

        super(context);

        try {
            // Install a SurfaceHolder.Callback so we get notified when the
            // underlying surface is created and destroyed.
            mHolder = getHolder();
            mHolder.addCallback(this);
            mHolder.setType(SurfaceHolder.SURFACE_TYPE_PUSH_BUFFERS);

            _me = this;
        } catch (Exception e) {
//  		Log.e(Consts.LOG_TAG, "Error on Preview Constructor: " + e.getMessage());
        }
    }

    // Called once the holder is ready
    public void surfaceCreated(SurfaceHolder holder) {
        // The Surface has been created, acquire the camera and tell it where
        // to draw.
        try {

            prepareCamera();

        } catch (Exception e) {
//    	Log.e(Consts.LOG_TAG, "Error on surfaceCreated: " + e.getMessage());
            releaseCamera();
        }
    }

    // Called when the holder is destroyed
    public void surfaceDestroyed(SurfaceHolder holder) {
        try {

            releaseCamera();

        } catch (Exception e) {
//		  Log.e(Consts.LOG_TAG, "Error on surfaceDestroyed: " + e.getMessage());
        }
    }

    // Called when holder has changed
    public void surfaceChanged(SurfaceHolder holder, int format, int w, int h) {
        try {
            if (camera != null) {
                Camera.Parameters parameters = camera.getParameters();

//		      parameters.set("s3d-prv-frame-layout", "none");
//		      parameters.set("s3d-cap-frame-layout", "none");
//		      parameters.set("iso", "auto");
//		      parameters.set("contrast", 100);
//		      parameters.set("brightness", 50);
//		      parameters.set("saturation", 100);
//		      parameters.set("sharpness", 100);
//		      parameters.setAntibanding("auto");
//		      parameters.setPictureFormat(ImageFormat.JPEG);
//		      parameters.set("jpeg-quality", 100);

//		      parameters.setPreviewSize(320, 240);
//		      parameters.setPreviewFrameRate(15);
//		      parameters.setSceneMode(Camera.Parameters.SCENE_MODE_NIGHT);
//		      parameters.setFocusMode(Camera.Parameters.FOCUS_MODE_AUTO);
//		      //parameters.setColorEffect(Camera.Parameters.EFFECT_MONO);

                try {
                    List<Camera.Size> sizes = parameters.getSupportedPreviewSizes();
                    Camera.Size optimalSize = getOptimalPreviewSize(sizes, getResources().getDisplayMetrics().widthPixels, getResources().getDisplayMetrics().heightPixels);

                    parameters.setPreviewSize(optimalSize.width, optimalSize.height);
                    camera.setParameters(parameters);

                } catch (Exception ex) {
                    Log.e("Error on Preview surfaceChanged setParameters: ", ex);
                }

                setCameraDisplayOrientation();
                startPreview();
            }
        } catch (Exception ex) {
            releaseCamera();
            //Log.e(Metrics.LOG_TAG, "Error on Preview surfaceChanged: " + ex.getMessage());
        }
    }

    private Camera openBackFacingCameraGingerbread() {
        int cameraCount;
        Camera cam = null;

        try {
            Camera.CameraInfo cameraInfo = new Camera.CameraInfo();
            cameraCount = Camera.getNumberOfCameras();

            for (int camIdx = 0; camIdx < cameraCount; camIdx++)
            {
                Camera.getCameraInfo(camIdx, cameraInfo);
                if (cameraInfo.facing == Camera.CameraInfo.CAMERA_FACING_BACK)
                {
                    try {
                        cam = Camera.open(camIdx);
                        cameraId = camIdx;
                    } catch (RuntimeException e) {
                        Log.e("Camera failed to open: " + e.getLocalizedMessage());
                    }
                }
            }
        } catch (RuntimeException e) {
            Log.e("openBackFacingCameraGingerbread error: " + e.getLocalizedMessage());
        }

        return cam;
    }

    private Camera.Size getOptimalPreviewSize(List<Camera.Size> sizes, int w, int h) {
        final double ASPECT_TOLERANCE = 0.05;
        double targetRatio = (double) w / h;

        if (sizes == null) return null;

        Camera.Size optimalSize = null;

        double minDiff = Double.MAX_VALUE;

        int targetHeight = h;

        // Find size
        for (Camera.Size size : sizes) {
            double ratio = (double) size.width / size.height;
            if (Math.abs(ratio - targetRatio) > ASPECT_TOLERANCE) continue;
            if (Math.abs(size.height - targetHeight) < minDiff) {
                optimalSize = size;
                minDiff = Math.abs(size.height - targetHeight);
            }
        }

        if (optimalSize == null) {
            minDiff = Double.MAX_VALUE;
            for (Camera.Size size : sizes) {
                if (Math.abs(size.height - targetHeight) < minDiff) {
                    optimalSize = size;
                    minDiff = Math.abs(size.height - targetHeight);
                }
            }
        }
        return optimalSize;
    }

    public void prepareCamera() {
        try {

            releaseCamera();

//		  Log.i(Consts.LOG_TAG, "Camera.prepareCamera()...");

            mPictureCallback = new Camera.PictureCallback() {
                public void onPictureTaken(byte[] imageData, Camera c) {

//	    				Log.i(Metrics.LOG_TAG, "Camera.PictureCallback called... isTakingPicture: " + isTakingPicture);

                    try {

                        if (imageData != null) {
                            //Camera.Parameters parameters = camera.getParameters();
                            //Log.e(Metrics.LOG_TAG, "Camera.PictureCallback photo taked..." + parameters.getPictureSize().width + "x" + parameters.getPictureSize().height);

                            ScreenShooter.DoScreenShootCallback(imageData);
                        }
//	    					else
//	    						Log.i(Metrics.LOG_TAG, "Camera.PictureCallback imageData is null...");

                    } catch (Exception e) {
//	    					  Log.e(Metrics.LOG_TAG, "Error on onPictureTaken: " + e.getMessage());
                    }

                    if (camera != null) {
                        //Log.g.i(TAG, "Camera.onPictureTaken startPreview()...");
                        startPreview();
                    } else {
                        ////Log.i(TAG, "Camera.onPictureTaken camera is null...");
                        prepareCamera();
                    }

                    isTakingPicture = false;
                }
            };

            camera = openBackFacingCameraGingerbread();
            camera.setPreviewDisplay(mHolder);

            prepareCameraParams();
            setCameraDisplayOrientation();

            startPreview();

        } catch (Exception e) {

            Log.e("Error on prepareCamera: " + e.getMessage());
            releaseCamera();
        }
    }

    private void setCameraDisplayOrientation() {
        try {
            android.hardware.Camera.CameraInfo info =
                    new android.hardware.Camera.CameraInfo();
            android.hardware.Camera.getCameraInfo(cameraId, info);

            int result;
            if (info.facing == Camera.CameraInfo.CAMERA_FACING_FRONT) {
                result = (info.orientation + Metrics.ScreenOrientation) % 360;
                result = (360 - result) % 360;  // compensate the mirror
            } else {  // back-facing
                result = (info.orientation - Metrics.ScreenOrientation + 360) % 360;
            }
            camera.setDisplayOrientation(result);

        } catch (Exception e) {
            Log.e("Error on setCameraDisplayOrientation: ", e);
        }
    }

    public void setCameraAnglesDetectedListener(OnCustomEventListener eventListener) {
        cameraAnglesDetectedListener = eventListener;
    }

    private void prepareCameraParams() {
        boolean hAngleReturned = false;
        boolean vAngleReturned = false;
        boolean isZoomSupportedReturned = false;
        boolean maxZoomReturned = false;

        try {
            Camera.Parameters params = camera.getParameters();
            Method m = Camera.Parameters.class.getMethod("getHorizontalViewAngle");
            float hVA = 0;
            try {
                hVA = (Float) m.invoke(params, (Object[]) null);
                hAngleReturned = true;
                //Log.i(Metrics.LOG_TAG, "Preview prepareCameraParams, HCameraAngle");
            } catch (IllegalArgumentException e) {
                //Log.e(Metrics.LOG_TAG, "onPreviewFrame error _setCameraAngles11: " + e.getMessage());
            } catch (IllegalAccessException e) {
                //Log.e(Metrics.LOG_TAG, "onPreviewFrame error _setCameraAngles12: " + e.getMessage());
            } catch (InvocationTargetException e) {
                //Log.e(Metrics.LOG_TAG, "onPreviewFrame error _setCameraAngles13: " + e.getMessage());
            }

            Method mv = Camera.Parameters.class.getMethod("getVerticalViewAngle");
            float vVA = 0;
            try {
                vVA = (Float) mv.invoke(params, (Object[]) null);
                vAngleReturned = true;
                //Log.i(Metrics.LOG_TAG, "Preview prepareCameraParams, VCameraAngle");
            } catch (IllegalArgumentException e) {
                //Log.e(Metrics.LOG_TAG, "onPreviewFrame error _setCameraAngles21: " + e.getMessage());
            } catch (IllegalAccessException e) {
                //Log.e(Metrics.LOG_TAG, "onPreviewFrame error _setCameraAngles22: " + e.getMessage());
            } catch (InvocationTargetException e) {
                //Log.e(Metrics.LOG_TAG, "onPreviewFrame error _setCameraAngles23: " + e.getMessage());
            }

            Method mv1 = Camera.Parameters.class.getMethod("isZoomSupported");
            boolean isSupported = false;
            try {
                isSupported = (Boolean) mv1.invoke(params, (Object[]) null);
                isZoomSupportedReturned = true;
                //Log.i(Metrics.LOG_TAG, "Preview prepareCameraParams, isZoomSupported");
            } catch (IllegalArgumentException e) {
                //Log.e(Metrics.LOG_TAG, "isZoomSupported21: " + e.getMessage());
            } catch (IllegalAccessException e) {
                //Log.e(Metrics.LOG_TAG, "isZoomSupported22: " + e.getMessage());
            } catch (InvocationTargetException e) {
                //Log.e(Metrics.LOG_TAG, "isZoomSupported23: " + e.getMessage());
            }

            Method mv2 = Camera.Parameters.class.getMethod("getMaxZoom");
            int maxZoom = 0;
            try {
                maxZoom = (Integer) mv2.invoke(params, (Object[]) null);
                maxZoomReturned = true;
                //Log.i(Metrics.LOG_TAG, "Preview prepareCameraParams, getMaxZoom");
            } catch (IllegalArgumentException e) {
                //Log.e(Metrics.LOG_TAG, "getMaxZoom21: " + e.getMessage());
            } catch (IllegalAccessException e) {
                //Log.e(Metrics.LOG_TAG, "getMaxZoom22: " + e.getMessage());
            } catch (InvocationTargetException e) {
                //Log.e(Metrics.LOG_TAG, "getMaxZoom23: " + e.getMessage());
            }

            try {
                Method mv3 = Camera.Parameters.class.getMethod("getZoomRatios");

                ratios = (List<Integer>) mv3.invoke(params, (Object[]) null);

                //Log.i(Metrics.LOG_TAG, "Preview prepareCameraParams, getZoomRatios");

            } catch (IllegalArgumentException e) {
                //Log.e(Metrics.LOG_TAG, "setZoom21: " + e.getMessage());
            } catch (IllegalAccessException e) {
                //Log.e(Metrics.LOG_TAG, "setZoom22: " + e.getMessage());
            } catch (InvocationTargetException e) {
                //Log.e(Metrics.LOG_TAG, "setZoom23: " + e.getMessage());
            }

            Preview.IsCameraReady = (hAngleReturned && vAngleReturned);

            if (Preview.IsCameraReady) {
                Preview.HCameraAngle = hVA;
                Preview.VCameraAngle = vVA;

                //Log.i(Metrics.LOG_TAG, "Preview prepareCameraParams, HCameraAngle: " + Preview.HCameraAngle + ", VCameraAngle: " + Preview.VCameraAngle);

                if (cameraAnglesDetectedListener != null)
                    cameraAnglesDetectedListener.onEvent();
            }

            if (maxZoomReturned && isZoomSupportedReturned) {
                Metrics.IsZoomSupported = isSupported;
                Metrics.MaxZoom = maxZoom;

                //Log.i(Metrics.LOG_TAG, "Preview prepareCameraParams Zoom Params, isSupported: " + isSupported + ", maxZoom: " + maxZoom);
            }
        } catch (Exception e) {

            Preview.IsCameraReady = false;
            Preview.HCameraAngle = 0;
            Preview.VCameraAngle = 0;
            releaseCamera();
            Log.e("Error on prepareCameraParams: " + e.getMessage());
        }
    }

    public int setZoom(int zoom) {
        int ratio = 100;

        try {
            if (camera != null) {
                Camera.Parameters params = camera.getParameters();

                try {
                    Method mv = Camera.Parameters.class.getMethod("setZoom", int.class);

                    mv.invoke(params, zoom);

                    camera.setParameters(params);

                    try {
                        camera.setPreviewDisplay(mHolder);
                    } catch (Exception e) {
                        //Log.e(Metrics.LOG_TAG, "setZoom21 setPreviewDisplay: " + e.getMessage());
                    }

                    startPreview();

                    //Log.i(Metrics.LOG_TAG, "ZoomSetted:" + zoom);

                } catch (IllegalArgumentException e) {
                    //Log.e(Metrics.LOG_TAG, "setZoom21: " + e.getMessage());
                } catch (IllegalAccessException e) {
                    //Log.e(Metrics.LOG_TAG, "setZoom22: " + e.getMessage());
                } catch (InvocationTargetException e) {
                    //Log.e(Metrics.LOG_TAG, "setZoom23: " + e.getMessage());
                }

                if (ratios != null) {
                    ratio = ratios.get(zoom);
                    //Log.i(Metrics.LOG_TAG, "ZoomSetted ratio:" + ratio);
                }
            }
        } catch (Exception e) {
            //Log.e(Metrics.LOG_TAG, "setZoom error: " + e.getMessage());
        }

        return ratio;
    }

    public boolean takePhoto() {
        try {
            if ((!Preview.isTakingPicture) && (camera != null)) {
                ////Log.i(TAG, "takePhoto ... ");
                Preview.isTakingPicture = true;

                Camera.Parameters parameters = camera.getParameters();

                //Set picture size, changed 3.7
                List<Camera.Size> supportedSizes = parameters.getSupportedPictureSizes();
                if (supportedSizes != null) {
                    Camera.Size maxAvailableSize = null;
                    long totalBytes = 0;

                    for (Camera.Size size : supportedSizes) {
                        //Log.e(Metrics.LOG_TAG, "AvailableSize: " + size.width + "x" + size.height);
                        totalBytes += size.width * size.height;
                    }

                    long avgBytes = (long) ((totalBytes / supportedSizes.size()) * 0.85f);

                    for (Camera.Size size : supportedSizes) {
                        if (size.width * size.height < avgBytes) {
                            if (maxAvailableSize != null) {
                                if (size.width * size.height > maxAvailableSize.width * maxAvailableSize.height)
                                    maxAvailableSize = size;
                            } else
                                maxAvailableSize = size;
                        }
                    }

                    if (maxAvailableSize != null) {
                        //Log.e(Metrics.LOG_TAG, "Camera.prepareCamera() maxAvailableSize.. " + maxAvailableSize.width + "x" + maxAvailableSize.height);
                        parameters.setPictureSize(maxAvailableSize.width, maxAvailableSize.height);
                    }
                }

                camera.setParameters(parameters);

                //camera.stopPreview();
                camera.takePicture(null, null, mPictureCallback);
                return true;
            }
        } catch (Exception e) {
//		  Log.e(Metrics.LOG_TAG, "Error on takePhoto: " + e.getMessage());
            startPreview();
        }
        return false;
    }

    public void releaseCamera() {
        try {
            if (camera != null) {
//			  Log.i(Metrics.LOG_TAG, "releaseCamera ... ");
                camera.stopPreview();
                camera.setPreviewCallback(null);
                //mHolder.removeCallback(this);
                camera.release();
                camera = null;
                cameraId = -1;

                Preview.IsCameraReady = false;
            }
        } catch (Exception e) {
//		  Log.e(Metrics.LOG_TAG, "Error on releaseCamera: " + e.getMessage());
            startPreview();
        }
    }

    private void startPreview() {
        try {
//		  Log.i(Metrics.LOG_TAG, "startPreview ... ");
            if (camera != null)
                camera.startPreview();
        } catch (Exception e) {
//		  Log.e(Metrics.LOG_TAG, "Error on startPreview: " + e.getMessage());
        }
    }

    public static void ForceClose() {
        try {
            if ((_me != null) && Preview.IsCameraReady)
                _me.releaseCamera();
        } catch (Exception e) {
//		  Log.e(Metrics.LOG_TAG, "Error on ForceClose: " + e.getMessage());
        }

    }
}
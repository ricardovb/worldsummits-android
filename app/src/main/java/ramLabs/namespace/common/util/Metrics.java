package ramLabs.namespace.common.util;

import android.graphics.Color;
import android.view.Surface;

import java.net.URLEncoder;
import java.text.SimpleDateFormat;
import java.util.Locale;

public class Metrics {

    //WORLDSUMMITS CONSTS
    public static String PACKAGE;
    public static String LOG_TAG;

    // REST OF METRICS
    public static float Density = 1;
    public static int Width;
    public static int Height;
    public static int CenterX;
    public static int CenterY;
    public static int ScreenOrientation;
    public static int SettedScreenOrientation = 0;

    public static int ScopeX;
    public static int ScopeY;

    public static int TextSize = 21;
    public static boolean ShowCompass = true;
    public static final float RollbackMinDistance = 0.025f;
    public static final long MinRestTime = 150000; // 2 Min 30 Sec
    public static boolean IsWideScreen = false;
    public static final long MinStatsMilis = 5000;
    public static final long MinSaveRoutePeriod = 30000;

    //Camera metrics
    public static float HCameraAngle = 50;
    public static float VCameraAngle = 40;
    public static boolean CameraAnglesSetted = false;
    public static boolean IsZoomSupported = false;
    public static int Zoom = 1;
    public static float ZoomRatio = 1;
    public static int MaxZoom = 5;
    public static boolean IsZoomClicked = false;

    //POI MANAGER
    public static final float MinWayPointDistance = 0.010f;
    public static final float MinOverPointDistance = 0.035f;
    public static final float MaxOverPointDistance = 0.090f;
    public static float HorizontDistance = 0.2f;//<- v:4.0 ,,, V:3.9 -> 0.12f;
    public static final float MAX_WAYPOINT_DISTANCE_OF_VIEW = 0.5f; //0.5f;

    public static double DistanceOfView = 120.0;
    public static final double AreaDistanceOfView = 15.0;
    public static final int MaxAreaPois = 150;

    public static final int ZoomControlSize = 8;
    public static final int ButtonControlSize = 10;

    public static final SimpleDateFormat WS_DateFormat = new SimpleDateFormat("yyyy|MM|dd|HH|mm|ss", Locale.getDefault());
    public static final int MaxImagePixels = 1024;
    public static long SendAppVersionInterval = 3600000;

    public static final float SmoothRouteAltitudesPercent = 0.1f; // smooth until 10% of desnv changes
    public static final float SmoothWpInterval = 25; // smooth each 30 wps

    //Offline Maps Settings
    public static boolean IsOfflineMapsEnabled = true;
    public static boolean IsOfflineMapsOnFlyEnabled = true;

    public static void SetScreenSize(int width, int height, int naturalOrientation) {
//		  	//Log.i(TAG, "getScreenRotation: " + rotation);

        if (width > height) {
            Metrics.Width = width;
            Metrics.Height = height;
        } else {
            Metrics.Width = height;
            Metrics.Height = width;
        }

        //Check "normal" screen orientation and adjust accordingly
        if (naturalOrientation == Surface.ROTATION_0) {
//              Log.e(Consts.LOG_TAG, "Rotation ROTATION_0");
            Metrics.ScreenOrientation = 0;
            Metrics.IsWideScreen = true;
        } else if (naturalOrientation == Surface.ROTATION_90) {
//          	Log.e(Consts.LOG_TAG, "Rotation ROTATION_90");
            Metrics.ScreenOrientation = 90;
        } else if (naturalOrientation == Surface.ROTATION_180) {
//          	Log.e(Consts.LOG_TAG,"Rotation ROTATION_180");
            Metrics.ScreenOrientation = 180;
        } else if (naturalOrientation == Surface.ROTATION_270) {
//          	Log.e(Consts.LOG_TAG, "Rotation ROTATION_270");
            Metrics.ScreenOrientation = 270;
        }

        Metrics.CenterX = Metrics.Width / 2;
        Metrics.CenterY = Metrics.Height / 2;
    }

    public static String PrepareForUrl(String text) {
        try {
            return URLEncoder.encode(text.replaceAll("\\.", "").replaceAll(":", "").replaceAll("\"", "").replaceAll("/", "").replaceAll("\\+", "").replaceAll("  ", " "), "UTF-8").replaceAll("\\+", "%20");
        } catch (Exception ignored) {
        }

        return text;
    }

    public static String GetTimeStampText(long timestamp, boolean fullText) {
        String text = "";

        if (timestamp <= 0)
            return "0s";

        final int seconds = (int) (timestamp / 1000);
        if (((seconds % 60) > 0) || fullText)
            text = String.format(Locale.getDefault(), "%02d", seconds % 60) + "s";

        final int minutes = seconds / 60;
        if (((minutes % 60) > 0) || fullText) {
            if (!text.equals(""))
                text = " " + text;
            text = String.format(Locale.getDefault(), "%02d", minutes % 60) + "m" + text;
        }

        final int hours = minutes / 60;
        if ((hours > 0) || fullText) {
            if (!text.equals(""))
                text = " " + text;
            text = String.format(Locale.getDefault(), "%02d", hours) + "h" + text;
        }

        return text;
    }

    public static int GetDesnivelColor(int desnivel, double distance) {
        int red = (int) (((desnivel) / (distance * 1000)) * 1500f);
        int green = 0;

        if (red > 255)
            red = 255;
        if (red < 0) {
            if (red < -255)
                red = -255;
            green = -red;
            red = 0;
        }

        return Color.rgb(red, green, 0);
    }

    public static float CropValue(float value, float minValue, float maxValue) {
        if (value < minValue)
            return minValue;

        if (value > maxValue)
            return maxValue;

        return value;
    }

    public static double CropValue(double value, double minValue, double maxValue) {
        if (value < minValue)
            return minValue;

        if (value > maxValue)
            return maxValue;

        return value;
    }

    public static int CropValue(int value, int minValue, int maxValue) {
        if (value < minValue)
            return minValue;

        if (value > maxValue)
            return maxValue;

        return value;
    }

    /**
     * Puts ellipses in input strings that are longer than than maxCharacters. Shorter strings or
     * null is returned unchanged.
     * @param input the input string that may be subjected to shortening
     * @param maxCharacters the maximum characters that are acceptable for the unshortended string. Must be at least 3, otherwise a string with ellipses is too long already.
     * @param charactersAfterEllipsis the number of characters that should appear after the ellipsis (0 or larger)
     * @return the truncated string with trailing ellipses
     */
    public static String ellipsize(String input, int maxCharacters, int charactersAfterEllipsis) {
        if(maxCharacters < 3) {
            throw new IllegalArgumentException("maxCharacters must be at least 3 because the ellipsis already take up 3 characters");
        }
        if(maxCharacters - 3 > charactersAfterEllipsis) {
            throw new IllegalArgumentException("charactersAfterEllipsis must be less than maxCharacters");
        }
        if (input == null || input.length() < maxCharacters) {
            return input;
        }
        return input.substring(0, maxCharacters - 3 - charactersAfterEllipsis) + "..." + input.substring(input.length() - charactersAfterEllipsis);
    }

    public static String distanceToString (double distance) {
        if (distance > 25) {
            return (int)distance + " km";
        } else if (distance > 3) {
            return String.format(Locale.getDefault(), "%.1f", distance) + " km";
        } else if (distance > 1) {
            return String.format(Locale.getDefault(), "%.3f", distance) + " km";
        } else {
            return (int)(distance * 1000) + " m";
        }
    }
}

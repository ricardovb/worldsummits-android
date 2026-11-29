package ramLabs.namespace.common.util;

/*
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
*/

public class GoogleUtils {

    public static double getElevationFromGoogleMaps(double longitude,
                                                    double latitude) {
        double result = Double.NaN;

        /*
        ================================================================

        REQUEST DISABLED DUE TO API KEY REQUIRED:

        You must use an API key to authenticate each request to Google Maps Platform APIs.
        For additional information, please refer to http://g.co/dev/maps-no-account

        http://maps.googleapis.com/maps/api/elevation/xml?locations=40.5037023,-3.6709083&sensor=true ==> REQUEST_DENIED

        ================================================================

        String url = "http://maps.googleapis.com/maps/api/elevation/"
                + "xml?locations=" + String.valueOf(latitude) + ","
                + String.valueOf(longitude) + "&sensor=true";

        Log.e("GoogleUtils.getElevationFromGoogleMaps url: " + url);

        try {

            URL requestUrl = new URL(url);

            HttpURLConnection conn = (HttpURLConnection) requestUrl.openConnection();
            conn.connect();

            if (conn.getResponseCode() == 200) {

                // Stream to String
                BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                StringBuilder respStr = new StringBuilder();
                for (String line; (line = br.readLine()) != null; ) {
                    respStr.append(line).append('\n');
                }

                // Parse altitude
                String tagOpen = "<elevation>";
                String tagClose = "</elevation>";
                if (respStr.indexOf(tagOpen) != -1) {
                    int start = respStr.indexOf(tagOpen) + tagOpen.length();
                    int end = respStr.indexOf(tagClose);
                    String value = respStr.substring(start, end);
                    result = Double.parseDouble(value);
                    Log.e("GoogleUtils.getElevationFromGoogleMaps result: " + result);
                }
            }

        } catch (IOException ex) {
            Log.e("GoogleUtils.getElevationFromGoogleMaps IOException error ...", ex);
        } catch (OutOfMemoryError ex) {
            Log.e("GoogleUtils.getElevationFromGoogleMaps OutOfMemoryError error ... ");
        } catch (Exception ex) {
            Log.e("GoogleUtils.getElevationFromGoogleMaps error: ", ex);
        }
        */

        return result;
    }

}

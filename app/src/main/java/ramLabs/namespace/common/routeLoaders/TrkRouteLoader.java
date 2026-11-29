package ramLabs.namespace.common.routeLoaders;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import ramLabs.namespace.common.engines.RouteManager;
import ramLabs.namespace.common.entities.Route;
import ramLabs.namespace.common.entities.WayPoint;
import ramLabs.namespace.common.util.ConversionCoords;
import ramLabs.namespace.common.util.LocationTools;
import ramLabs.namespace.common.util.Log;

/*
 * Class to implement single task on background thread without having to
 * manage the threads directly. Launch with
 * "new RouteLoader().execute(new URL(urlString)". Must be launched from the
 * UI thread and may only be invoked once. Adapted from example in Ch. 10 of
 * Android Wireless Application Development. Use this to do data load from
 * network on separate thread from main user interface to prevent locking
 * main UI if there is network delay.
 */

public class TrkRouteLoader extends RouteLoader {

    @Override
    protected String doInBackground(String... params) {
        // This pattern takes more than one param but we'll just use the
        // first
        try {

            Imported = false;
            ErrorMsg = "";

            Route route;

            File file = new File(params[0]);

            String routeName = file.getName().toLowerCase().replaceAll(".trk", "");
            int routeNumber = 0;
            String routeDesc = "";
            List<WayPoint> wayPoints = new ArrayList<>();

            publishProgress("Reading Trk...");

            BufferedReader reader = new BufferedReader(new InputStreamReader(new FileInputStream(file)));

            String line = reader.readLine();

            double lat;
            double lon;
            double elev = 0;

            String[] splitStr;

            SimpleDateFormat sdf = new SimpleDateFormat("dd-MM-yy HH:mm:ss.SSS", Locale.getDefault());
            String dateS;
            Date date = null;

            boolean isEU50 = false;

            while ((line != null)) {
                line = line.trim();

                if (line.startsWith("G")) {
                    if (!line.contains("WGS 84")) {
                        if (line.contains("European 1950")) {
                            isEU50 = true;
                        } else {
                            reader.close();
                            ErrorMsg = "Error: 'WGS 84' or 'European 1950' datum required. File datum: " + line.trim();
                            return ErrorMsg;
                        }
                    }
                }

                if (line.startsWith("T")) {
                    splitStr = line.split(" ");

                    boolean trackBreak = false; //splitStr[2].equals("1") && (wayPoints.size() > 0);

                    lat = GetLatitude(splitStr[3]);
                    lon = GetLongitude(splitStr[4]);

                    if (isEU50) {
                        double[] coord = ConversionCoords.transEd50Wgs84(lon, lat);
                        lon = coord[0];
                        lat = coord[1];
                    }

                    elev = Double.parseDouble(splitStr[8]); //Feets to meters

                    if (SetMilis) {
                        try {

                            dateS = ChangeMonthFormat(splitStr[5] + " " + splitStr[6]);
//                        		Log.i("RouteLoader", " Trye Wpt Time = " + dateS );
                            date = sdf.parse(dateS);

                            if (date.getTime() < 0)
                                date.setTime(0);

                        } catch (Exception e) {
                            date = null;
                            Log.d("Failed in parsing Time... " + e.getMessage());
                        }
                    }

                    if (trackBreak) {
                        double distance = LocationTools.Distance(lat, lon, lastLocation.getLatitude(), lastLocation.getLongitude(), 'K');
                        if (distance < 0.3) {
                            trackBreak = (date != null) && SetMilis && (date.getTime() - wayPoints.get(wayPoints.size() - 1).Milis) > (48 * 3600 * 1000);
                        }
                    }

                    if ((!trackBreak) && (elev > 0)) {
                        wayPoints = AddWaypoint(wayPoints, lat, lon, (int) elev, date);
                    } else {
                        if (wayPoints.size() > 2) {
                            routeNumber++;

                            if (isEU50)
                                routeDesc += "\r\n Imported from Trk: " + file.getName() + ", Datum: European 1950";
                            else
                                routeDesc += "\r\n Imported from Trk: " + file.getName() + ", Datum: WGS 84";

                            route = GetNewRoute(routeName + " " + routeNumber, routeDesc, wayPoints);

                            RouteManager.GetInstance().SaveRoute(route);
                        }

                        wayPoints.clear();
                        LatestPoints.clear();
                        _latPoiDistance = 0.0;
                        routeDesc = "";
                    }
                }

                line = reader.readLine();
            }

            reader.close();

            if (routeNumber > 0) {
                routeNumber++;
                routeName = routeName + " " + routeNumber;
            }

            if (wayPoints.size() > 2) {
                if (isEU50)
                    routeDesc += "\r\n Imported from Trk: " + file.getName() + ", Datum: European 1950";
                else
                    routeDesc += "\r\n Imported from Trk: " + file.getName() + ", Datum: WGS 84";

                route = GetNewRoute(routeName, routeDesc, wayPoints);

                Imported = RouteManager.GetInstance().SaveRoute(route);

                System.gc();
            } else if (routeNumber == 0) {
                if (elev > 0)
                    ErrorMsg = "No valid waypoints loaded.";
                else
                    ErrorMsg = "No valid waypoints elevation.";
            }

        } catch (Exception e) {
            Log.e("Failed in parsing TRK FILE", e);
            Imported = false;
            System.gc();
            ErrorMsg = "Error: " + e.getMessage();
            return ErrorMsg;
        }

        return "Done...";
    }

    private double GetLatitude(String lat) {
        if (lat.endsWith("ºN"))
            return Double.parseDouble(lat.replace("ºN", ""));
        else
            return -Double.parseDouble(lat.replace("ºS", ""));
    }

    private double GetLongitude(String lng) {
        if (lng.endsWith("ºW"))
            return -Double.parseDouble(lng.replace("ºW", ""));
        else
            return Double.parseDouble(lng.replace("ºE", ""));
    }

    private String ChangeMonthFormat(String date) {
        if (date.contains("JAN"))
            return date.replace("JAN", "01");
        else if (date.contains("FEB"))
            return date.replace("FEB", "02");
        else if (date.contains("MAR"))
            return date.replace("MAR", "03");
        else if (date.contains("APR"))
            return date.replace("APR", "04");
        else if (date.contains("MAY"))
            return date.replace("MAY", "05");
        else if (date.contains("JUN"))
            return date.replace("JUN", "06");
        else if (date.contains("JUL"))
            return date.replace("JUL", "07");
        else if (date.contains("AUG"))
            return date.replace("AUG", "08");
        else if (date.contains("SEP"))
            return date.replace("SEP", "09");
        else if (date.contains("OCT"))
            return date.replace("OCT", "10");
        else if (date.contains("NOV"))
            return date.replace("NOV", "11");
        else if (date.contains("DEC"))
            return date.replace("DEC", "12");
        else
            return date;

    }
}


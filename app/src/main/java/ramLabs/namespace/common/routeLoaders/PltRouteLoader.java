package ramLabs.namespace.common.routeLoaders;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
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

public class PltRouteLoader extends RouteLoader {

    @Override
    protected String doInBackground(String... params) {
        // This pattern takes more than one param but we'll just use the
        // first
        try {

            Imported = false;
            ErrorMsg = "";

            Route route;

            File file = new File(params[0]);

            String routeName = file.getName().toLowerCase().replaceAll(".plt", "");
            int routeNumber = 0;
            String routeDesc = "";
            List<WayPoint> wayPoints = new ArrayList<>();

            publishProgress("Reading Plt...");

            BufferedReader reader = new BufferedReader(new InputStreamReader(new FileInputStream(file)));

            String line = reader.readLine();
            int lineCount = 0;

            double lat;
            double lon;
            double elev = 0;

            String[] splitStr;

            Calendar c = Calendar.getInstance();
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
            Double dateS;
            Date date = null;

            boolean isEU50 = false;

            while ((line != null)) {
                if (lineCount == 1) {
                    if (!line.trim().equals("WGS 84")) {
                        if (line.trim().equals("European 1950")) {
                            isEU50 = true;
                        } else {
                            reader.close();
                            ErrorMsg = "Error: 'WGS 84' or 'European 1950' datum required. File datum: " + line.trim();
                            return ErrorMsg;
                        }
                    }
                }

                if ((lineCount > 5) && (line.contains(","))) {
                    splitStr = line.split(",");

                    boolean trackBreak = splitStr[2].equals("1") && (wayPoints.size() > 0);

                    lat = Double.parseDouble(splitStr[0]);
                    lon = Double.parseDouble(splitStr[1]);

                    if (isEU50) {
                        double[] coord = ConversionCoords.transEd50Wgs84(lon, lat);
                        lon = coord[0];
                        lat = coord[1];
                    }

                    elev = Double.parseDouble(splitStr[3]) * 0.3048; //Feets to meters

                    if (SetMilis) {
                        try {

                            dateS = Double.parseDouble(splitStr[4]);

                            c.setTime(sdf.parse("1899-12-30"));
                            c.add(Calendar.DATE, dateS.intValue());  // number of days to add
                            c.add(Calendar.SECOND, (int) ((dateS - dateS.intValue()) * 3600f * 24f));

                            date = c.getTime();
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
                                routeDesc += "\r\n Imported from Plt: " + file.getName() + ", Datum: European 1950";
                            else
                                routeDesc += "\r\n Imported from Plt: " + file.getName() + ", Datum: WGS 84";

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
                lineCount++;
            }

            reader.close();

            if (routeNumber > 0) {
                routeNumber++;
                routeName = routeName + " " + routeNumber;
            }

            if (wayPoints.size() > 2) {
                if (isEU50)
                    routeDesc += "\r\n Imported from Plt: " + file.getName() + ", Datum: European 1950";
                else
                    routeDesc += "\r\n Imported from Plt: " + file.getName() + ", Datum: WGS 84";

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
            Log.e("Failed in parsing PLT FILE", e);
            Imported = false;
            System.gc();
            ErrorMsg = "Error: " + e.getMessage();
            return ErrorMsg;
        }

        return "Done...";
    }
}


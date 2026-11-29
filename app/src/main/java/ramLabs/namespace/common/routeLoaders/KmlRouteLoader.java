package ramLabs.namespace.common.routeLoaders;

import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserFactory;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import ramLabs.namespace.common.engines.RouteManager;
import ramLabs.namespace.common.entities.Route;
import ramLabs.namespace.common.entities.WayPoint;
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

public class KmlRouteLoader extends RouteLoader {

    @Override
    protected String doInBackground(String... params) {
        // This pattern takes more than one param but we'll just use the
        // first
        try {

            Imported = false;
            Route route;

            File file = new File(params[0]);
            InputStream stream = new FileInputStream(file);

            XmlPullParserFactory parserCreator;

            parserCreator = XmlPullParserFactory.newInstance();

            XmlPullParser parser = parserCreator.newPullParser();

            // parser.setInput(text.openStream(), null);
            parser.setInput(stream, null);

            publishProgress("Parsing KML...");

            int parserEvent = parser.getEventType();

            double lat;
            double lon;
            double elev = 0;

            String routeName = file.getName().toLowerCase().replaceAll(".kml", "");
            String routeDesc = "";

            List<WayPoint> wayPoints = new ArrayList<>();

            String tag = "";
            String waypointsString = "";

            // Parse the XML returned on the network
            while (parserEvent != XmlPullParser.END_DOCUMENT) {
                switch (parserEvent) {
                    case XmlPullParser.START_TAG:

                        tag = parser.getName();

                        break;

                    case XmlPullParser.TEXT:

                        if (tag.compareTo("name") == 0) {
                            routeDesc = parser.getText();
//                            Log.i("RouteLoader", "--Route Desc = " + routeDesc );
                        }
                        if (tag.compareTo("coordinates") == 0) {

                            if (waypointsString.length() < parser.getText().length())
                                waypointsString = parser.getText();
                        }

                        break;
                }

                parserEvent = parser.next();
            }

            if (!waypointsString.equals("")) {
                Date date = new Date();
                date.setTime(0);

                String[] waypointsArr = waypointsString.split(" ");

                for (String waypointS : waypointsArr) {
                    String[] waypointArr = waypointS.split(",");
                    lat = Double.parseDouble(waypointArr[1]);
                    lon = Double.parseDouble(waypointArr[0]);
                    elev = Double.parseDouble(waypointArr[2]);
                    wayPoints = AddWaypoint(wayPoints, lat, lon, (int) elev, date);
                }
            }

            if (wayPoints.size() > 2) {
                routeDesc += "\r\n Imported from kml: " + file.getName();
                route = GetNewRoute(routeName, routeDesc, wayPoints);

                Imported = RouteManager.GetInstance().SaveRoute(route);
            } else {
                if (elev > 0)
                    ErrorMsg = "No valid waypoints loaded.";
                else
                    ErrorMsg = "No valid waypoints elevation.";
            }

            System.gc();

        } catch (Exception e) {
            Log.e("Failed in parsing KML", e);
            Imported = false;
            System.gc();
            ErrorMsg = "Error: " + e.getMessage();
            return ErrorMsg;
        }

        return "Done...";
    }
}


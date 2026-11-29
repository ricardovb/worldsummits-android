package ramLabs.namespace.common.routeLoaders;

import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserFactory;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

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

public class GpxRouteLoader extends RouteLoader {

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

            publishProgress("Parsing XML...");

            int parserEvent = parser.getEventType();

            double lat = 0;
            double lon = 0;
            double elev = 0;

            String routeName = "";
            String routeDesc = "";
            List<WayPoint> wayPoints = new ArrayList<>();

            SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault());
            String dateS;
            Date date = null;

            String tag = "";

            // Parse the XML returned on the network
            while (parserEvent != XmlPullParser.END_DOCUMENT) {
                switch (parserEvent) {
                    case XmlPullParser.START_TAG:

                        tag = parser.getName();

                        if (tag.compareTo("trkpt") == 0) {

                            lat = Double.parseDouble(parser.getAttributeValue(
                                    null, "lat"));
                            lon = Double.parseDouble(parser.getAttributeValue(
                                    null, "lon"));

                            //grade = Integer.parseInt(parser.getAttributeValue(
                            //        null, "grade"));

//                            Log.i("RouteLoader", "   trackpoint=" + pointCounter
//                                    + " latitude=" + lat + " longitude=" + lon);

                        }

//                        else if (tag.compareTo("wpt") == 0) {
//                            wptCounter++;
//                            lat = Double.parseDouble(parser.getAttributeValue(
//                                    null, "lat"));
//                            lon = Double.parseDouble(parser.getAttributeValue(
//                                    null, "lon"));
//                            //wptDescription = parser.getAttributeValue(null,
//                            //       "description");
//                            Log.i("RouteLoader", "   waypoint=" + wptCounter
//                                    + " latitude=" + lat + " longitude=" + lon
//                                    + " " + wptDescription);
//                        }
                        break;

                    case XmlPullParser.TEXT:

                        if (tag.compareTo("name") == 0) {
                            routeName = parser.getText();
//                            Log.i("RouteLoader", "--Route Name = " + routeName );
                        } else if (tag.compareTo("desc") == 0) {
                            routeDesc = parser.getText();
//                            Log.i("RouteLoader", "--Route Desc = " + routeDesc );
                        } else if (tag.compareTo("ele") == 0) {
                            elev = Double.parseDouble(parser.getText());
//                            Log.i("RouteLoader", "   Wpt Elev = " + elev );
                        } else if (tag.compareTo("time") == 0) {
                            if (SetMilis) {
                                try {
                                    dateS = parser.getText().replace("Z", "");
                                    //                        		Log.i("RouteLoader", " Trye Wpt Time = " + dateS );
                                    date = format.parse(dateS);
                                } catch (Exception e) {
                                    date = null;
                                    Log.d("Failed in parsing Time... " + e.getMessage());
                                }
                            }
                        }
                        break;

                    case XmlPullParser.END_TAG:

                        tag = parser.getName();

                        if ((tag.compareTo("trkpt") == 0) && (elev > 0))
                            wayPoints = AddWaypoint(wayPoints, lat, lon, (int) elev, date);

                        tag = "";
                        break;
                }

                parserEvent = parser.next();
            }

            if (wayPoints.size() > 2) {
                routeDesc += "\r\n Imported from gpx: " + file.getName();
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
            Log.e("Failed in parsing XML", e);
            Imported = false;
            System.gc();
            ErrorMsg = "Error: " + e.getMessage();
            return ErrorMsg;
        }

        return "Done...";
    }
}


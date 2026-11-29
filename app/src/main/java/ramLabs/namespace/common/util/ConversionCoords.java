package ramLabs.namespace.common.util;

/**
 * Uyility class to perform conversions between reference systems.
 *
 * @author vsanjaime
 * @author jsanz
 * @author jldominguez
 * @see es.prodevelop.geodetic.utils.conversion.Elipsoide
 * @see es.prodevelop.geodetic.utils.conversion.GeoUtils
 */
public class ConversionCoords {

    private static Elipsoide WGS84 = new Elipsoide(6378137.0, 1 / 298.257223563);
    private static Elipsoide ED50 = new Elipsoide(6378388.0, 1 / 297.0);

    /**
     * Default threshold for the Bessel algorithm of the Inverse Geodesy Problem
     */
    private static final double DEFAULT_THRESHOLD = Math.pow(10, (-10));

    /**
     * Maximum distance between to geodetic point to use get the UTM distance
     */
    //private static final double MAX_SPHER_DIST = 0;
    private static final double DEGREES_PER_RADIAN = 180.0 / Math.PI;


    /**
     * the attribute "hemisferio" shows the hemisfery,
     * initialized to North hemisfery.
     * North hemisfery = 1
     * South hemisfery = -1.
     */
    private static final byte hemisferio = 1;                   // Hemisferio NORTE  ********

    /**
     * Constructor:
     * a  Semimayor Axis in the ellipsoide (WGS84)
     * b  Semiminor Axis in the ellipsoide (WGS84)
     * Flattening in the ellipsoide (WGS84)
     * ep Second excentricity
     * ep2 Second excentricity ^2
     */
    private ConversionCoords() {
    }


    /**
     * This method makes the conversion between geodesic coordinates to
     * projected coordinates in a UTM zone forced
     *
     * @param lon        Geodesic longitude in decimals deegrees of the point
     * @param lat        Geodesic latitude in decimals deegrees of the point
     * @param husoforced UTM Zone forced
     * @return Array with two elements. X (UTM), Y (UTM)
     */
    public static double[] geo2utm(double lon, double lat, Elipsoide elip, int husoforced) {
        /* Elipsoide */

        double se2 = elip.getSe2();
        double c = elip.getC();

		/* Correccion de lon y lat por error */
        if (lon > 180) {
            lon = 180;
        }
        if (lon < -180) {
            lon = -180;
        }
        if (lat > 90) {
            lat = 90;
        }
        if (lat < -90) {
            lat = -90;
        }
		/* Transform to radians */
        double rlon = (lon * Math.PI) / 180.0;
        double rlat = (lat * Math.PI) / 180.0;
		/* Calculate the zone */
        String hus = Integer.toString(husoforced);
        double huso = Double.parseDouble(hus);
		/* average longitude of the zone */
        double lonmedia = (huso * 6.0) - 183;
		/* Angular distance between the point and the central meridian of the zone */
        double rilon = rlon - ((lonmedia * Math.PI) / 180.0);
		/*  Operations  */
        double A = (Math.cos(rlat)) * (Math.sin(rilon));
        double CC = (0.5) * (Math.log((1 + A) / (1 - A)));
        double n = (Math.atan((Math.tan(rlat)) / (Math.cos(rilon)))) - rlat;
        double v = (c * 0.9996) / Math.sqrt((1 + se2 * Math.pow(Math.cos(rlat), 2)));
        double S = (se2 * Math.pow(CC, 2) * Math.pow(Math.cos(rlat), 2)) / 2.0;
        double A1 = Math.sin(2 * rlat);
        double A2 = A1 * Math.pow(Math.cos(rlat), 2);
        double J2 = rlat + (A1 / 2);
        double J4 = (3 * J2 + A2) / 4;
        double J6 = (5 * J4 + A2 * Math.pow(Math.cos(rlat), 2)) / 3;
        double alfa = (3.0 / 4) * se2;
        double beta = (5.0 / 3) * Math.pow(alfa, 2);
        double gamma = (35.0 / 27) * Math.pow(alfa, 3);
        double B = 0.9996 * c * (rlat - (alfa * J2) + (beta * J4) - (gamma * J6));
        double x = CC * v * (1 + (S / 3)) + 500000;
        double y = n * v * (1 + S) + B;
		/* For latitudes in the south hemisfery */
        if (lat < 0) {
            y = y + 10000000;
        }
		/* Results = {X(UTM),Y(UTM),zone(UTM)} */
        double xy[] = new double[2];
        xy[0] = x;
        xy[1] = y;

        return xy;
    }

    /**
     * This method makes the conversion between geodesic coordinates to
     * projected coordinates in UTM
     *
     * @param lon Geodesic longitude in decimals deegrees of the point
     * @param lat Geodesic latitude in decimals deegrees of the point
     * @return Array with three elements. X (UTM), Y (UTM) and zone(UTM)
     */
    private static double[] geo2utm(double lon, double lat, Elipsoide elip) {
		/* Elipsoide */

        double se2 = elip.getSe2();
        double c = elip.getC();
		
		/* Correccion de lon y lat por error */
        if (lon > 180) {
            lon = 180;
        }
        if (lon < -180) {
            lon = -180;
        }
        if (lat > 90) {
            lat = 90;
        }
        if (lat < -90) {
            lat = -90;
        }
		/* Transform to radians */
        double rlon = (lon * Math.PI) / 180.0;
        double rlat = (lat * Math.PI) / 180.0;
		/* Calculate the zone */
        double hus = (lon / 6.0) + 31;
        double huso = Math.floor(hus);
		/* average longitude of the zone */
        double lonmedia = (huso * 6.0) - 183;
		/* Angular distance between the point and the central meridian of the zone */
        double rilon = rlon - ((lonmedia * Math.PI) / 180.0);
		/*  Operations  */
        double A = (Math.cos(rlat)) * (Math.sin(rilon));
        double CC = (0.5) * (Math.log((1 + A) / (1 - A)));
        double n = (Math.atan((Math.tan(rlat)) / (Math.cos(rilon)))) - rlat;
        double v = (c * 0.9996) / Math.sqrt((1 + se2 * Math.pow(Math.cos(rlat), 2)));
        double S = (se2 * Math.pow(CC, 2) * Math.pow(Math.cos(rlat), 2)) / 2.0;
        double A1 = Math.sin(2 * rlat);
        double A2 = A1 * Math.pow(Math.cos(rlat), 2);
        double J2 = rlat + (A1 / 2);
        double J4 = (3 * J2 + A2) / 4;
        double J6 = (5 * J4 + A2 * Math.pow(Math.cos(rlat), 2)) / 3;
        double alfa = (3.0 / 4) * se2;
        double beta = (5.0 / 3) * Math.pow(alfa, 2);
        double gamma = (35.0 / 27) * Math.pow(alfa, 3);
        double B = 0.9996 * c * (rlat - (alfa * J2) + (beta * J4) - (gamma * J6));
        double x = CC * v * (1 + (S / 3)) + 500000;
        double y = n * v * (1 + S) + B;
		/* For latitudes in the south hemisfery */
        if (lat < 0) {
            y = y + 10000000;
        }
		/* Results = {X(UTM),Y(UTM),zone(UTM)} */
        double xyh[] = new double[3];
        xyh[0] = x;
        xyh[1] = y;
        xyh[2] = huso;
        return xyh;
    }

    /**
     * This method makes the projected coordinates conversion in UTM
     * to geodetic coordenates in the north hemisfery
     *
     * @param x    (Coordinate X UTM)
     * @param y    (Coordinate Y UTM)
     * @param huso (Zone of the UTM projection system)
     * @return Array with two elements (longitude, latitude)
     */
    private double[] utm2geo(double x, double y, double huso, Elipsoide elip) {
        return Utm2geo(x, y, huso, elip);
    }

    /**
     * This method makes the projected coordinates conversion in UTM
     * to geodetic coordenates
     *
     * @param x    (Coordinate X UTM)
     * @param y    (Coordinate Y UTM)
     * @param huso (Zone of the UTM projection sistem)
     * @return (longitude, latitude)
     */
    private static double[] Utm2geo(double x, double y, double huso, Elipsoide elip) {
		
		/* Elipsoide */
        double se2 = elip.getSe2();
        double c = elip.getC();
		
		/* Delete the offset in the Xs*/
        x = x - 500000;
		/* Delete the offset of the coordenate Y for the south hemisfery */
        if ((int) ConversionCoords.hemisferio == -1) {
            y = y - 10000000.0;
        }
		/* average longitude of the zone */
        double lonmedia = (huso * 6) - 183.0;
		/* Operations */
        double fip = (y / (6366197.724 * 0.9996));
        double v = (c * 0.9996) / Math.sqrt((1 + se2 * Math.pow(Math.cos(fip), 2)));
        double aa = (x / v);
        double A1 = Math.sin(2 * fip);
        double A2 = A1 * Math.pow(Math.cos(fip), 2);
        double J2 = fip + (A1 / 2);
        double J4 = (3 * J2 + A2) / 4;
        double J6 = (5 * J4 + A2 * Math.pow(Math.cos(fip), 2)) / 3.0;
        double alfa = (3.0 / 4) * se2;
        double beta = (5.0 / 3) * Math.pow(alfa, 2);
        double gamma = (35.0 / 27) * Math.pow(alfa, 3);
        double B = 0.9996 * c * (fip - (alfa * J2) + (beta * J4) - (gamma * J6));
        double bb = (y - B) / v;
        double S = (se2 * Math.pow(aa, 2) * Math.pow(Math.cos(fip), 2)) / 2;
        double CC = aa * (1 - (S / 3.0));
        double n = (bb * (1.0 - S)) + fip;
        double sinh = (Math.pow(Math.E, CC) - Math.pow(Math.E, -(CC))) / 2.0;
        double ilam = Math.atan(sinh / Math.cos(n));
        double tau = Math.atan(Math.cos(ilam) * Math.tan(n));
        double gilam = (ilam * 180) / Math.PI;
        double lon = gilam + lonmedia;
        double lat = fip + (1 + se2 * (Math.pow(Math.cos(fip), 2)) - (3.0 / 2) * se2 * Math.sin(fip) * Math.cos(fip) * (tau - fip)) * (tau - fip);
        double glat = (lat * 180) / Math.PI;
		/* Results = {longitude,latitude} */
        double lonlat[] = new double[2];
        lonlat[0] = lon;
        lonlat[1] = glat;
        return lonlat;
    }


    /**
     * This method calculates the projected distance between two points in geodetic coordinates
     *
     * @param lon1 geodetic logitude in decimal deegrees of the initial point in WGS84
     * @param lat1 geodetic latitude in decimal deegrees of the initial point in WGS84
     * @param lon2 geodetic logitude in decimal deegrees of the final point in WGS84
     * @param lat2 geodetic latitude in decimal deegrees of the final point in WGS84
     * @return double UTM distance in metres between two projected points
     */
    public static double distanciaProj(double lon1, double lat1, double lon2, double lat2, Elipsoide elip) {
        double p1[] = new double[2];
        double p2[] = new double[2];
		/* Project to UTM both points */
        p1 = geo2utm(lon1, lat1, elip);
        p2 = geo2utm(lon2, lat2, elip);
		/* Calculate the distance */
        return Math.sqrt((Math.pow((p2[0] - p1[0]), 2)) + (Math.pow((p2[1] - p1[1]), 2)));
    }


    /**
     * IMPRECISA
     * Este mÃ©todo calcula un segundo punto a partir de un punto inicial y una distancia.
     * This method calculates a second point
     * This method calculates the distance in deegrees
     *
     * @param lon  geodetic logitude geodetic en grados decimales del punto origen en WGS84
     * @param lat  latitude geodetic en grados decimales del punto origen en WGS84
     * @param dist Distance in metres
     * @return Angulo en grados decimales desde el punto origen al punto destino
     */
    public double dist2gra(double lon, double lat, double dist, Elipsoide elip) {
        double p1[] = new double[2];
        double p2[] = new double[2];
        double p3[] = new double[2];

        p1 = ConversionCoords.geo2utm(lon, lat, elip);
        p2[0] = p1[0] + dist;
        p2[1] = p1[1];
        double huso = Math.floor((lon / 6) + 31);        // Calculo del huso, redondeando
        p3 = utm2geo(p2[0], p2[1], huso, elip);             // Conversio a coor geodeticas
        return Math.abs(lon - p3[0]);
    }

    /**
     * This method makes the coordinates conversion (geodetic --> tridimensional cartesian)
     *
     * @param lon  = longitude
     * @param lat  = latitude
     * @param elip = elipsode
     * @return double[] ={X, Y, Z}
     */
    private static double[] geotri(double lon, double lat, Elipsoide elip) {
        double[] radios = elip.radios(lat);
        double rn = radios[1];
        double rlon = lon * Math.PI / 180;
        double rlat = lat * Math.PI / 180;
        double xTri = (rn + (double) 0) * Math.cos(rlat) * Math.cos(rlon);
        double yTri = (rn + (double) 0) * Math.cos(rlat) * Math.sin(rlon);
        double a2 = Math.pow(elip.getA(), 2);
        double b2 = Math.pow(elip.getB(), 2);
        double zTri = ((b2 / a2) * rn + (double) 0) * Math.sin(rlat);

        return new double[]{xTri, yTri, zTri};
    }

    /**
     * This method makes the coordinates conversion (tridimensional cartesian --> geodetic)
     *
     * @param X
     * @param Y
     * @param Z
     * @param elip = elipsoide
     * @return double[] = {longitude, latitude, elipsoidal height}
     */
    private static double[] trigeo(double X, double Y, double Z, Elipsoide elip) {

        double p = Math.sqrt(Math.pow(X, 2) + Math.pow(Y, 2));
        double a = elip.getA();
        double b = elip.getB();
        double pe2 = elip.getPe2();
        double se2 = elip.getSe2();
        double tecta = Math.atan((Z * a) / (p * b));
        double numerador = Z + se2 * b * Math.pow(Math.sin(tecta), 3);
        double denominador = p - pe2 * a * Math.pow(Math.cos(tecta), 3);
        double latgeorad = Math.atan(numerador / denominador);
        double latgeo = latgeorad * 180 / Math.PI;
        double longeorad = 0;
        if (X > 0) {
            longeorad = Math.atan(Y / X);
        }
        if (X < 0 & Y > 0) {
            longeorad = Math.PI + Math.atan(Y / X);
        }
        if (X < 0 & Y < 0) {
            longeorad = -(Math.PI - Math.atan(Y / X));
        }
        if (X == 0 & Y > 0) {
            longeorad = Math.PI / 2;
        }
        if (X == 0 & Y < 0) {
            longeorad = -(Math.PI / 2);
        }
        if (X == 0 & Y == 0) {
            longeorad = 0;
        }

        double longeo = longeorad * 180 / Math.PI;

        double[] radios = elip.radios(latgeo);
        double rn = radios[1];
        double h = p / (Math.cos(latgeo) - rn);

        return new double[]{longeo, latgeo, h};
    }

    /**
     * This method makes the coordinates transformation between the ED50 elipsoide to WGS84.
     *
     * @param lon longitude
     * @param lat latitude
     * @return double[] = {longitude trans, latitude trans}
     */
    public static double[] transEd50Wgs84(double lon, double lat) {
        double xtransla = -181.5;
        double ytransla = -90.3;
        double ztransla = -187.2;

        double xrot = (0.144 / 3600.0) * Math.PI / 180.0;
        double yrot = (0.492 / 3600.0) * Math.PI / 180.0;
        double zrot = (-0.394 / 3600.0) * Math.PI / 180.0;
        double xrotn = (-0.144 / 3600.0) * Math.PI / 180.0;
        double yrotn = (-0.492 / 3600.0) * Math.PI / 180.0;
        double zrotn = (0.394 / 3600.0) * Math.PI / 180.0;

        double fscale = ((17.57) / 1000000.0);

        Elipsoide ed50 = getED50();
        Elipsoide wgs84 = getWGS84();

        double[] cTri = geotri(lon, lat, ed50);
        double x = cTri[0];
        double y = cTri[1];
        double z = cTri[2];
        double fx = fscale * x;
        double fy = fscale * y;
        double fz = fscale * z;
        double wx = zrot * y + yrotn * z;
        double wy = zrotn * x + xrot * z;
        double wz = yrot * x + xrotn * y;
        double Xtrans = x + (xtransla + fx + wx);
        double Ytrans = y + (ytransla + fy + wy);
        double Ztrans = z + (ztransla + fz + wz);

        return trigeo(Xtrans, Ytrans, Ztrans, wgs84);
    }


    /**
     * This method makes the coordinates transformation between the WGS84 elipsoide to ED50.
     *
     * @param lon longitude
     * @param lat latitude
     * @return double[] = {longitude trans, latitude trans}
     */
    public static double[] transWgs84Ed50(double lon, double lat) {
        double xtransla = 181.5;
        double ytransla = 90.3;
        double ztransla = 187.2;

        double xrot = (-0.144 / 3600.0) * Math.PI / 180.0;
        double yrot = (-0.492 / 3600.0) * Math.PI / 180.0;
        double zrot = (0.394 / 3600.0) * Math.PI / 180.0;
        double xrotn = (0.144 / 3600.0) * Math.PI / 180.0;
        double yrotn = (0.492 / 3600.0) * Math.PI / 180.0;
        double zrotn = (-0.394 / 3600.0) * Math.PI / 180.0;
        double fscale = ((-17.57) / 1000000.0);

        Elipsoide ed50 = getED50();
        Elipsoide wgs84 = getWGS84();

        double[] cTri = geotri(lon, lat, wgs84);
        double x = cTri[0];
        double y = cTri[1];
        double z = cTri[2];
        double fx = fscale * x;
        double fy = fscale * y;
        double fz = fscale * z;
        double wx = zrot * y + yrotn * z;
        double wy = zrotn * x + xrot * z;
        double wz = yrot * x + xrotn * y;
        double Xtrans = x + (xtransla + fx + wx);
        double Ytrans = y + (ytransla + fy + wy);
        double Ztrans = z + (ztransla + fz + wz);

        return trigeo(Xtrans, Ytrans, Ztrans, ed50);
    }

    public static double[] PIGbsl(double lon1_, double lat1_,
                                  double lon2_, double lat2_, Elipsoide elip) throws Exception {
        return PIGbsls(lon1_, lat1_, lon2_, lat2_, elip);
    }

    /**
     * geodetic Direct Problem. This method returns the distance between two points on the elipsoide.
     * Calculate the geodetic line between the two points.
     *
     * @param lon1_ longitude of the initial point
     * @param lat1_ latitude of the initial point
     * @param lon2_ longitude of the final point
     * @param lat2_ latitude of the final point
     * @param elip  Elipsoide
     * @return azimut1, azimut2, distance in meters
     * @throws Exception
     */
    private static double[] PIGbsls(double lon1_, double lat1_,
                                    double lon2_, double lat2_, Elipsoide elip) throws Exception {

        double _lon1 = lon1_;
        double _lon2 = lon2_;
        double _lat1 = lat1_;
        double _lat2 = lat2_;

        if (lon1_ == 0) _lon1 = 0.0000001;
        if (lon2_ == 0) _lon2 = 0.0000001;
        if (lat1_ == 0) _lat1 = 0.0000001;
        if (lat2_ == 0) _lat2 = 0.0000001;

        // ------------------------

        _lon1 = _lon1 * Math.PI / 180.0;
        _lat1 = _lat1 * Math.PI / 180.0;
        _lon2 = _lon2 * Math.PI / 180.0;
        _lat2 = _lat2 * Math.PI / 180.0;

        double a = elip.getA();
        double b = elip.getB();
        double e2 = elip.getPe2();
        double e4 = Math.pow(e2, b);
        double se = elip.getSe();
		
		/* sphere latitudes */
        double u1 = Math.atan(b / a * Math.tan(_lat1));
        double u2 = Math.atan(b / a * Math.tan(_lat2));
		
		/* initial data */
        double il = _lon2 - _lon1;
        double wt = il;
        double mas = (u1 + u2) / 2;
        double men = (u1 - u2) / 2;

        double w2;
        double g1;
        double g2;
        double a12;
        double a21;

        double M;
        double m;
        double sig;
        double t11;
        double t12;
        double t1;
        double t2;
        double w;
		
		/* iteration process */
        int ITERATIONS = 100;

        for (int i = 0; i < ITERATIONS; i++) {
            w2 = wt / 2;
            g1 = Math.cos(men) / (Math.sin(mas) * Math.tan(w2));
            g2 = Math.sin(men) / (Math.cos(mas) * Math.tan(w2));
            a12 = Math.atan(g1) + Math.atan(g2);
            a21 = Math.atan(g2) - Math.atan(g1) + Math.PI;

            while (a12 <= 0) {
                a12 += 2 * Math.PI;
            }
            while (a12 >= 2 * Math.PI) {
                a12 -= 2 * Math.PI;
            }
            while (a21 <= 0) {
                a21 += 2 * Math.PI;
            }
            while (a21 >= 2 * Math.PI) {
                a21 -= 2 * Math.PI;
            }

            M = Math.atan((Math.tan(u1)) / (Math.cos(a12)));
            m = Math.acos((Math.sin(u1)) / (Math.sin(M)));
            sig = Math.acos(Math.sin(u1) * Math.sin(u2) + Math.cos(u1) * Math.cos(u2) * Math.cos(wt));
            t11 = e2 / 8;
            t12 = e2 * Math.pow(Math.cos(m), 2) / 16;
            t1 = (e2 * Math.sin(m) * sig * (0.5 + t11 - t12));
            t2 = e4 * Math.sin(m) * (Math.pow(Math.cos(m), 2) * Math.sin(sig) * Math.cos(2 * M + sig)) / 16;
			
			/* Control del dominio del incremento de lon */

            w = (il > 0) ? il + t1 + t2 : il - (t1 - t2);
				
			/* Precision */
            double condi = Math.abs(wt - w);
            if (condi <= ConversionCoords.DEFAULT_THRESHOLD) {
                a21 = a21 + Math.PI;
				
				/* Control dominio azimut */
                if (a21 >= 2 * Math.PI) {
                    a21 -= 2 * Math.PI;
                }
				
				/* Calculo de la geodésica */

                double k = se * Math.cos(m);
                double tA = 1 + (Math.pow(k, 2) / 4 - 3 * Math.pow(k, 4) / 64);
                double tB = Math.pow(k, 2) / 4 - Math.pow(k, 4) / 16;
                double tC = Math.pow(k, 4) / 128;
                double s = tA * b * sig - tB * b * Math.sin(sig) * Math.cos(2 * M + sig) - tC * b * Math.sin(2 * sig) * Math.cos(4 * M + 2 * sig);

                return new double[]{a12, a21, s};
            } else {
                wt = w;
                // System.out.println("wt = " + wt);
            }
        }

        // No convergence. It may be because coordinate points
        // are equals or because they are at antipodes.
        final double LEPS = 1E-10;
        if (Math.abs(lon1_ - lon2_) <= LEPS && Math.abs(lat1_ - lat2_) <= LEPS) {
            return new double[]{0, 0, 0}; // Coordinate points are equals
        }
        if (Math.abs(lat1_) <= LEPS && Math.abs(lat2_) <= LEPS) {
            return new double[]{0, Math.PI, Math.abs(lon1_ - lon2_) * elip.getA()}; // Points are on the equator.
        }

        throw new Exception("No distance oould be calculated");
    }

    /**
     * Converts the given coordinates into the mercator projection
     *
     * @param lon  longitude
     * @param lat  latitude
     * @param elip the ellipsoid
     * @return the coordinates in the mercator projection
     */
    public static double[] geo2mercator(double lon, double lat, Elipsoide elip) {
		
		/* Elipsoide */
        double rlon = (lon * Math.PI) / 180.0;
        double rlat = (lat * Math.PI) / 180.0;
        double a = elip.getA();

        double x = a * rlon;
        double ep2 = elip.getPe2();

        double sl = Math.sin(rlat);
        double tl = (1 + sl) / (1 - sl);
        double y = Math.pow(((1 - (Math.sqrt(ep2) * sl)) / (1 +
                (Math.sqrt(ep2) * sl))), (Math.sqrt(ep2)));
        y = a / 2 * (Math.log(tl * y));
        return new double[]{x, y};
    }

    /**
     * Converts the given coordinates into the Mercator projection (whole world)
     *
     * @param lon longitude
     * @param lat latitude
     * @return the coordinates in the Mercator projection.
     * The unit is the equatorian degree
     */
    public static double[] newgeo2mercator(double lon, double lat) {

        double rlat = lat / DEGREES_PER_RADIAN;

        double y = 0.5 * Math.log((1 + Math.sin(rlat)) / (1 - Math.sin(rlat)));
        // double y = 0.5 *
        // Math.atan(sinh(rlat));
        // double y = Math.log(Math.tan(phi) + sec(phi));

        return new double[]{
                lon,
                DEGREES_PER_RADIAN * y};
    }

    public static double[] newmercator2geo(double lon, double lat) {

        double rlat = lat / DEGREES_PER_RADIAN;

        double y = 2.0 * Math.atan(Math.exp(rlat)) - 0.5 * Math.PI;
        // double y = 0.5 *
        // Math.atan(sinh(rlat));
        // double y = Math.log(Math.tan(phi) + sec(phi));

        return new double[]{
                lon,
                DEGREES_PER_RADIAN * y};
    }




    //ELIPSOIDE DECLARATIONS -----------------

    public static class Elipsoide {

        /**
         * Semimayor Axis
         */
        private final double a;
        /**
         * Flattening
         */
        private final double f;
        /**
         * Semiminor Axis
         */
        private final double b;
        /**
         * First Excentricity
         */
        private final double pe;
        /**
         * First Excentricity ^2
         */
        private final double pe2;
        /**
         * Second Excentricity
         */
        private final double se;
        /**
         * Second Excentricity ^2
         */
        private final double se2;
        /**
         * Radio de curvatura polar
         */
        private final double c;


        /**
         * Constructor
         *
         * @param _a Semimayor Axis elipsoide
         * @param _f Flattening elipsoide
         */
        public Elipsoide(double _a, double _f) {
            this.a = _a;
            this.f = _f;

            b = a * (1 - f);
            pe = Math.sqrt(((Math.pow(a, 2)) - (Math.pow(b, 2))) / ((Math.pow(a, 2))));
            se = Math.sqrt(((Math.pow(a, 2)) - (Math.pow(b, 2))) / ((Math.pow(b, 2))));
            pe2 = Math.pow(pe, 2);
            se2 = Math.pow(se, 2);
            c = (Math.pow(a, 2)) / b;
        }


        /**
         * @param lat = latitude
         * @return double[] = {rm, rn, rg}
         */
        public double[] radios(double lat) {

            double rlat = lat * Math.PI / 180;
            double denomin = (1 - pe2 * (Math.pow(Math.sin(rlat), 2)));
        /* radio meridiano*/
            double rm = (a * (1 - pe2)) / (Math.pow(denomin, 1.5));
        /* radio primer vertical*/
            double rn = a / (Math.sqrt(denomin));
		/* radio gaussiano */
            double rg = Math.sqrt(rm * rn);

            return new double[]{rm, rn, rg};

        }

        /**
         * Get Semimayor Axis
         */
        public double getA() {
            return a;
        }

        /**
         * Get Semiminor Axis
         */
        public double getB() {
            return b;
        }

        /**
         * Get Flattening
         */
        public double getF() {
            return f;
        }

        /**
         * Get First Excentricity
         */
        public double getPe() {
            return pe;
        }

        /**
         * Get First Excentricity ^2
         */
        public double getPe2() {
            return pe2;
        }

        /**
         * Get Second Excentricity
         */
        public double getSe() {
            return se;
        }

        /**
         * Get Second Excentricity ^2
         */
        public double getSe2() {
            return se2;
        }

        /**
         * Get Radio de curvatura polar
         */
        public double getC() {
            return c;
        }

    }

    public static Elipsoide getED50() {
        return ED50;
    }

    public static Elipsoide getWGS84() {
        return WGS84;
    }
}

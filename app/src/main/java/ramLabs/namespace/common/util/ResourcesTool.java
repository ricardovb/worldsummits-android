package ramLabs.namespace.common.util;

public class ResourcesTool {

    public static ResourcesTool Instance;

    //General bmps
    public int icon;

    //POI MGR Bitmaps
    public int downarrow;
    public int downarrowred;
    public int downarrowblue;
    public int downarrowlightblue;
    public int refugiocuidado;
    public int refugiolibre;
    public int vivaccubierto;
    public int vivac;
    public int fuente;
    public int accomplished;
    public int danger;
    public int parking;
    public int camping;
    public int mountain;
    public int collado;
    public int mirador;
    public int puente;
    public int cruce;
    public int informacion;

    //Custom panel view
    public int compass;
    public int zoom_slider;
    public int zoom_in;
    public int zoom_pointer;
    public int menubutton;
    public int camera;
    public int mapa;
    public int adjustarrows;
    public int adjust;
    public int adjustsetted;
    public int saveadjust;
    public int canceladjust;
    public int resetadjust;
    public int rotatescreen;
    public int batterysave;
    public int batterysave_enabled;
    public int poilist;
    public int searchpoi;

    //TEXTS
    public int app_name;
    public int app_cust_panel_view_altitudetxt;
    public int photo_folder;
    public int routenavigatoractivity_distance;
    public int routenavigatoractivity_continuewalking;
    public int routenavigatoractivity_turnleft;
    public int routenavigatoractivity_turnright;
    public int routenavigatoractivity_routestart;
    public int app_cust_panel_view_calibratingtxt;
    public int app_cust_panel_view_calibratehelptxt;

    public static void Init(int icon, //MUST CALL RESOUSCE TOOLS CONSTRUCTOR ON INIT ACTIVITIES.
                            int downarrow,
                            int downarrowred,
                            int downarrowblue,
                            int downarrowlightblue,
                            int refugiocuidado,
                            int refugiolibre,
                            int vivaccubierto,
                            int vivac,
                            int fuente,
                            int accomplished,
                            int danger,
                            int parking,
                            int camping,
                            int mountain,
                            int collado,
                            int mirador,
                            int puente,
                            int cruce,
                            int informacion,
                            int compass,
                            int zoom_slider,
                            int zoom_in,
                            int zoom_pointer,
                            int menubutton,
                            int camera,
                            int mapa,
                            int adjustarrows,
                            int adjust,
                            int adjustsetted,
                            int saveadjust,
                            int canceladjust,
                            int resetadjust,
                            int rotatescreen,
                            int batterysave,
                            int batterysave_enabled,
                            int poilist,
                            int searchpoi,
                            int app_name,
                            int app_cust_panel_view_altitudetxt,
                            int photo_folder,
                            int routenavigatoractivity_distance,
                            int routenavigatoractivity_continuewalking,
                            int routenavigatoractivity_turnleft,
                            int routenavigatoractivity_turnright,
                            int routenavigatoractivity_routestart,
                            int app_cust_panel_view_calibratingtxt,
                            int app_cust_panel_view_calibratehelptxt
    ) {

        // Set Instance
        Instance = new ResourcesTool();

        //General bmps
        Instance.icon = icon;

        //POI MGR Bitmaps
        Instance.downarrow = downarrow;
        Instance.downarrowred = downarrowred;
        Instance.downarrowblue = downarrowblue;
        Instance.downarrowlightblue = downarrowlightblue;
        Instance.refugiocuidado = refugiocuidado;
        Instance.refugiolibre = refugiolibre;
        Instance.vivaccubierto = vivaccubierto;
        Instance.vivac = vivac;
        Instance.fuente = fuente;
        Instance.accomplished = accomplished;
        Instance.danger = danger;
        Instance.parking = parking;
        Instance.camping = camping;
        Instance.mountain = mountain;
        Instance.collado = collado;
        Instance.mirador = mirador;
        Instance.puente = puente;
        Instance.cruce = cruce;
        Instance.informacion = informacion;

        //Custom panel view
        Instance.compass = compass;
        Instance.zoom_slider = zoom_slider;
        Instance.zoom_in = zoom_in;
        Instance.zoom_pointer = zoom_pointer;
        Instance.menubutton = menubutton;
        Instance.camera = camera;
        Instance.mapa = mapa;
        Instance.adjustarrows = adjustarrows;
        Instance.adjust = adjust;
        Instance.adjustsetted = adjustsetted;
        Instance.saveadjust = saveadjust;
        Instance.canceladjust = canceladjust;
        Instance.resetadjust = resetadjust;
        Instance.rotatescreen = rotatescreen;
        Instance.batterysave = batterysave;
        Instance.batterysave_enabled = batterysave_enabled;
        Instance.poilist = poilist;
        Instance.searchpoi = searchpoi;

        //Texts
        Instance.app_name = app_name;
        Instance.app_cust_panel_view_altitudetxt = app_cust_panel_view_altitudetxt;
        Instance.photo_folder = photo_folder;
        Instance.routenavigatoractivity_distance = routenavigatoractivity_distance;
        Instance.routenavigatoractivity_continuewalking = routenavigatoractivity_continuewalking;
        Instance.routenavigatoractivity_turnleft = routenavigatoractivity_turnleft;
        Instance.routenavigatoractivity_turnright = routenavigatoractivity_turnright;
        Instance.routenavigatoractivity_routestart = routenavigatoractivity_routestart;
        Instance.app_cust_panel_view_calibratingtxt = app_cust_panel_view_calibratingtxt;
        Instance.app_cust_panel_view_calibratehelptxt = app_cust_panel_view_calibratehelptxt;
    }
}

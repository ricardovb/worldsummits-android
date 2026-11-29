package ramLabs.namespace.common.engines;

import android.content.SharedPreferences;
import android.os.Handler;

import ramLabs.namespace.common.util.Log;
import worldsummits.ramLabs.namespace.WSApplication;

public class WorldSummitsAPI {

    private static WorldSummitsAPI _instance;

    public String Ticket = "";
    public String Password = "";

    private Handler wsApiHandler = new Handler();

    private WorldSummitsAPI() {
        LoadFromLocal();
        SetTicket(Ticket);
    }

    public static WorldSummitsAPI GetInstance() {
        if (_instance == null)
            _instance = new WorldSummitsAPI();

        return _instance;
    }

    public void SetTicket(String ticket) {
        if ((ticket != null) && (!ticket.equals(""))) {
            Ticket = ticket;

            AscendedPoisManager.GetInstance().Refresh(Ticket);
            ExpansionsManager.getInstance(wsApiHandler).refresh(Ticket);
            NotificationsManager.GetInstance().Refresh(Ticket);

            SaveOnLocal();
        }
    }

    public void RefreshTicket(String ticket) {
        AscendedPoisManager.GetInstance().Clear();
        ExpansionsManager.getInstance(wsApiHandler).clear();
        NotificationsManager.GetInstance().Clear();
        SetTicket(ticket);
    }

    public boolean IsLogged() {
        return (Ticket != null) && (!Ticket.equals(""));
    }

    public void SetPassword(String password) {
        if ((password != null) && (!password.equals(""))) {
            if (password.equals("#CLEARPASSWORD#"))
                Password = "";
            else
                Password = password;

            SaveOnLocal();
        }
    }

    public void ConnectHandler(Handler handler) {
        wsApiHandler = handler;
    }

    private void SaveOnLocal() {
        try {
            SharedPreferences.Editor editor = WSApplication.AppSharedPrefs.edit();

            editor.putString("ticket", Ticket);
            editor.putString("password", Password);

            editor.apply();
        } catch (Exception ex) {
            Log.e("SaveOnLocal Error: ", ex);
        }
    }

    public void LoadFromLocal() {
        try {
            Ticket = WSApplication.AppSharedPrefs.getString("ticket", Ticket);
            Password = WSApplication.AppSharedPrefs.getString("password", Password);
        } catch (Exception ex) {
            Log.e("LoadFromLocal Error: ", ex);
        }
    }
}
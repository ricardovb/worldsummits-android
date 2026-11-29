package ramLabs.namespace.common.engines;

import android.os.AsyncTask;
import android.os.Handler;
import android.os.Message;

import java.lang.ref.WeakReference;
import java.util.Calendar;

public class NotificationsManager {

    private long _lastNotifications_Refresh = 0;
    private GetUnreadedNotificationsHandler getUnreadedNotificationsHandler;

    public static int UnreadedNotificationsCount = 0;
    public static boolean ShowedUnreadedNotificationsDialog = false;

    private static NotificationsManager _instance = null;

    public static NotificationsManager GetInstance() {
        if (_instance == null)
            _instance = new NotificationsManager();

        return _instance;
    }

    public void Refresh(String ticket) {
        try {
            if ((_lastNotifications_Refresh + 1800000) < Calendar.getInstance().getTimeInMillis()) {
                if ((ticket != null) && (!ticket.equals(""))) {
                    if (getUnreadedNotificationsHandler == null)
                        getUnreadedNotificationsHandler = new GetUnreadedNotificationsHandler(this);

                    GetUnreadedNotificationsTask getUnreadedNotificationsTask = new GetUnreadedNotificationsTask(ticket, getUnreadedNotificationsHandler);
                    getUnreadedNotificationsTask.executeOnExecutor(AsyncTask.THREAD_POOL_EXECUTOR);
                }
            }
        } catch (Exception ex) {
            //Log.e(TAG, "Error on ReloadUserExpansions,  " + ex.getMessage());
        }
    }

    public void Clear() {
        _lastNotifications_Refresh = 0;
    }

    private void SetUserUnreadedNotifications() {
        try {

            _lastNotifications_Refresh = Calendar.getInstance().getTimeInMillis();

            if (GetUnreadedNotificationsTask.UnreadedNotificationsCount > 0) {
                if (GetUnreadedNotificationsTask.UnreadedNotificationsCount > UnreadedNotificationsCount)
                    ShowedUnreadedNotificationsDialog = false;

                UnreadedNotificationsCount = GetUnreadedNotificationsTask.UnreadedNotificationsCount;
            }

        } catch (Exception ex) {
            //Log.e(TAG, "Error on SetUserUnreadedNotifications,  " + ex.getMessage());
        }
    }

    static class GetUnreadedNotificationsHandler extends Handler {
        private final WeakReference<NotificationsManager> mThis;

        GetUnreadedNotificationsHandler(NotificationsManager _this) {
            mThis = new WeakReference<>(_this);
        }

        @Override
        public void handleMessage(Message msg) {
            try {
                NotificationsManager _this = mThis.get();
                if (_this != null) {

                    if (msg.what == 0) {
                        _this.SetUserUnreadedNotifications();
                    }

                }
            } catch (Exception ex) {
                //Log.e(TAG, "GetUnreadedNotificationsHandler handleMessage error: " + ex.getMessage());
            }
        }
    }
}

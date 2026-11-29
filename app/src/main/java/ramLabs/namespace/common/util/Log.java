package ramLabs.namespace.common.util;

import android.os.Environment;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

import worldsummits.ramLabs.namespace.Consts;
import worldsummits.ramLabs.namespace.WSApplication;

public class Log {

    private static boolean Enabled = false;
    private static int LogFileLevel = 3;
    private static String LOG_LOCATION = "";
    private static String tmpData = "";

    public static void Prepare() {
        try {
            Enabled = false;
            LOG_LOCATION = (new File(Environment.getExternalStorageDirectory(), WSApplication.AppContext.getString(ResourcesTool.Instance.photo_folder) + "/Logs")).getAbsolutePath();

            final File sddir = new File(LOG_LOCATION);
            if (sddir.exists()) {
                String LogFileLevelStr = FileTools.readTextFile(LOG_LOCATION + "/LogFileLevel.cfg").trim().replace("\n", "").replace("\r", "").replace("\t", "");
                if (!LogFileLevelStr.equals(""))
                    LogFileLevel = Integer.parseInt(LogFileLevelStr);

                Enabled = true;
            }
        } catch (Exception ex) {
            Enabled = false;
            LOG_LOCATION = "";
            android.util.Log.e(Consts.LOG_TAG, ex.getMessage());
        }
    }

    public static void e(String msg, OutOfMemoryError ex) {
        if (!Enabled)
            return;

        msg = msg + "\n OutOfMemoryError: " + ex.getMessage();

        Log.e(msg);
    }

    public static void e(String msg, Exception ex) {
        if (!Enabled)
            return;

        msg = msg + "\n" + ex.getMessage() + "\n" + StackTraceToString(ex);

        Log.e(msg);
    }

    public static void e(String msg) {
        if (!Enabled)
            return;

        android.util.Log.e(Consts.LOG_TAG, msg);

        if (LogFileLevel < 4)
            LogToFile("ERROR", msg);
    }

    public static void w(String msg) {
        if (!Enabled)
            return;

        android.util.Log.w(Consts.LOG_TAG, msg);

        if (LogFileLevel < 3)
            LogToFile("WARN", msg);
    }

    public static void i(String msg) {
        if (!Enabled)
            return;

        android.util.Log.i(Consts.LOG_TAG, msg);

        if (LogFileLevel < 2)
            LogToFile("INFO", msg);
    }

    public static void d(String msg) {
        if (!Enabled)
            return;

        android.util.Log.d(Consts.LOG_TAG, msg);

        if (LogFileLevel < 1)
            LogToFile("DEBUG", msg);
    }

    private static String StackTraceToString(Exception ex) {
        String result = ex.toString() + "\n";
        StackTraceElement[] trace = ex.getStackTrace();
        for (StackTraceElement aTrace : trace) {
            result += aTrace.toString() + "\n";
        }
        return result;
    }

    private static void LogToFile(String level, String msg) {
        try {
            tmpData += new SimpleDateFormat("dd/MM/yyyy HH:mm:ss.SSS", Locale.getDefault()).format(Calendar.getInstance().getTime()) + " - " + level + ": " + msg + "\r\n";

            if ((tmpData.length() > 512) || (level.equals("ERROR"))) {
                // Some constants
                final String filepath = LOG_LOCATION + "/debug.log";

                FileTools.MoveToOlderFile(filepath, LOG_LOCATION + "/debug" + new SimpleDateFormat("dd_MM_yyyy_HH_mm_ss", Locale.getDefault()).format(Calendar.getInstance().getTime()) + ".log");

                String prevText = FileTools.readTextFile(filepath);

                prevText += tmpData;
                tmpData = "";

                FileTools.writeTextFile(prevText, filepath);
            }
        } catch (OutOfMemoryError ex) {
            android.util.Log.e(Consts.LOG_TAG, ex.getMessage());
        } catch (Exception ex) {
            android.util.Log.e(Consts.LOG_TAG, ex.getMessage());
        }
    }
}

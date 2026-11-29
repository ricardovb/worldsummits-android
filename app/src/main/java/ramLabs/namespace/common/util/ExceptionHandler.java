package ramLabs.namespace.common.util;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Environment;

import com.google.android.gms.analytics.HitBuilders;
import com.google.android.gms.analytics.Tracker;

import java.io.File;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

import ramLabs.namespace.common.camera.Preview;
import worldsummits.ramLabs.namespace.Consts;
import worldsummits.ramLabs.namespace.MainActivity;
import worldsummits.ramLabs.namespace.WSApplication;

public class ExceptionHandler implements
        java.lang.Thread.UncaughtExceptionHandler {
    private final Activity myContext;
    private final Context svcContext;

    public ExceptionHandler(Activity context) {
        myContext = context;
        svcContext = null;
    }

    public ExceptionHandler(Context context) {
        myContext = null;
        svcContext = context;
    }

    public void uncaughtException(Thread thread, Throwable exception) {

        Preview.ForceClose();

        StringWriter stackTrace = new StringWriter();
        exception.printStackTrace(new PrintWriter(stackTrace));
        StringBuilder errorReport = new StringBuilder();
        errorReport.append("************ CAUSE OF ERROR ************\n\n");
        errorReport.append("- DATE: ").append(new SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault()).format(Calendar.getInstance().getTime())).append("\n\n");
        errorReport.append(stackTrace.toString());

        errorReport.append("\n************ DEVICE INFORMATION ***********\n");
        errorReport.append("Brand: ");
        errorReport.append(Build.BRAND);
        String LINE_SEPARATOR = "\n";
        errorReport.append(LINE_SEPARATOR);
        errorReport.append("Device: ");
        errorReport.append(Build.DEVICE);
        errorReport.append(LINE_SEPARATOR);
        errorReport.append("Model: ");
        errorReport.append(Build.MODEL);
        errorReport.append(LINE_SEPARATOR);
        errorReport.append("Id: ");
        errorReport.append(Build.ID);
        errorReport.append(LINE_SEPARATOR);
        errorReport.append("Product: ");
        errorReport.append(Build.PRODUCT);
        errorReport.append(LINE_SEPARATOR);
        errorReport.append("\n************ FIRMWARE ************\n");
        errorReport.append("SDK: ");
        errorReport.append(Build.VERSION.SDK);
        errorReport.append(LINE_SEPARATOR);
        errorReport.append("Release: ");
        errorReport.append(Build.VERSION.RELEASE);
        errorReport.append(LINE_SEPARATOR);
        errorReport.append("Incremental: ");
        errorReport.append(Build.VERSION.INCREMENTAL);
        errorReport.append(LINE_SEPARATOR);

        android.util.Log.e(Consts.LOG_TAG, errorReport.toString());

        try {
            Tracker gaTracker = WSApplication.getApplication().getDefaultTracker();
            gaTracker.send(new HitBuilders.EventBuilder()
                    .setCategory("uncaughtException")
                    .setAction(stackTrace.toString())
                    .build());
        } catch (Exception ignored) {
        }

        if (myContext != null) {
            if (WSApplication.getStartupMillis() + 5000 < Calendar.getInstance().getTimeInMillis()) {
                Intent intent = new Intent(myContext, MainActivity.class);
                intent.putExtra("error", errorReport.toString());
                myContext.startActivity(intent);
            }
        } else {
            try {
                // Some constants
                final String photo_folder = svcContext.getString(ResourcesTool.Instance.photo_folder);
                if ((photo_folder == null) || photo_folder.isEmpty())
                    return;

                final String LOG_LOCATION = (new File(Environment.getExternalStorageDirectory(), photo_folder)).getAbsolutePath();

                final File sddir = new File(LOG_LOCATION);
                if (!sddir.exists()) {
                    sddir.mkdirs();
                }

                if (!sddir.exists()) {

                    final String filepath = LOG_LOCATION + "/crashes.log";

                    FileTools.MoveToOlderFile(filepath, LOG_LOCATION + "/crashes" + new SimpleDateFormat("dd_MM_yyyy_HH_mm_ss", Locale.getDefault()).format(Calendar.getInstance().getTime()) + ".log");

                    String prevText = FileTools.readTextFile(filepath);

                    prevText += errorReport.toString() + "\r\n";

                    FileTools.writeTextFile(prevText, filepath);
                }
            } catch (Exception ignored) {
            }
        }

        android.os.Process.killProcess(android.os.Process.myPid());
        System.exit(10);
    }

}
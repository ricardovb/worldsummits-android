package worldsummits.ramLabs.namespace;

import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.DialogInterface;
import android.content.Intent;
import android.location.Location;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.view.View.OnClickListener;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

import ramLabs.namespace.common.engines.location.PointOfInterestMgr;
import ramLabs.namespace.common.entities.PointOfInterest;
import ramLabs.namespace.common.util.ExceptionHandler;
import ramLabs.namespace.common.util.LocationTools;
import ramLabs.namespace.common.util.Log;
import worldsummits.ramLabs.namespace.mvp.views.activities.BaseActivity;

public class ShareLocationActivity extends BaseActivity {

    public static Location location;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Thread.setDefaultUncaughtExceptionHandler(new ExceptionHandler(this));

        setContentView(R.layout.share_location);

        findViewById(R.id.buttonSendWarnLocation).setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                ShowShareLocationMsg();
            }
        });

        findViewById(R.id.buttonExportLocation).setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                ExportLocation();
            }
        });

        findViewById(R.id.buttonImportLocation).setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                ShowImportLocationMsg();
            }
        });

        // SOSFlashlight clickables
        findViewById(R.id.sosButton).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                showSOSFlashlightOnGPlay();
            }
        });
        findViewById(R.id.sosText).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                showSOSFlashlightOnGPlay();
            }
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        try {

            if (location == null)
                ShowAutoActivity(true);

        } catch (Exception ex) {
            Log.e("Error on onResume, err: ", ex);
        }
    }

    private void ShowAutoActivity(boolean useLastKnowLocation) {
        try {
            SetLocationGPSActivity.KeepAlive = false;
            SetLocationGPSActivity.UseLastKnowLocation = useLastKnowLocation;
            Intent showAutoIntent = new Intent(getBaseContext(),
                    SetLocationGPSActivity.class);
            startActivityForResult(showAutoIntent, 0);
        } catch (Exception ex) {
            Log.e("Error on ShowAutoActivity, err: ", ex);
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode,
                                    Intent intent) {
        try {
            super.onActivityResult(requestCode, resultCode, intent);

            //Log.i(TAG, "Activity Result, requestCode: " + requestCode+ ", resultCode: " + resultCode);

            switch (requestCode) {
                case 0:

                    if (SetLocationGPSActivity.Location != null)
                        location = SetLocationGPSActivity.Location;
                    else
                        finish();

                    SetLocationGPSActivity.KeepAlive = true;

                    System.gc();

                    break;
            }
        } catch (Exception ex) {
            Log.e("Error on OnActivityResult, ", ex);
        }
    }

    private void ShowShareLocationMsg() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle(getString(R.string.sharelocation_title));

        // Set up the input
        final EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_TEXT);
        input.setSingleLine(false);
        input.setImeOptions(EditorInfo.IME_FLAG_NO_ENTER_ACTION);
        input.setText(getString(R.string.sharelocation_msg));
        builder.setView(input);

        // Set up the buttons
        builder.setPositiveButton(getString(R.string.routenavigatoractivity_sharelocation), new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                ShowShareLocation(input.getText().toString());
            }
        });
        builder.setNegativeButton(android.R.string.cancel, new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                dialog.cancel();
            }
        });

        builder.show();
    }

    private void ShowShareLocation(String message) {

        //Launch share dialog
        Intent share = new Intent(android.content.Intent.ACTION_SEND);
        share.setType("text/plain");
        share.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);

        // Add data to the intent, the receiving app will decide
        // what to do with it.
        share.putExtra(Intent.EXTRA_SUBJECT, message);

        String locationText = message + "\nlatitude: " + location.getLatitude() + " / " + Location.convert(location.getLatitude(), Location.FORMAT_SECONDS)
                + "\nLongitude: " + location.getLongitude() + " / " + Location.convert(location.getLongitude(), Location.FORMAT_SECONDS)
                + "\nAltitude: " + ((location.hasAltitude()) ? (int) location.getAltitude() + " meters" : "Not available") + "\nAccuraccy:" + ((location.hasAccuracy()) ? (int) location.getAccuracy() + " meters" : "Not available") + "\nDate: " + new SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault()).format(Calendar.getInstance().getTime()) + "\nWorldSummits Exported Location:\n" + LocationTools.LocationToJson(location);
        share.putExtra(Intent.EXTRA_TEXT, locationText);

        startActivity(Intent.createChooser(share, getString(R.string.routenavigatoractivity_sharelocation)));
    }

    private void ExportLocation() {

        //Launch share dialog
        Intent share = new Intent(android.content.Intent.ACTION_SEND);
        share.setType("text/plain");
        share.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);

        // Add data to the intent, the receiving app will decide
        // what to do with it.
        share.putExtra(Intent.EXTRA_SUBJECT, "WorldSummits Exported Location:");
        share.putExtra(Intent.EXTRA_TEXT, "WorldSummits Exported Location:\n" + LocationTools.LocationToJson(location));

        startActivity(Intent.createChooser(share, getString(R.string.routenavigatoractivity_sharelocation)));
    }

    private void ShowImportLocationMsg() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("¿WorldSummits Exported Location?");

        // Set up the input
        final EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_TEXT);
        input.setSingleLine(false);
        input.setHint("{\"latitude\":41.50300,\"Longitude\":-3.97000,\"Altitude\":800.0,\"Accuraccy\":3.0}");
        input.setImeOptions(EditorInfo.IME_FLAG_NO_ENTER_ACTION);
        input.setText("");
        builder.setView(input);

        // Set up the buttons
        builder.setPositiveButton(getString(R.string.disclaimer_activity_btncontinue), new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                ShowImportLocationMsg2(input.getText().toString());
            }
        });
        builder.setNegativeButton(android.R.string.cancel, new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                dialog.cancel();
            }
        });

        builder.show();
    }

    private void ShowImportLocationMsg2(final String loc_Text) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("¿Imported location POI Name?");

        // Set up the input
        final EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_TEXT);
        input.setSingleLine(false);
        input.setImeOptions(EditorInfo.IME_FLAG_NO_ENTER_ACTION);
        input.setText("Imported location");
        builder.setView(input);

        // Set up the buttons
        builder.setPositiveButton(getString(R.string.sharelocation_import_btn), new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {

                try {
                    String poiID = java.util.UUID.randomUUID().toString();
                    Location loc = LocationTools.JsonToLocation(loc_Text);

                    if (loc.getAltitude() < 0)
                        loc.setAltitude(location.getAltitude());

                    PointOfInterest suggestedPoi = new PointOfInterest(poiID, input.getText().toString().trim(), loc.getLatitude(), loc.getLongitude(), (int) loc.getAltitude(), 8);
                    suggestedPoi.IsNew = true;
                    suggestedPoi.IsSuggested = true;
                    suggestedPoi.IsPublic = false;

                    PointOfInterestMgr.GetInstance().AddSuggestedPoi(suggestedPoi);
                    Toast.makeText(ShareLocationActivity.this, "IMPORTED!! ", Toast.LENGTH_LONG).show();
                    finish();

                } catch (Exception ex) {
                    Toast.makeText(ShareLocationActivity.this, "IMPORT ERROR!!", Toast.LENGTH_LONG).show();
                    Log.e("Error on while importing, ", ex);
                }
            }
        });
        builder.setNegativeButton(android.R.string.cancel, new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                dialog.cancel();
            }
        });

        builder.show();
    }

    private void showSOSFlashlightOnGPlay() {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=com.ramlabs.sosflashlight")));
        } catch (ActivityNotFoundException anfe) {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=com.ramlabs.sosflashlight")));
        }
    }
}

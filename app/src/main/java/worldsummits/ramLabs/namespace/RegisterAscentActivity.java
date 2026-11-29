package worldsummits.ramLabs.namespace;

import android.content.Intent;

import ramLabs.namespace.common.engines.WorldSummitsAPI;
import ramLabs.namespace.common.entities.Ascent;

//import android.util.Log;

public class RegisterAscentActivity extends WebActivity {

    public static Ascent currentAscent;

    @Override
    public void ConnectionErrorClicked() {
        ShowPendingAscents();
        finish();
    }

    @Override
    public void loadUrl() {
        webView.loadUrl(Consts.NAMESPACE + getString(R.string.app_ascent_url, WorldSummitsAPI.GetInstance().Ticket, currentAscent.Id, currentAscent.PointId, currentAscent.Milis));
    }

    private void ShowPendingAscents() {
        try {
            Intent pendingAscentActivity = new Intent(getBaseContext(), AscentsActivity.class);
            startActivityForResult(pendingAscentActivity, 1);
        } catch (Exception ex) {
            //Log.e(TAG, "Error on ShowPendingAscents,  " + ex.getMessage());
        }
    }

}

package worldsummits.ramLabs.namespace;

public class ProfileActivity extends WebActivity {

    public static boolean ShowNotifications = false;

    @Override
    public void loadUrl() {
        // Load a page
        if (!ProfileActivity.ShowNotifications)
            webView.loadUrl(Consts.NAMESPACE + getString(R.string.app_profile_url));
        else
            webView.loadUrl(Consts.NAMESPACE + getString(R.string.app_notifications_url));
    }
}

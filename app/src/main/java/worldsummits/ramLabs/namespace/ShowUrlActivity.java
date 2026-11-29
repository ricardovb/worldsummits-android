package worldsummits.ramLabs.namespace;

//import android.util.Log;

public class ShowUrlActivity extends WebActivity {

    public static String URL = "";

    @Override
    public void loadUrl() {
        webView.loadUrl(URL);
    }
}

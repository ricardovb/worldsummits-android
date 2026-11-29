package worldsummits.ramLabs.namespace;

public class ContactActivity extends WebActivity {

    @Override
    public void loadUrl() {
        webView.loadUrl(Consts.NAMESPACE + getString(R.string.contactUrl));
    }
}

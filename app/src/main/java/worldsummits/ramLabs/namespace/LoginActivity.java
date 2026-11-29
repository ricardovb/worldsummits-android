package worldsummits.ramLabs.namespace;

import android.os.Bundle;
import android.view.KeyEvent;

public class LoginActivity extends WebActivity {

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        this.FinishOnLogin = true;
    }

    @Override
    public void loadUrl() {
        webView.loadUrl(Consts.NAMESPACE + getString(R.string.app_login_url));
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (event.getAction() == KeyEvent.ACTION_DOWN) {
            switch (keyCode) {
                case KeyEvent.KEYCODE_BACK: {
                    finish();
                    return true;
                }
            }

        }
        return super.onKeyDown(keyCode, event);
    }
}

package worldsummits.ramLabs.namespace.interfaces.views;

import android.content.Context;
import android.os.Bundle;

import worldsummits.ramLabs.namespace.interfaces.presenters.BasePresenter;

/**
 * Created by placest on 3/4/16.
 */
public interface IBaseActivity {

    void initializePresenter(BasePresenter presenter);

    void onCreate(Bundle savedInstanceState);

    void attachBaseContext(Context newBase);

    void onPause();

    void onResume();

    void onDestroy();

}

package worldsummits.ramLabs.namespace.mvp.presenters;

import android.content.Context;

import com.google.android.gms.analytics.HitBuilders;
import com.google.android.gms.analytics.Tracker;

import ramLabs.namespace.common.util.ExceptionHandler;
import worldsummits.ramLabs.namespace.WSApplication;
import worldsummits.ramLabs.namespace.interfaces.presenters.BasePresenter;

public class BasePresenterImpl implements BasePresenter {

    private final Context context;
    boolean isViewEnabled;
    private Tracker gaTracker;

    public BasePresenterImpl(Context context) {
        this.context = context;
        isViewEnabled = true;

        Thread.setDefaultUncaughtExceptionHandler(new ExceptionHandler(context));

        try {
            // Obtain the shared Tracker instance.
            gaTracker = WSApplication.getApplication().getDefaultTracker();
        } catch (Exception ignored) {
        }
    }

    Context getContext() {
        return context;
    }

    @Override
    public void onCreate() {

    }

    @Override
    public void onResume() {
        try {
            gaTracker.setScreenName(context.getClass().getCanonicalName());
            gaTracker.send(new HitBuilders.ScreenViewBuilder().build());
        } catch (Exception ignored) {
        }
    }

    @Override
    public void onPause() {

    }

    @Override
    public void onDestroy() {
        isViewEnabled = false;
    }

    @Override
    public void sendGAEvent(String category, String action) {
        try {
            gaTracker.send(new HitBuilders.EventBuilder()
                    .setCategory(category)
                    .setAction(action)
                    .build());
        } catch (Exception ignored) {
        }
    }
}

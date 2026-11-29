package worldsummits.ramLabs.namespace.interfaces.presenters;

public interface BasePresenter {

    void onCreate();

    void onResume();

    void onPause();

    void onDestroy();

    void sendGAEvent(String category, String action);
}

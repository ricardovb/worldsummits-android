package worldsummits.ramLabs.namespace.interfaces.presenters;

import android.content.Intent;

/**
 * Created by placest on 3/4/16.
 */
public interface PurchasePresenter extends BasePresenter {

    void on3MonthSubscriptionClick();

    void on1YearSubscriptionClick();

    void onWSProPurchaseClick();

    void onRefugesPurchaseClick();

    void onEmergencyPurchaseClick();

    void onNoAdsPurchaseClick();

    void onRefugesMoreClick();

    void onEmergencyMoreClick();

    void onNoAdsMoreClick();

    void onRefreshClick();

    boolean onActivityResult(int requestCode, int resultCode, Intent data);
}

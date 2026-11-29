package worldsummits.ramLabs.namespace.interfaces.views;

import android.app.Activity;

/**
 * Created by placest on 3/4/16.
 */
public interface PurchaseView extends IBaseActivity {

    void showWSProPurchaseLayout();

    void showWSProActivatedLayout();

    void setWsProQuarterButtonText(String text);

    void setWsProAnnualButtonText(String text);

    void setWsProButtonText(String text);

    void showRefugesPurchaseButton();

    void showRefugesActivatedButton();

    void showEmergencyPurchaseButton();

    void showEmergencyActivatedButton();

    void showNoAdsPurchaseButton();

    void showNoAdsActivatedButton();

    void showLoadingDialog();

    void hideLoadingDialog();

    void showError(String msg);

    void showSubscriptionButtons();

    void hideSubscriptionButtons();

    void showRefugesMoreDialog();

    void showEmergencyMoreDialog();

    void showNoAdsMoreDialog();

    Activity getActivity();
}

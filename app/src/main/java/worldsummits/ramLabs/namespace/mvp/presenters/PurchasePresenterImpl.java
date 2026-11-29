package worldsummits.ramLabs.namespace.mvp.presenters;

import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Message;
import android.widget.Toast;

import java.lang.ref.WeakReference;
import java.util.ArrayList;

import ramLabs.namespace.common.billing.IabHelper;
import ramLabs.namespace.common.billing.IabResult;
import ramLabs.namespace.common.billing.Inventory;
import ramLabs.namespace.common.billing.Purchase;
import ramLabs.namespace.common.engines.ExpansionsManager;
import ramLabs.namespace.common.engines.WorldSummitsAPI;
import ramLabs.namespace.common.util.Log;
import worldsummits.ramLabs.namespace.Consts;
import worldsummits.ramLabs.namespace.R;
import worldsummits.ramLabs.namespace.interfaces.presenters.PurchasePresenter;
import worldsummits.ramLabs.namespace.interfaces.views.PurchaseView;

public class PurchasePresenterImpl extends BasePresenterImpl implements PurchasePresenter,
        IabHelper.QueryInventoryFinishedListener, IabHelper.OnIabPurchaseFinishedListener {

    private final PurchaseView view;

    private IabHelper mHelper;
    private boolean refreshOnSetup;
    private String buyingOrderId = "";
    private final WsApiHandler wsApiHandler;
    private final ExpansionsManager expMgr;

    public PurchasePresenterImpl(PurchaseView view, Context context, boolean refreshOnSetup) {
        super(context);

        this.refreshOnSetup = refreshOnSetup;

        this.view = view;
        wsApiHandler = new WsApiHandler(this);
        expMgr = ExpansionsManager.getInstance(wsApiHandler);
    }

    @Override
    public void onCreate() {
        super.onCreate();

        mHelper = new IabHelper(getContext(), Consts.Billing_base64EncodedPublicKey);

        mHelper.startSetup(result -> {
            if (!result.isSuccess()) {
                showError(getContext().getString(R.string.expansions_activity_connection_error));
                return;
            }

            // Hooray, IAB is fully set up!
            if (refreshOnSetup)
                onRefreshClick();
            else
                waitForSetup();
        });
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        CloseBillingService();
    }

    private void showError(String msg) {
        if (isViewEnabled)
            view.showError(msg);
    }

    @Override
    public void on3MonthSubscriptionClick() {
        launchBuy(expMgr.WSProTag + expMgr.QuarterSufix);
    }

    @Override
    public void on1YearSubscriptionClick() {
        launchBuy(expMgr.WSProTag + expMgr.AnnualSufix);
    }

    @Override
    public void onWSProPurchaseClick() {
        launchBuy(expMgr.WSProTag);
    }

    @Override
    public void onRefugesPurchaseClick() {
        launchBuy(expMgr.RefugesTag);
    }

    @Override
    public void onEmergencyPurchaseClick() {
        launchBuy(expMgr.EmergencyReturnTag);
    }

    @Override
    public void onNoAdsPurchaseClick() {
        launchBuy(expMgr.NoAdsTag);
    }

    @Override
    public void onRefugesMoreClick() {
        if (isViewEnabled) {
            view.showRefugesMoreDialog();
        }
    }

    @Override
    public void onEmergencyMoreClick() {
        if (isViewEnabled) {
            view.showEmergencyMoreDialog();
        }
    }

    @Override
    public void onNoAdsMoreClick() {
        if (isViewEnabled) {
            view.showNoAdsMoreDialog();
        }
    }

    @Override
    public void onRefreshClick() {
        if (isViewEnabled) {
            view.showLoadingDialog();

            ArrayList<String> skuList = new ArrayList<>();
            skuList.add(expMgr.WSProTag + expMgr.QuarterSufix);
            skuList.add(expMgr.WSProTag + expMgr.AnnualSufix);
            skuList.add(expMgr.WSProTag);

            mHelper.queryInventoryAsync(true, skuList, this);

            WorldSummitsAPI wsapi = WorldSummitsAPI.GetInstance();
            wsapi.ConnectHandler(wsApiHandler);

            expMgr.clear();
            expMgr.refresh(wsapi.Ticket);
        }
    }

    @Override
    public boolean onActivityResult(int requestCode, int resultCode, Intent data) {
        return mHelper.handleActivityResult(requestCode, resultCode, data);
    }

    private void waitForSetup() {
        if (isViewEnabled) {
            view.showLoadingDialog();

            Runnable waitForSetupRunnable = () -> {
                try {
                    int count = 0;
                    while ((!mHelper.isSetupDone()) && (count < 25)) {
                        Thread.sleep(100);
                        count++;
                    }

                    wsApiHandler.sendEmptyMessage(10);
                } catch (Exception ex) {
                    Log.e("waitForSetupRunnable:", ex);
                }
            };

            Thread thread = new Thread(null, waitForSetupRunnable, "MagentoBackground");
            thread.start();
        }
    }

    private void refreshView() {
        if (isViewEnabled) {
            if (!expMgr.isWSProActive()) {
                view.showWSProPurchaseLayout();

                if (!expMgr.WSProPrice.isEmpty()) {
                    view.setWsProButtonText(getContext().getString(R.string.buy_forever) + "\n" + expMgr.WSProPrice);
                }

                if (mHelper.subscriptionsSupported()) {
                    view.showSubscriptionButtons();

                    if (!expMgr.WSProQuarterPrice.isEmpty()) {
                        view.setWsProQuarterButtonText(getContext().getString(R.string.buy_three_months) + "\n" + expMgr.WSProQuarterPrice);
                    }

                    if (!expMgr.WSProAnnualPrice.isEmpty()) {
                        view.setWsProAnnualButtonText(getContext().getString(R.string.buy_annual) + "\n" + expMgr.WSProAnnualPrice);
                    }
                } else {
                    view.hideSubscriptionButtons();
                }
            } else {
                view.showWSProActivatedLayout();
            }

            if (!expMgr.isRefugesActive()) {
                view.showRefugesPurchaseButton();
            } else {
                view.showRefugesActivatedButton();
            }

            if (!expMgr.isEmergencyReturnActive()) {
                view.showEmergencyPurchaseButton();
            } else {
                view.showEmergencyActivatedButton();
            }

            if (!expMgr.isNoAdsActive()) {
                view.showNoAdsPurchaseButton();
            } else {
                view.showNoAdsActivatedButton();
            }

            view.hideLoadingDialog();
        }
    }

    private void launchBuy(String orderId) {

        buyingOrderId = orderId;

        if (isViewEnabled) {

            sendGAEvent("launchBuy", buyingOrderId);

            try {
                if (ExpansionsManager.getInstance(null).isSubscriptionTag(orderId)) {
                    mHelper.launchSubscriptionPurchaseFlow(view.getActivity(), buyingOrderId, 10001,
                            this, WorldSummitsAPI.GetInstance().Ticket);
                } else {
                    mHelper.launchPurchaseFlow(view.getActivity(), buyingOrderId, 10001,
                            this, WorldSummitsAPI.GetInstance().Ticket);
                }
            }
            catch(IllegalStateException ex)
            {
                showError(getContext().getString(R.string.expansions_activity_cantbuymsg));
                mHelper.flagEndAsync();
            }
        }
    }

    @Override
    public void onQueryInventoryFinished(IabResult result, Inventory inv) {
        if (result.isFailure()) {
            // handle error here
            showError(getContext().getString(R.string.expansions_activity_connection_error));
        } else {
            ExpansionsManager.getInstance(null).setAvaliableExpansions(inv);
            refreshView();
        }
    }

    @Override
    public void onIabPurchaseFinished(IabResult result, Purchase info) {
        if (result.isFailure()) {
            showError(getContext().getString(R.string.expansions_activity_cantbuymsg));
            return;
        }

        if (info.getSku().equals(buyingOrderId) && result.isSuccess()) {
            ExpansionsManager.getInstance(null).setAvaliable(info.getSku(), true);
            refreshView();
        } else {
            mHelper.queryInventoryAsync(this);
        }
    }

    private void CloseBillingService() {
        if (mHelper != null) mHelper.dispose();
        mHelper = null;
    }

    static class WsApiHandler extends Handler {
        private final WeakReference<PurchasePresenterImpl> mThis;

        WsApiHandler(PurchasePresenterImpl _this) {
            mThis = new WeakReference<>(_this);
        }

        @Override
        public void handleMessage(Message msg) {
            PurchasePresenterImpl _this = mThis.get();
            if (_this != null) {
                if (msg.what == 10) {
                    _this.refreshView();
                } else if (msg.what == 101) {
                    _this.refreshView();
                }
            }
        }
    }
}

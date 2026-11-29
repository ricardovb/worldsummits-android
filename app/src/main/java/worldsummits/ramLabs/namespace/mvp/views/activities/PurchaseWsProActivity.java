package worldsummits.ramLabs.namespace.mvp.views.activities;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.ProgressDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;

import butterknife.BindView;
import butterknife.ButterKnife;
import ramLabs.namespace.common.util.UITools;
import worldsummits.ramLabs.namespace.R;
import worldsummits.ramLabs.namespace.interfaces.presenters.PurchasePresenter;
import worldsummits.ramLabs.namespace.interfaces.views.PurchaseView;
import worldsummits.ramLabs.namespace.mvp.presenters.PurchasePresenterImpl;

public class PurchaseWsProActivity extends BaseActivity implements PurchaseView, View.OnClickListener {

    private PurchasePresenter presenter;
    private ProgressDialog m_ProgressDialog;
    @BindView(R.id.linearActiveFull)
    LinearLayout linearActiveFull;
    @BindView(R.id.linearActiveRef)
    LinearLayout linearActiveRef;
    @BindView(R.id.btnViewRefMore)
    Button btnViewRefMore;
    @BindView(R.id.linearPurchaseRef)
    LinearLayout linearPurchaseRef;
    @BindView(R.id.linearActiveER)
    LinearLayout linearActiveER;
    @BindView(R.id.btnViewERMore)
    Button btnViewERMore;
    @BindView(R.id.linearPurchaseER)
    LinearLayout linearPurchaseER;
    @BindView(R.id.linearActiveNoAds)
    LinearLayout linearActiveNoAds;
    @BindView(R.id.btnViewNoAdsMore)
    Button btnViewNoAdsMore;
    @BindView(R.id.linearPurchaseNoAds)
    LinearLayout linearPurchaseNoAds;
    @BindView(R.id.btn3Months)
    Button btn3Months;
    @BindView(R.id.btnAnnual)
    Button btnAnnual;
    @BindView(R.id.btnFull)
    Button btnFull;
    @BindView(R.id.linearPurchaseFull)
    LinearLayout linearPurchaseFull;

    @Override
    public void onCreate(Bundle savedInstanceState) {

        setContentView(R.layout.activity_purchase_wspro);
        ButterKnife.bind(this);

        presenter = new PurchasePresenterImpl(this, this, true);
        super.initializePresenter(presenter);
        super.onCreate(savedInstanceState);

        btn3Months.setOnClickListener(this);
        btnAnnual.setOnClickListener(this);
        btnFull.setOnClickListener(this);

        btnViewRefMore.setOnClickListener(this);
        btnViewERMore.setOnClickListener(this);
        btnViewNoAdsMore.setOnClickListener(this);
    }

    @Override
    public void showWSProPurchaseLayout() {
        linearActiveFull.setVisibility(View.GONE);
        linearPurchaseFull.setVisibility(View.VISIBLE);
    }

    @Override
    public void showWSProActivatedLayout() {
        linearPurchaseFull.setVisibility(View.GONE);
        linearActiveFull.setVisibility(View.VISIBLE);
    }

    @Override
    public void setWsProQuarterButtonText(String text) {
        btn3Months.setText(text);
    }

    @Override
    public void setWsProAnnualButtonText(String text) {
        btnAnnual.setText(text);
    }

    @Override
    public void setWsProButtonText(String text) {
        btnFull.setText(text);
    }

    @Override
    public void showRefugesPurchaseButton() {
        linearActiveRef.setVisibility(View.GONE);
        linearPurchaseRef.setVisibility(View.VISIBLE);
    }

    @Override
    public void showRefugesActivatedButton() {
        linearPurchaseRef.setVisibility(View.GONE);
        linearActiveRef.setVisibility(View.VISIBLE);
    }

    @Override
    public void showEmergencyPurchaseButton() {
        linearActiveER.setVisibility(View.GONE);
        linearPurchaseER.setVisibility(View.VISIBLE);
    }

    @Override
    public void showEmergencyActivatedButton() {
        linearPurchaseER.setVisibility(View.GONE);
        linearActiveER.setVisibility(View.VISIBLE);
    }

    @Override
    public void showNoAdsPurchaseButton() {
        linearActiveNoAds.setVisibility(View.GONE);
        linearPurchaseNoAds.setVisibility(View.VISIBLE);
    }

    @Override
    public void showNoAdsActivatedButton() {
        linearPurchaseNoAds.setVisibility(View.GONE);
        linearActiveNoAds.setVisibility(View.VISIBLE);
    }

    @Override
    public void showSubscriptionButtons() {
        btn3Months.setVisibility(View.VISIBLE);
        btnAnnual.setVisibility(View.VISIBLE);
    }

    @Override
    public void hideSubscriptionButtons() {
        btn3Months.setVisibility(View.GONE);
        btnAnnual.setVisibility(View.GONE);
    }

    @Override
    public void showLoadingDialog() {

        m_ProgressDialog = new ProgressDialog(this);
        m_ProgressDialog.setCancelable(false);
        m_ProgressDialog.setCanceledOnTouchOutside(false);

        m_ProgressDialog.setTitle(getString(R.string.expansions_activity_gettinginfo));
        m_ProgressDialog.setMessage(getString(R.string.expansions_activity_pleasewait));

        m_ProgressDialog.setButton(ProgressDialog.BUTTON_NEUTRAL, getString(android.R.string.cancel), (DialogInterface.OnClickListener) null);

        m_ProgressDialog.show();

        Button dialogButton = m_ProgressDialog.getButton(DialogInterface.BUTTON_NEUTRAL);
        dialogButton.setOnClickListener(dialog -> {
            UITools.DismissDialog(m_ProgressDialog);
            finish();
        });
    }

    @Override
    public void hideLoadingDialog() {
        UITools.DismissDialog(m_ProgressDialog);
    }

    @Override
    public void showError(String msg) {
        new AlertDialog.Builder(this)
                .setIcon(R.drawable.icon)
                .setTitle(getString(R.string.expansions_activity_errortitle))
                .setMessage(msg)
                .setPositiveButton(getString(android.R.string.ok), (dialog, which) -> dialog.dismiss())
                .show();
    }

    @Override
    public void showRefugesMoreDialog() {
        new AlertDialog.Builder(this)
                .setIcon(R.drawable.proicon)
                .setTitle(getString(R.string.expansions_activity_refuges_name))
                .setMessage(getString(R.string.expansions_activity_refuges_desc))
                .setPositiveButton(getString(android.R.string.ok), (dialog, which) -> dialog.dismiss())
                .show();
    }

    @Override
    public void showEmergencyMoreDialog() {
        new AlertDialog.Builder(this)
                .setIcon(R.drawable.rollbackicon)
                .setTitle(getString(R.string.routenavigatoractivity_title))
                .setMessage(getString(R.string.routenavigatoractivity_selldesc))
                .setPositiveButton(getString(android.R.string.ok), (dialog, which) -> dialog.dismiss())
                .show();
    }

    @Override
    public void showNoAdsMoreDialog() {
        new AlertDialog.Builder(this)
                .setIcon(R.drawable.icon)
                .setTitle(getString(R.string.expansions_activity_noads_name))
                .setMessage(getString(R.string.expansions_activity_noads_desc))
                .setPositiveButton(getString(android.R.string.ok), (dialog, which) -> dialog.dismiss())
                .show();
    }

    @Override
    public Activity getActivity() {
        return this;
    }

    @Override
    public void onClick(View v) {
        switch (v.getId()) {
            case R.id.btn3Months:
                presenter.on3MonthSubscriptionClick();
                break;
            case R.id.btnAnnual:
                presenter.on1YearSubscriptionClick();
                break;
            case R.id.btnFull:
                presenter.onWSProPurchaseClick();
                break;
            case R.id.btnViewRefMore:
                presenter.onRefugesMoreClick();
                break;
            case R.id.btnViewERMore:
                presenter.onEmergencyMoreClick();
                break;
            case R.id.btnViewNoAdsMore:
                presenter.onNoAdsMoreClick();
                break;
            default:
                break;
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        // Pass on the activity result to the helper for handling
        if (!presenter.onActivityResult(requestCode, resultCode, data)) {
            // not handled, so handle it ourselves (here's where you'd
            // perform any handling of activity results not related to in-app
            // billing...
            super.onActivityResult(requestCode, resultCode, data);
        }
    }
}

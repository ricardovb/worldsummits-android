package worldsummits.ramLabs.namespace.mvp.views.activities;

import android.content.Context;
import android.os.Bundle;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import butterknife.ButterKnife;
import worldsummits.ramLabs.namespace.interfaces.presenters.BasePresenter;
import worldsummits.ramLabs.namespace.interfaces.views.IBaseActivity;
import worldsummits.ramLabs.namespace.mvp.presenters.BasePresenterImpl;

public abstract class BaseActivity extends AppCompatActivity implements IBaseActivity {

    protected BasePresenter presenter;

    @Override
    public void initializePresenter(BasePresenter presenter) {
        this.presenter = presenter;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (presenter == null)
            presenter = new BasePresenterImpl(this);

        presenter.onCreate();
    }

    @Override
    public void attachBaseContext(Context newBase) {
        super.attachBaseContext(newBase);
    }

    @Override
    public void onPause() {
        super.onPause();
        presenter.onPause();
    }

    @Override
    public void onResume() {
        super.onResume();
        presenter.onResume();
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        presenter.onDestroy();
    }
}

package me.theoria.barlinex.ui.advanced;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.gms.ads.AdError;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.AdSize;
import com.google.android.gms.ads.AdView;
import com.google.android.gms.ads.FullScreenContentCallback;
import com.google.android.gms.ads.LoadAdError;
import com.google.android.gms.ads.interstitial.InterstitialAd;
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.card.MaterialCardView;

import me.theoria.barlinex.R;
import me.theoria.barlinex.domain.ads.ConsentManager;
import me.theoria.barlinex.ui.common.BottomNavigationHelper;
import me.theoria.barlinex.ui.common.WindowsInsetHelper;
import me.theoria.barlinex.ui.decode.DecodeActivity;
import me.theoria.barlinex.ui.history.HistoryActivity;
import me.theoria.barlinex.ui.main.MainActivity;
import me.theoria.barlinex.ui.settings.SettingsActivity;
import me.theoria.barlinex.util.AgeSignalState;

public class AdvancedActivity extends AppCompatActivity {

    private static final String TAG = "BarLineXAds";

    private static final String BANNER_AD_UNIT_ID =
            "ca-app-pub-4546178742356403/1763548237";

    private static final String INTERSTITIAL_AD_UNIT_ID =
            "ca-app-pub-4546178742356403/7207446604";

    private BottomNavigationView bottomNavigation;
    private InterstitialAd interstitialAd;
    private FrameLayout adContainer;
    private AdView adView; // Tracked so we can clean it up in onDestroy()

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_advanced);

        initializeViews();
        initializeWindowInsets();

        setupSettingsNavigation();

        setupAdvancedOptionSelect();
        setupBottomNavigation();

        ConsentManager.requestConsent(this, () -> {

            if (isFinishing() || isDestroyed()) {
                return;
            }

            AgeSignalState.whenReady(ageSignalReadyListener);
        });
    }

    private final Runnable ageSignalReadyListener = () -> {

        runOnUiThread(() -> {

            if (isFinishing() || isDestroyed()) {
                return;
            }

            if (!AgeSignalState.areAdsAllowed()) {
                Log.d(TAG, "Ads disabled: age requirements not satisfied.");
                return;
            }

            if (!ConsentManager.canRequestAds(this)) {
                Log.d(TAG, "Ads unavailable: consent requirements not satisfied.");
                return;
            }

            loadInterstitialAd();
            loadBannerAd();
        });
    };

    @Override
    protected void onDestroy() {
        if (adView != null) {
            adView.destroy();
            adView = null;
        }
        super.onDestroy();
    }

    private void initializeViews() {
        bottomNavigation = findViewById(R.id.bottomNavigation);
        adContainer = findViewById(R.id.adContainer);
    }

    private void initializeWindowInsets() {
        WindowsInsetHelper.applySystemBarInsets(
                findViewById(R.id.advancedRoot)
        );
    }

    private void setupAdvancedOptionSelect() {
        MaterialCardView cardBarcodeDecoder =
                findViewById(R.id.cardBarcodeDecoder);

        // Show interstitial on user click, then navigate to DecodeActivity
        cardBarcodeDecoder.setOnClickListener(v -> showInterstitialThenOpenDecoder());
    }

    private void setupSettingsNavigation() {

        findViewById(R.id.buttonSettings).setOnClickListener(view -> {

            Intent intent = new Intent(
                    AdvancedActivity.this,
                    SettingsActivity.class
            );

            startActivity(intent);
        });
    }

    private void loadInterstitialAd() {
        AdRequest adRequest = new AdRequest.Builder().build();

        InterstitialAd.load(
                this,
                INTERSTITIAL_AD_UNIT_ID,
                adRequest,
                new InterstitialAdLoadCallback() {

                    @Override
                    public void onAdLoaded(@NonNull InterstitialAd ad) {
                        Log.d(TAG, "Interstitial preloaded and ready.");
                        interstitialAd = ad;
                    }

                    @Override
                    public void onAdFailedToLoad(@NonNull LoadAdError error) {
                        Log.e(TAG, "Interstitial failed: " + error.getMessage());
                        interstitialAd = null;
                    }
                }
        );
    }

    private void loadBannerAd() {

        adContainer.post(() -> {
            if (isFinishing() || isDestroyed()) {
                return;
            }

            int adWidthPixels = adContainer.getWidth();

            if (adWidthPixels == 0) {
                return;
            }

            float density = getResources()
                    .getDisplayMetrics().density;

            int adWidthDp = (int) (adWidthPixels / density);

            if (adView != null) {
                adView.destroy();
            }
            adContainer.removeAllViews();

            adView = new AdView(this);
            adView.setAdUnitId(BANNER_AD_UNIT_ID);
            adView.setAdSize(
                    AdSize.getLargeAnchoredAdaptiveBannerAdSize(
                            this,
                            adWidthDp
                    )
            );

            FrameLayout.LayoutParams params =
                    new FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                            Gravity.CENTER
                    );

            adContainer.addView(adView, params);

            AdRequest adRequest =
                    new AdRequest.Builder().build();

            adView.loadAd(adRequest);
        });
    }

    private void showInterstitialThenOpenDecoder() {
        if (interstitialAd == null || isFinishing() || isDestroyed()) {
            openDecoder();
            return;
        }

        InterstitialAd ad = interstitialAd;
        interstitialAd = null;

        ad.setFullScreenContentCallback(
                new FullScreenContentCallback() {

                    @Override
                    public void onAdShowedFullScreenContent() {
                        Log.d(TAG, "Interstitial displayed.");
                    }

                    @Override
                    public void onAdDismissedFullScreenContent() {
                        Log.d(TAG, "Interstitial dismissed.");
                        openDecoder();
                    }

                    @Override
                    public void onAdFailedToShowFullScreenContent(
                            @NonNull AdError error) {
                        Log.e(TAG, "Interstitial display failed: "
                                + error.getMessage());
                        openDecoder();
                    }
                }
        );

        ad.show(this);
    }

    private void openDecoder() {

        Intent intent = new Intent(
                AdvancedActivity.this,
                DecodeActivity.class
        );

        startActivity(intent);
    }

    private void setupBottomNavigation() {

        BottomNavigationHelper.setup(
                bottomNavigation,
                R.id.nav_advanced,
                new BottomNavigationHelper.Listener() {

                    @Override
                    public void onCreateSelected() {

                        Intent intent = new Intent(
                                AdvancedActivity.this,
                                MainActivity.class
                        );

                        intent.addFlags(
                                Intent.FLAG_ACTIVITY_CLEAR_TOP |
                                        Intent.FLAG_ACTIVITY_SINGLE_TOP
                        );

                        startActivity(intent);
                        finish();
                    }

                    @Override
                    public void onAdvancedSelected() {
                        // Already on Advanced.
                    }

                    @Override
                    public void onHistorySelected() {
                        openActivity(HistoryActivity.class);
                    }
                }
        );
    }

    private void openActivity(Class<?> activityClass) {

        startActivity(new Intent(this, activityClass));
        finish();
    }
}

package me.theoria.barlinex.domain.ads;

import android.app.Activity;
import android.content.Context;

import com.google.android.gms.ads.MobileAds;
import com.google.android.ump.ConsentForm;
import com.google.android.ump.ConsentInformation;
import com.google.android.ump.ConsentRequestParameters;
import com.google.android.ump.FormError;
import com.google.android.ump.UserMessagingPlatform;

import java.util.concurrent.atomic.AtomicBoolean;

public final class ConsentManager {

    private static ConsentManager instance;
    private static final AtomicBoolean isMobileAdsInitialized = new AtomicBoolean(false);
    private final ConsentInformation consentInformation;

    public interface OnConsentGatheringCompleteListener {
        void consentGatheringComplete(FormError error);
    }

    private ConsentManager(Context context) {
        this.consentInformation = UserMessagingPlatform.getConsentInformation(context.getApplicationContext());
    }

    public static ConsentManager getInstance(Context context) {
        if (instance == null) {
            instance = new ConsentManager(context);
        }
        return instance;
    }

    public static void requestConsent(Activity activity, Runnable onComplete) {
        ConsentManager manager = getInstance(activity);
        manager.gatherConsent(activity, error -> {
            if (manager.isAdsAllowed()) {
                initializeMobileAds(activity, onComplete);
            } else if (onComplete != null) {
                onComplete.run();
            }
        });
    }

    public static boolean canRequestAds(Context context) {
        return getInstance(context).isAdsAllowed();
    }

    public boolean isAdsAllowed() {
        return consentInformation.canRequestAds();
    }

    public boolean isPrivacyOptionsRequired() {
        return consentInformation.getPrivacyOptionsRequirementStatus()
                == ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED;
    }

    public void gatherConsent(
            Activity activity, OnConsentGatheringCompleteListener onConsentGatheringCompleteListener) {
        ConsentRequestParameters params = new ConsentRequestParameters.Builder().build();

        consentInformation.requestConsentInfoUpdate(
                activity,
                params,
                () -> UserMessagingPlatform.loadAndShowConsentFormIfRequired(
                        activity,
                        onConsentGatheringCompleteListener::consentGatheringComplete),
                onConsentGatheringCompleteListener::consentGatheringComplete);
    }

    public void showPrivacyOptionsForm(
            Activity activity, ConsentForm.OnConsentFormDismissedListener onConsentFormDismissedListener) {
        UserMessagingPlatform.showPrivacyOptionsForm(activity, onConsentFormDismissedListener);
    }

    private static void initializeMobileAds(Activity activity, Runnable onComplete) {
        if (isMobileAdsInitialized.getAndSet(true)) {
            if (onComplete != null) {
                onComplete.run();
            }
            return;
        }
        Context appContext = activity.getApplicationContext();
        new Thread(() -> MobileAds.initialize(appContext, status -> {
            if (onComplete != null) {
                activity.runOnUiThread(onComplete);
            }
        })).start();
    }
}

package me.theoria.barlinex.domain.ads;

import android.app.Activity;

import com.google.android.gms.ads.MobileAds;
import com.google.android.ump.ConsentInformation;
import com.google.android.ump.ConsentRequestParameters;
import com.google.android.ump.UserMessagingPlatform;

import java.util.ArrayList;
import java.util.List;

public final class ConsentManager {

    private static boolean flowInProgress;
    private static boolean flowComplete;

    private static boolean adsInitializationStarted;
    private static boolean adsInitializationFinished;

    private static boolean consentUiFinished;

    private static final List<Runnable> callbacks =
            new ArrayList<>();

    private ConsentManager() {}

    public static void requestConsent(
            Activity activity,
            Runnable onComplete) {

        if (flowComplete) {
            onComplete.run();
            return;
        }

        callbacks.add(onComplete);

        if (flowInProgress) {
            return;
        }

        flowInProgress = true;
        consentUiFinished = false;
        adsInitializationFinished = false;
        adsInitializationStarted = false;

        ConsentInformation information =
                UserMessagingPlatform.getConsentInformation(activity);

        ConsentRequestParameters parameters =
                new ConsentRequestParameters.Builder().build();

        information.requestConsentInfoUpdate(
                activity,
                parameters,

                () -> {

                    initializeAdsIfAllowed(activity);

                    UserMessagingPlatform.loadAndShowConsentFormIfRequired(
                            activity,
                            formError -> {

                                consentUiFinished = true;

                                initializeAdsIfAllowed(activity);
                                completeIfReady();
                            }
                    );
                },

                requestError -> {

                    consentUiFinished = true;

                    initializeAdsIfAllowed(activity);
                    completeIfReady();
                }
        );

        // Immediately use previously stored consent if permitted.
        initializeAdsIfAllowed(activity);
    }

    private static void initializeAdsIfAllowed(Activity activity) {

        ConsentInformation information =
                UserMessagingPlatform.getConsentInformation(activity);

        if (!information.canRequestAds()) {

            if (consentUiFinished) {
                adsInitializationFinished = true;
            }

            return;
        }

        if (adsInitializationStarted) {
            return;
        }

        adsInitializationStarted = true;

        MobileAds.initialize(activity, initializationStatus -> {

            adsInitializationFinished = true;
            completeIfReady();
        });
    }

    private static void completeIfReady() {

        if (!consentUiFinished || !adsInitializationFinished) {
            return;
        }

        flowComplete = true;
        flowInProgress = false;

        List<Runnable> pending =
                new ArrayList<>(callbacks);

        callbacks.clear();

        for (Runnable callback : pending) {
            callback.run();
        }
    }

    public static boolean canRequestAds(Activity activity) {

        return UserMessagingPlatform
                .getConsentInformation(activity)
                .canRequestAds();
    }

    public static ConsentInformation getConsentInformation(
            Activity activity) {

        return UserMessagingPlatform
                .getConsentInformation(activity);
    }
}

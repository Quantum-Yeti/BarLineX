package me.theoria.barlinex.util;

import android.app.Activity;
import android.content.Context;
import android.util.Log;

/**
 * Coordinates age verification and determines whether ads are allowed.
 *
 * Ads are enabled only when Age Signals confirm the user is at least 18.
 * All other outcomes disable ads.
 */
public class AgeVerificationCoordinator {

    private static final String TAG = "BarLineXAge";

    private final Activity activity;
    private AgeVerification ageVerification;

    public AgeVerificationCoordinator(Activity activity) {
        this.activity = activity;
    }

    /**
     * Starts age verification and processes the Age Signals result.
     */
    public void initialize() {

        Log.d(TAG, "Starting age verification.");

        // Start the age signal timeout.
        AgeSignalState.startTimeout();

        // Initialize the age verification SDK.
        Context context = activity.getApplicationContext();

        ageVerification = new AgeVerification(context);

        // Check whether age signal sharing is applicable.
        ageVerification.checkApplicableFeatures(
                new AgeVerification.Callback() {

                    @Override
                    public void onApplicableFeaturesChecked(
                            boolean mandatorySharingApplies) {

                        Log.d(TAG,
                                "Applicable features checked. Mandatory sharing: "
                                        + mandatorySharingApplies);

                        // Do not continue if the Activity is no longer active.
                        if (activity.isFinishing() || activity.isDestroyed()) {
                            Log.d(TAG, "Activity is finishing.");
                            AgeSignalState.setAdsAllowed(false);
                            return;
                        }

                        // Request Age Signals using the original callback.
                        Log.d(TAG, "Requesting Age Signals access.");

                        ageVerification.requestAgeSignals(activity, this);
                    }

                    @Override
                    public void onAgeSignalsShared(
                            Integer ageLower,
                            Integer ageUpper) {

                        Log.d(TAG,
                                "Age Signals shared. Lower: " + ageLower
                                        + ", Upper: " + ageUpper);

                        boolean adultConfirmed =
                                ageLower != null && ageLower >= 18;

                        Log.d(TAG, "Adult confirmed: " + adultConfirmed);

                        AgeSignalState.setAdsAllowed(adultConfirmed);
                    }

                    @Override
                    public void onNotShared() {

                        Log.d(TAG, "Age Signals: NOT_SHARED.");

                        AgeSignalState.setAdsAllowed(false);
                    }

                    @Override
                    public void onVerificationRequired() {

                        Log.d(TAG,
                                "Age Signals: VERIFICATION_REQUIRED.");

                        AgeSignalState.setAdsAllowed(false);
                    }

                    @Override
                    public void onError(Exception exception) {

                        Log.e(TAG, "Age Signals error.", exception);

                        AgeSignalState.setAdsAllowed(false);
                    }
                }
        );
    }
}

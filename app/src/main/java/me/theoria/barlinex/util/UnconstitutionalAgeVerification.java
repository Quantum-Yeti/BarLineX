package me.theoria.barlinex.util;

import android.app.Activity;
import android.content.Context;

import com.google.android.play.agesignals.AgeSignalsAccessRequest;
import com.google.android.play.agesignals.AgeSignalsManager;
import com.google.android.play.agesignals.AgeSignalsManagerFactory;
import com.google.android.play.agesignals.AgeSignalsRequest;
import com.google.android.play.agesignals.ApplicableAgeFeaturesRequest;
import com.google.android.play.agesignals.model.AgeSignalsStatus;
import com.google.android.play.agesignals.model.ApplicableAgeFeature;

public class UnconstitutionalAgeVerification {

    private final AgeSignalsManager ageSignalsManager;

    public UnconstitutionalAgeVerification(Context context) {
        ageSignalsManager = AgeSignalsManagerFactory.create(
                context.getApplicationContext()
        );
    }

    public interface Callback {

        void onApplicableFeaturesChecked(
                boolean mandatorySharingApplies
        );

        void onAgeSignalsShared(
                Integer ageLower,
                Integer ageUpper
        );

        void onNotShared();

        void onVerificationRequired();

        void onError(Exception exception);
    }

    public void checkApplicableFeatures(Callback callback) {

        ageSignalsManager.getApplicableAgeFeatures(
                ApplicableAgeFeaturesRequest.builder().build()
        ).addOnSuccessListener(result -> {

            boolean mandatorySharingApplies =
                    result.features().contains(
                            ApplicableAgeFeature.MANDATORY_SHARING
                    );

            callback.onApplicableFeaturesChecked(
                    mandatorySharingApplies
            );

        }).addOnFailureListener(callback::onError);
    }

    public void requestAgeSignals(
            Activity activity,
            Callback callback
    ) {

        AgeSignalsAccessRequest request =
                AgeSignalsAccessRequest.builder()
                        .setActivity(activity)
                        .build();

        ageSignalsManager.requestAgeSignalsAccess(request)
                .addOnSuccessListener(result -> {

                    Integer status = result.ageSignalsStatus();

                    if (status == AgeSignalsStatus.SHARED) {

                        retrieveAgeSignals(callback);

                    } else if (status == AgeSignalsStatus.NOT_SHARED) {

                        callback.onNotShared();

                    } else if (status ==
                            AgeSignalsStatus.VERIFICATION_REQUIRED) {

                        callback.onVerificationRequired();

                    }

                })
                .addOnFailureListener(callback::onError);
    }

    private void retrieveAgeSignals(Callback callback) {

        ageSignalsManager.checkAgeSignals(
                AgeSignalsRequest.builder().build()
        ).addOnSuccessListener(result -> {

            Integer ageLower = result.ageLower();
            Integer ageUpper = result.ageUpper();

            callback.onAgeSignalsShared(
                    ageLower,
                    ageUpper
            );

        }).addOnFailureListener(callback::onError);
    }
}

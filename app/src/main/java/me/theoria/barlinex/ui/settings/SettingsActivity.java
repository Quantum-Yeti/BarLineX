package me.theoria.barlinex.ui.settings;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.play.core.review.ReviewInfo;
import com.google.android.play.core.review.ReviewManager;
import com.google.android.play.core.review.ReviewManagerFactory;

import me.theoria.barlinex.R;
import me.theoria.barlinex.domain.ads.ConsentManager;

public class SettingsActivity extends AppCompatActivity {

    private ReviewManager reviewManager;
    private boolean reviewInProgress = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        TextView versionText = findViewById(R.id.textAppVersion);

        try {
            String versionName = getPackageManager()
                    .getPackageInfo(getPackageName(), 0)
                    .versionName;

            versionText.setText(versionName);
        } catch (PackageManager.NameNotFoundException e) {
            versionText.setText("Unknown");
        }

        ImageButton buttonBack = findViewById(R.id.buttonBack);
        buttonBack.setOnClickListener(v -> finish());

        setupOptionsDefaultFormatDropdown();

        setupPrivacyOptionsButton();

        setupAutoSaveSwitch();

        findViewById(R.id.cardRateApp)
                .setOnClickListener(v -> launchReview());

        reviewManager = ReviewManagerFactory.create(this);

        MaterialButton githubButton = findViewById(R.id.buttonDeveloperGithub);

        githubButton.setOnClickListener(v -> {
            Intent intent = new Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://github.com/Quantum-Yeti")
            );
            startActivity(intent);
        });

        MaterialSwitch switchShowBarcodeNumbers =
                findViewById(R.id.switchShowBarcodeNumbers);

        SharedPreferences preferences = getSharedPreferences(
                "barlinex_settings",
                MODE_PRIVATE
        );

        SharedPreferences legacyPreferences = getSharedPreferences(
                "BarLineXPreferences",
                MODE_PRIVATE
        );

        // Read the current setting, falling back to the legacy preference.
        boolean showNumbers = preferences.getBoolean(
                "show_readable_barcode_text",
                legacyPreferences.getBoolean("show_barcode_numbers", false)
        );

        switchShowBarcodeNumbers.setChecked(showNumbers);

        // Keep both preference locations synchronized.
        switchShowBarcodeNumbers.setOnCheckedChangeListener((button, checked) -> {
            preferences.edit()
                    .putBoolean("show_readable_barcode_text", checked)
                    .apply();

            legacyPreferences.edit()
                    .putBoolean("show_barcode_numbers", checked)
                    .apply();
        });
    }

    private void setupPrivacyOptionsButton() {
        MaterialButton buttonPrivacySettings = findViewById(R.id.buttonPrivacySettings);
        if (buttonPrivacySettings == null) {
            return;
        }

        ConsentManager consentManager = ConsentManager.getInstance(this);

        // Update visibility immediately if status is already known
        updatePrivacyButtonVisibility(buttonPrivacySettings, consentManager);

        // Refresh consent status in case user opened Options before visiting AdvancedActivity
        ConsentManager.requestConsent(this, () -> {
            if (!isFinishing() && !isDestroyed()) {
                updatePrivacyButtonVisibility(buttonPrivacySettings, consentManager);
            }
        });

        buttonPrivacySettings.setOnClickListener(v ->
                consentManager.showPrivacyOptionsForm(this, formError -> {
                    if (formError != null) {
                        Toast.makeText(
                                this,
                                "Unable to open privacy settings right now.",
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                })
        );
    }

    private void updatePrivacyButtonVisibility(
            MaterialButton button, ConsentManager consentManager) {
        button.setVisibility(
                consentManager.isPrivacyOptionsRequired() ? View.VISIBLE : View.GONE
        );
    }


    private void setupAutoSaveSwitch() {

        MaterialSwitch switchAutoSave = findViewById(R.id.switchAutoSave);

        SharedPreferences preferences = getSharedPreferences(
                "barlinex_settings",
                MODE_PRIVATE
        );

        // Restore the previously saved setting.
        boolean autoSaveEnabled = preferences.getBoolean(
                "auto_save_generated_barcodes",
                false
        );

        switchAutoSave.setChecked(autoSaveEnabled);

        // Persist changes whenever the switch is toggled.
        switchAutoSave.setOnCheckedChangeListener((buttonView, isChecked) -> {

            preferences.edit()
                    .putBoolean("auto_save_generated_barcodes", isChecked)
                    .apply();

        });
    }

    private void launchReview() {

        if (reviewInProgress) {
            return;
        }

        reviewInProgress = true;

        reviewManager.requestReviewFlow()
                .addOnCompleteListener(task -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    if (task.isSuccessful()) {

                        ReviewInfo reviewInfo = task.getResult();

                        reviewManager.launchReviewFlow(this, reviewInfo)
                                .addOnCompleteListener(reviewTask -> {

                                    reviewInProgress = false;

                                    if (!reviewTask.isSuccessful()) {
                                        openPlayStoreListing();
                                    }
                                });

                    } else {
                        reviewInProgress = false;
                        openPlayStoreListing();
                    }
                });
    }

    private void openPlayStoreListing() {

        String packageName = getPackageName();

        Uri playStoreUri = Uri.parse(
                "market://details?id=" + packageName
        );

        Intent playStoreIntent = new Intent(
                Intent.ACTION_VIEW,
                playStoreUri
        );

        playStoreIntent.setPackage("com.android.vending");

        try {
            startActivity(playStoreIntent);

        } catch (ActivityNotFoundException e) {

            Uri browserUri = Uri.parse(
                    "https://play.google.com/store/apps/details?id=" + packageName
            );

            try {
                startActivity(new Intent(
                        Intent.ACTION_VIEW,
                        browserUri
                ));

            } catch (ActivityNotFoundException ex) {

                Toast.makeText(
                        this,
                        "Unable to open the Play Store.",
                        Toast.LENGTH_SHORT
                ).show();
            }
        }
    }

    private void setupOptionsDefaultFormatDropdown() {

        MaterialAutoCompleteTextView dropdown =
                findViewById(R.id.defaultFormatDropdown);

        String[] formats = {
                "QR Code",
                "Code 128"
        };

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_dropdown_item_1line,
                formats
        );

        dropdown.setAdapter(adapter);

        SharedPreferences preferences = getSharedPreferences(
                "barlinex_settings",
                MODE_PRIVATE
        );

        String savedFormat = preferences.getString(
                "default_barcode_format",
                "QR Code"
        );

        dropdown.setText(savedFormat, false);

        dropdown.setOnItemClickListener((parent, view, position, id) -> {

            String selectedFormat = formats[position];

            preferences.edit()
                    .putString("default_barcode_format", selectedFormat)
                    .apply();

        });
    }
}

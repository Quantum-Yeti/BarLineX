package me.theoria.barlinex.ui.main;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputLayout;

import me.theoria.barlinex.R;
import me.theoria.barlinex.ui.advanced.AdvancedActivity;
import me.theoria.barlinex.ui.common.BottomNavigationHelper;
import me.theoria.barlinex.ui.common.SplashScreenHelper;
import me.theoria.barlinex.ui.common.WindowsInsetHelper;
import me.theoria.barlinex.ui.controller.BarcodeActionController;
import me.theoria.barlinex.ui.controller.BarcodeInputController;
import me.theoria.barlinex.ui.controller.BarcodePreviewController;
import me.theoria.barlinex.ui.controller.BarcodeRestoreController;
import me.theoria.barlinex.ui.controller.QrTemplateController;
import me.theoria.barlinex.ui.history.HistoryActivity;
import me.theoria.barlinex.ui.options.OptionsActivity;
import me.theoria.barlinex.util.AgeSignalState;
import me.theoria.barlinex.util.UnconstitutionalAgeVerification;

public class MainActivity extends AppCompatActivity {

    public static final String EXTRA_SELECTED_TAB = "selected_tab";

    // Views
    private EditText inputName;
    private EditText inputContent;

    private TextInputLayout contentInputLayout;

    private MaterialButton buttonSaveBarcode;

    private ImageView imagePreview;

    private View previewPlaceholder;
    private TextView textPlaceholder;

    private TextView textPreviewFormat;
    private TextView textPreviewContent;
    private TextView textPreviewInfo;

    private View previewSection;
    private View bottomDock;
    private ScrollView createContent;

    private BottomNavigationView bottomNavigation;

    private View qrContentTypeSection;
    private MaterialAutoCompleteTextView qrContentTypeDropdown;

    // ViewModel
    private MainViewModel mainViewModel;

    // Controllers
    private BarcodeInputController inputController;
    private BarcodePreviewController previewController;
    private BarcodeActionController actionController;
    private BarcodeRestoreController restoreController;

    // Activity result launchers
    private ActivityResultLauncher<String> csvExportLauncher;
    private ActivityResultLauncher<Intent> historyLauncher;

    // Unconstitutional State Age Verification
    private UnconstitutionalAgeVerification ageVerification;

    // Lifecycle
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        SplashScreenHelper.install(this);

        setContentView(R.layout.activity_main);

        // Initialize views and dependencies
        initializeViews();
        initializeWindowInsets();
        setupKeyboardHandling();
        initializeViewModel();
        initializeLaunchers();
        initializeControllers();

        // Set up input and barcode functionality
        setupInputHandling();
        setupSettingsNavigation();
        setupBarcodeActions();
        setupBottomNavigation();

        // Initialize the barcode preview
        previewController.updatePreviewLabels();

        // Restore barcode data passed through the Intent
        loadSavedBarcode();

        // Age check
        initializeAgeVerification();
    }

    @Override
    protected void onDestroy() {

        if (inputController != null) {
            inputController.cleanup();
        }

        super.onDestroy();
    }

    // Initialization
    private void initializeViews() {

        inputName = findViewById(R.id.barcodeUserName);
        inputContent = findViewById(R.id.barcodeUserContent);
        contentInputLayout = findViewById(R.id.barcodeUserContentLayout);

        buttonSaveBarcode = findViewById(R.id.buttonSaveBarcodeToDB);
        MaterialButton buttonExportBarcode = findViewById(R.id.buttonExportBarcode);

        imagePreview = findViewById(R.id.imagePreview);

        previewPlaceholder = findViewById(R.id.previewPlaceholder);
        textPlaceholder = findViewById(R.id.textPlaceholder);

        textPreviewFormat = findViewById(R.id.textPreviewFormat);
        textPreviewContent = findViewById(R.id.textPreviewContent);
        textPreviewInfo = findViewById(R.id.textPreviewInfo);

        createContent = findViewById(R.id.createContent);
        previewSection = findViewById(R.id.mainBarcodePreview);
        bottomDock = findViewById(R.id.bottomDock);

        qrContentTypeSection = findViewById(R.id.qrContentTypeSection);
        qrContentTypeDropdown = findViewById(R.id.qrContentTypeDropdown);

        bottomNavigation = findViewById(R.id.bottomNavigation);
    }

    private void initializeWindowInsets() {

        WindowsInsetHelper.applySystemBarInsets(
                findViewById(R.id.main)
        );
    }

    private void initializeViewModel() {

        mainViewModel = new ViewModelProvider(this)
                .get(MainViewModel.class);
    }

    private void initializeControllers() {

        initializeInputController();

        QrTemplateController qrTemplateController = new QrTemplateController(
                qrContentTypeSection,
                qrContentTypeDropdown,
                findViewById(R.id.barcodeContentLabel),
                contentInputLayout,
                inputController
        );

        restoreController = new BarcodeRestoreController(
                mainViewModel,
                inputController,
                qrTemplateController,
                inputName
        );

        initializePreviewController();
        initializeActionController();
    }

    private void initializeInputController() {

        inputController = new BarcodeInputController(
                mainViewModel,
                inputContent,
                contentInputLayout,
                findViewById(R.id.barcodeFormatDropdown),
                findViewById(R.id.textFormatCount),
                qrContentTypeSection,
                qrContentTypeDropdown
        );

        inputController.setOnBarcodeFormatChangedListener(
                format -> inputController.refreshPreviewNow()
        );
    }

    private void initializePreviewController() {

        previewController = new BarcodePreviewController(
                mainViewModel,
                inputController,
                imagePreview,
                previewPlaceholder,
                textPlaceholder,
                textPreviewFormat,
                textPreviewContent,
                textPreviewInfo
        );

        previewController.observeBarcode(this);
    }

    private void initializeActionController() {

        actionController = new BarcodeActionController(
                this,
                mainViewModel,
                buttonSaveBarcode,
                this::openHistory,
                csvExportLauncher
        );
    }

    // Input handling
    private void setupInputHandling() {

        inputController.setupTextWatchers(
                inputName,
                previewController
        );
    }

    // Barcode actions
    // Barcode actions
    private void setupBarcodeActions() {

        buttonSaveBarcode.setOnClickListener(
                view -> actionController.saveBarcode()
        );

        /*
        buttonExportBarcode.setOnClickListener(
                view -> actionController.showExportMenu()
        );
        */

        findViewById(R.id.buttonMoreActions).setOnClickListener(
                view -> showBarcodeActionsSheet()
        );
    }

    // Barcode actions bottom sheet
    private void showBarcodeActionsSheet() {

        BottomSheetDialog dialog = new BottomSheetDialog(this);

        View sheetView = getLayoutInflater().inflate(
                R.layout.layout_main_bottom_sheet_barcode_actions,
                findViewById(android.R.id.content),
                false
        );

        dialog.setContentView(sheetView);

        // Share
        sheetView.findViewById(R.id.buttonShare).setOnClickListener(view -> {
            dialog.dismiss();
            actionController.shareBarcodeImage();
        });

        // Customize
        sheetView.findViewById(R.id.buttonCustomizeBarcode).setOnClickListener(view -> {
            dialog.dismiss();
            actionController.customizeBarcode();
        });

        // Print
        sheetView.findViewById(R.id.buttonPrintText).setOnClickListener(view -> {
            dialog.dismiss();
            actionController.printBarcodeImage();
        });

        // Expand
        sheetView.findViewById(R.id.buttonEnlarge).setOnClickListener(view -> {
            dialog.dismiss();
            actionController.openEnlargedPreview();
        });

        dialog.show();
    }

    // Activity result launchers
    private void initializeLaunchers() {

        registerHistoryLauncher();
        registerCsvExportLauncher();
    }

    private void registerHistoryLauncher() {

        historyLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {

                    if (result.getResultCode() != RESULT_OK
                            || result.getData() == null) {
                        return;
                    }

                    Intent data = result.getData();

                    int selectedTab = data.getIntExtra(
                            EXTRA_SELECTED_TAB,
                            R.id.nav_create
                    );

                    // Restore barcode data when returning from Edit.
                    if (data.hasExtra(
                            BarcodeActionController.EXTRA_BARCODE_CONTENT
                    )) {

                        // Focus on the barcode name field after restoring data.
                        inputName.post(() -> {
                            inputName.requestFocus();
                            inputName.setSelection(inputName.getText().length());
                        });

                        loadSavedBarcode(data);
                    }

                    bottomNavigation.setSelectedItemId(selectedTab);
                }
        );
    }

    private void registerCsvExportLauncher() {

        csvExportLauncher = registerForActivityResult(
                new ActivityResultContracts.CreateDocument("text/csv"),
                uri -> {

                    if (uri != null && actionController != null) {
                        actionController.writeBarcodeCsv(uri);
                    }
                }
        );
    }

    // Saved barcode handling
    private void loadSavedBarcode() {

        loadSavedBarcode(getIntent());
    }

    private void loadSavedBarcode(Intent intent) {

        if (restoreController != null) {
            restoreController.restoreBarcode(intent);
        }
    }

    // Navigation
    private void setupBottomNavigation() {

        BottomNavigationHelper.setup(
                bottomNavigation,
                R.id.nav_create,
                new BottomNavigationHelper.Listener() {

                    @Override
                    public void onCreateSelected() {
                        // No additional action required.
                    }

                    @Override
                    public void onAdvancedSelected() {

                        startActivity(
                                new Intent(
                                        MainActivity.this,
                                        AdvancedActivity.class
                                )
                        );
                    }

                    @Override
                    public void onHistorySelected() {
                        openHistory();
                    }
                }
        );
    }

    private void setupSettingsNavigation() {

        findViewById(R.id.buttonSettings).setOnClickListener(view -> {

            Intent intent = new Intent(
                    MainActivity.this,
                    OptionsActivity.class
            );

            startActivity(intent);
        });
    }

    private void openHistory() {

        historyLauncher.launch(
                new Intent(this, HistoryActivity.class)
        );
    }

    private void setupKeyboardHandling() {
        ViewCompat.setOnApplyWindowInsetsListener(createContent, (view, insets) -> {
            boolean keyboardVisible =
                    insets.isVisible(WindowInsetsCompat.Type.ime());

            previewSection.setVisibility(
                    keyboardVisible ? View.GONE : View.VISIBLE
            );

            bottomDock.setVisibility(
                    keyboardVisible ? View.GONE : View.VISIBLE
            );

            return insets;
        });

        ViewCompat.requestApplyInsets(createContent);
    }


    private void initializeAgeVerification() {

        Toast.makeText(
                this,
                "Age verification started",
                Toast.LENGTH_LONG
        ).show();

        Log.d("BarLineXAge", "Starting age verification.");

        AgeSignalState.startTimeout();

        ageVerification = new UnconstitutionalAgeVerification(
                getApplicationContext()
        );

        ageVerification.checkApplicableFeatures(
                new UnconstitutionalAgeVerification.Callback() {

                    @Override
                    public void onApplicableFeaturesChecked(
                            boolean mandatorySharingApplies) {

                        Log.d("BarLineXAge",
                                "Applicable features checked. Mandatory sharing: "
                                        + mandatorySharingApplies);

                        if (isFinishing() || isDestroyed()) {
                            Log.d("BarLineXAge", "Activity is finishing.");
                            AgeSignalState.setAdsAllowed(false);
                            return;
                        }

                        Log.d("BarLineXAge", "Requesting Age Signals access.");

                        ageVerification.requestAgeSignals(MainActivity.this, this);
                    }

                    @Override
                    public void onAgeSignalsShared(
                            Integer ageLower, Integer ageUpper) {

                        Log.d("BarLineXAge",
                                "Age Signals shared. Lower: " + ageLower
                                        + ", Upper: " + ageUpper);

                        boolean adultConfirmed =
                                ageLower != null && ageLower >= 18;

                        Log.d("BarLineXAge",
                                "Adult confirmed: " + adultConfirmed);

                        AgeSignalState.setAdsAllowed(adultConfirmed);
                    }

                    @Override
                    public void onNotShared() {
                        Log.d("BarLineXAge", "Age Signals: NOT_SHARED.");
                        AgeSignalState.setAdsAllowed(false);
                    }

                    @Override
                    public void onVerificationRequired() {
                        Log.d("BarLineXAge",
                                "Age Signals: VERIFICATION_REQUIRED.");
                        AgeSignalState.setAdsAllowed(false);
                    }

                    @Override
                    public void onError(Exception exception) {
                        Log.e("BarLineXAge",
                                "Age Signals error.", exception);
                        AgeSignalState.setAdsAllowed(false);
                    }
                }
        );
    }

}
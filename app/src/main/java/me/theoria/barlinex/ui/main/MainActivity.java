package me.theoria.barlinex.ui.main;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputLayout;

import me.theoria.barlinex.R;
import me.theoria.barlinex.ui.advanced.AdvancedActivity;
import me.theoria.barlinex.ui.common.BottomNavigationHelper;
import me.theoria.barlinex.ui.common.KeyboardVisibilityHelper;
import me.theoria.barlinex.ui.common.SplashScreenHelper;
import me.theoria.barlinex.ui.common.WindowsInsetHelper;
import me.theoria.barlinex.ui.controller.BarcodeActionController;
import me.theoria.barlinex.ui.controller.BarcodeInputController;
import me.theoria.barlinex.ui.controller.BarcodePreviewController;
import me.theoria.barlinex.ui.controller.BarcodeRestoreController;
import me.theoria.barlinex.ui.controller.QrTemplateController;
import me.theoria.barlinex.ui.history.HistoryActivity;
import me.theoria.barlinex.ui.settings.SettingsActivity;
import me.theoria.barlinex.util.AgeVerificationCoordinator;

public class MainActivity extends AppCompatActivity {

    public static final String EXTRA_SELECTED_TAB = "selected_tab";

    // Barcode input fields.
    private EditText inputName;
    private EditText inputContent;
    private TextInputLayout contentInputLayout;

    // Barcode action buttons.
    private MaterialButton buttonSaveBarcode;
    private MaterialButton buttonClearBarcode;

    // Barcode preview views.
    private ImageView imagePreview;
    private View previewPlaceholder;
    private TextView textPlaceholder;
    private TextView textPreviewFormat;
    private TextView textPreviewContent;
    private TextView textPreviewInfo;

    // Main screen layout sections.
    private View previewSection;
    private View bottomDock;
    private ScrollView createContent;

    // Main navigation.
    private BottomNavigationView bottomNavigation;

    // QR code content type controls.
    private View qrContentTypeSection;
    private MaterialAutoCompleteTextView qrContentTypeDropdown;

    // Main screen state.
    private MainViewModel mainViewModel;

    // Barcode functionality controllers.
    private BarcodeInputController inputController;
    private BarcodePreviewController previewController;
    private BarcodeActionController actionController;
    private BarcodeRestoreController restoreController;

    // Activity result launchers.
    private ActivityResultLauncher<String> csvExportLauncher;
    private ActivityResultLauncher<Intent> historyLauncher;

    // Activity lifecycle.
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Install and display the application splash screen.
        SplashScreenHelper.install(this);

        // Inflate the main screen layout.
        setContentView(R.layout.activity_main);

        // Bind views and apply system window insets.
        initializeViews();
        initializeWindowInsets();

        // Adjust the preview and bottom dock when the keyboard opens or closes.
        new KeyboardVisibilityHelper(
                createContent,
                previewSection,
                bottomDock
        ).setup();

        // Initialize screen state, activity results, and barcode controllers.
        initializeViewModel();
        initializeLaunchers();
        initializeControllers();

        // Set up input listeners, navigation, and barcode actions.
        setupInputHandling();
        setupSettingsNavigation();
        setupBarcodeActions();
        setupBottomNavigation();

        // Initialize the barcode preview labels.
        previewController.updatePreviewLabels();

        // Restore barcode data if the Activity was launched with barcode details.
        loadSavedBarcode();

        // Initialize age verification and ad eligibility.
        new AgeVerificationCoordinator(this).initialize();
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (bottomDock != null) {
            bottomDock.setVisibility(View.VISIBLE);
        }

        if (previewSection != null) {
            previewSection.setVisibility(View.VISIBLE);
        }
    }

    @Override
    protected void onDestroy() {

        // Release input controller resources and listeners.
        if (inputController != null) {
            inputController.cleanup();
        }

        super.onDestroy();
    }

    // View initialization.

    /**
     * Binds the main screen views to their corresponding layout resources.
     */
    private void initializeViews() {

        inputName = findViewById(R.id.barcodeUserName);
        inputContent = findViewById(R.id.barcodeUserContent);
        contentInputLayout = findViewById(R.id.barcodeUserContentLayout);

        buttonSaveBarcode = findViewById(R.id.buttonSaveBarcodeToDB);
        buttonClearBarcode = findViewById(R.id.buttonClearBarcode);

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

    /**
     * Applies system bar insets to the main screen layout.
     */
    private void initializeWindowInsets() {

        WindowsInsetHelper.applySystemBarInsets(
                findViewById(R.id.main)
        );
    }

    /**
     * Initializes the Activity's ViewModel.
     */
    private void initializeViewModel() {

        mainViewModel = new ViewModelProvider(this)
                .get(MainViewModel.class);
    }

    /**
     * Initializes the barcode controllers and connects their dependencies.
     */
    private void initializeControllers() {

        initializeInputController();

        // Configure QR content templates using the input controller.
        QrTemplateController qrTemplateController = new QrTemplateController(
                qrContentTypeSection,
                qrContentTypeDropdown,
                findViewById(R.id.barcodeContentLabel),
                contentInputLayout,
                inputController
        );

        // Handle restoring barcode data from saved entries or incoming Intents.
        restoreController = new BarcodeRestoreController(
                mainViewModel,
                inputController,
                qrTemplateController,
                inputName
        );

        initializePreviewController();
        initializeActionController();
    }

    /**
     * Initializes barcode input handling and format selection.
     */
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

        // Refresh the preview immediately when the barcode format changes.
        inputController.setOnBarcodeFormatChangedListener(
                format -> inputController.refreshPreviewNow()
        );
    }

    /**
     * Initializes barcode preview rendering and observation.
     */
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

        // Observe barcode state changes using the Activity lifecycle.
        previewController.observeBarcode(this);
    }

    /**
     * Initializes barcode actions and connects the history and export callbacks.
     */
    private void initializeActionController() {

        actionController = new BarcodeActionController(
                this,
                mainViewModel,
                buttonSaveBarcode,
                this::openHistory,
                csvExportLauncher
        );
    }

    // Input handling.

    /**
     * Registers text watchers for barcode input and preview updates.
     */
    private void setupInputHandling() {

        inputController.setupTextWatchers(
                inputName,
                previewController
        );
    }

    // Barcode actions.

    /**
     * Connects the save, clear, and more-actions buttons.
     */
    private void setupBarcodeActions() {

        // Save the current barcode through the action controller.
        buttonSaveBarcode.setOnClickListener(
                view -> actionController.saveBarcode()
        );

        // Clear the barcode name and content fields.
        buttonClearBarcode.setOnClickListener(view -> {
            inputName.setText("");
            inputContent.setText("");
        });

        // Open the barcode actions bottom sheet.
        findViewById(R.id.buttonMoreActions).setOnClickListener(
                view -> showBarcodeActionsSheet()
        );
    }

    /**
     * Displays the bottom sheet containing additional barcode actions.
     */
    private void showBarcodeActionsSheet() {

        new BarcodeActionsBottomSheet(this, actionController).show();
    }

    // Activity result launchers.

    /**
     * Registers the Activity result launchers used by the main screen.
     */
    private void initializeLaunchers() {

        registerHistoryLauncher();
        registerCsvExportLauncher();
    }

    /**
     * Handles results returned from the barcode history Activity.
     */
    private void registerHistoryLauncher() {

        historyLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {

                    // Ignore canceled results or missing result data.
                    if (result.getResultCode() != RESULT_OK
                            || result.getData() == null) {
                        return;
                    }

                    Intent data = result.getData();

                    // Restore the previously selected navigation tab.
                    int selectedTab = data.getIntExtra(
                            EXTRA_SELECTED_TAB,
                            R.id.nav_create
                    );

                    // Restore barcode data when returning from Edit.
                    if (data.hasExtra(
                            BarcodeActionController.EXTRA_BARCODE_CONTENT
                    )) {

                        // Focus the barcode name field and move the cursor to the end.
                        inputName.post(() -> {
                            inputName.requestFocus();
                            inputName.setSelection(inputName.getText().length());
                        });

                        loadSavedBarcode(data);
                    }

                    // Return to the requested navigation tab.
                    bottomNavigation.setSelectedItemId(selectedTab);
                }
        );
    }

    /**
     * Registers the CSV file creation launcher.
     */
    private void registerCsvExportLauncher() {

        csvExportLauncher = registerForActivityResult(
                new ActivityResultContracts.CreateDocument("text/csv"),
                uri -> {

                    // Write the CSV file when a destination has been selected.
                    if (uri != null && actionController != null) {
                        actionController.writeBarcodeCsv(uri);
                    }
                }
        );
    }

    // Saved barcode handling.

    /**
     * Restores barcode data from the Activity's launch Intent.
     */
    private void loadSavedBarcode() {

        loadSavedBarcode(getIntent());
    }

    /**
     * Restores barcode data from the provided Intent.
     */
    private void loadSavedBarcode(Intent intent) {

        if (restoreController != null) {
            restoreController.restoreBarcode(intent);
        }
    }

    // Navigation.

    /**
     * Configures the main bottom navigation destinations.
     */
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

                        // Open the advanced barcode tools screen.
                        startActivity(
                                new Intent(
                                        MainActivity.this,
                                        AdvancedActivity.class
                                )
                        );
                    }

                    @Override
                    public void onHistorySelected() {

                        // Open barcode history.
                        openHistory();
                    }
                }
        );
    }

    /**
     * Opens the application settings screen.
     */
    private void setupSettingsNavigation() {

        findViewById(R.id.buttonSettings).setOnClickListener(view -> {

            Intent intent = new Intent(
                    MainActivity.this,
                    SettingsActivity.class
            );

            startActivity(intent);
        });
    }

    /**
     * Launches barcode history using the registered Activity result launcher.
     */
    private void openHistory() {

        historyLauncher.launch(
                new Intent(this, HistoryActivity.class)
        );
    }
}

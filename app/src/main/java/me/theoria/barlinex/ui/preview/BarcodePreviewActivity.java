package me.theoria.barlinex.ui.preview;

import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.button.MaterialButton;
import com.google.zxing.BarcodeFormat;

import java.util.Locale;

import me.theoria.barlinex.R;
import me.theoria.barlinex.domain.barcode.BarcodeContentAnalyzer;
import me.theoria.barlinex.domain.barcode.BarcodeStatistics;
import me.theoria.barlinex.ui.common.BarcodeContentLinkHelper;
import me.theoria.barlinex.ui.controller.BarcodeActionController;
import me.theoria.barlinex.ui.history.BarcodeHistoryAdapter;
import me.theoria.barlinex.ui.main.MainViewModel;
import me.theoria.barlinex.ui.preview.chart.BarcodeCharacterCharts.CharacterCompositionChart;
import me.theoria.barlinex.ui.preview.chart.BarcodeCharacterCharts.CharacterFrequencyChart;
import me.theoria.barlinex.ui.preview.chart.BarcodeCharacterCharts.CharacterPositionChart;

/**
 * Coordinates the barcode preview screen and its UI components.
 *
 * Barcode generation and statistics are handled by MainViewModel.
 * Character analysis is handled by BarcodeContentAnalyzer.
 * Statistics presentation is handled by BarcodeStatisticsRenderer.
 */
public class BarcodePreviewActivity extends AppCompatActivity {

    private static final String EXTRA_BARCODE_CONTENT = "barcode_content";
    private static final String EXTRA_BARCODE_FORMAT = "barcode_format";

    private static final String DEFAULT_BARCODE_NAME = "Untitled Barcode";
    private static final String DEFAULT_BARCODE_FORMAT = "QR_CODE";

    private static final String MESSAGE_NO_CONTENT =
            "No barcode content available";

    private static final String MESSAGE_NO_STATISTICS =
            "No statistics available";

    private ImageView barcodeImageView;

    private TextView barcodeNameTextView;
    private TextView barcodeContentTextView;
    private TextView barcodeFormatTextView;
    private TextView barcodeLengthTextView;

    private MaterialButton backButton;

    private LinearLayout barcodeContentContainer;
    private LinearLayout barcodeInformationContainer;

    private LinearLayout generalStatisticsContainer;
    private LinearLayout characterAnalysisContainer;
    private LinearLayout contentAnalysisContainer;
    private LinearLayout encodingDetailsContainer;
    private LinearLayout generationDetailsContainer;

    private FrameLayout characterCompositionContainer;
    private FrameLayout characterFrequencyContainer;
    private FrameLayout characterPositionContainer;

    private CharacterCompositionChart characterCompositionChart;
    private CharacterFrequencyChart characterFrequencyChart;
    private CharacterPositionChart characterPositionChart;

    private MainViewModel mainViewModel;

    private BarcodeStatisticsRenderer statisticsRenderer;

    private String currentBarcodeContent = "";

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_barcode_preview);

        initializeViews();

        initializeViewModel();
        initializeStatisticsRenderer();
        initializeCharts();

        configureLayout();
        configureListeners();

        observeBarcodeImage();
        observeBarcodeStatistics();

        loadBarcodeDetails();
    }

    /**
     * Resolves all views required by the preview screen.
     */
    private void initializeViews() {

        barcodeImageView = requireView(
                R.id.imageBarcode,
                "imageBarcode"
        );

        barcodeNameTextView = requireView(
                R.id.textBarcodeName,
                "textBarcodeName"
        );

        barcodeContentTextView = requireView(
                R.id.textBarcodeContent,
                "textBarcodeContent"
        );

        barcodeFormatTextView = requireView(
                R.id.textBarcodeFormat,
                "textBarcodeFormat"
        );

        barcodeLengthTextView = requireView(
                R.id.textBarcodeLength,
                "textBarcodeLength"
        );

        backButton = requireView(
                R.id.buttonBackBottom,
                "buttonBackBottom"
        );

        barcodeContentContainer = requireView(
                R.id.contentBarcodeContent,
                "contentBarcodeContent"
        );

        barcodeInformationContainer = requireView(
                R.id.contentBarcodeInformation,
                "contentBarcodeInformation"
        );

        generalStatisticsContainer = requireView(
                R.id.sectionGeneralStatistics,
                "sectionGeneralStatistics"
        );

        characterAnalysisContainer = requireView(
                R.id.sectionCharacterAnalysis,
                "sectionCharacterAnalysis"
        );

        contentAnalysisContainer = requireView(
                R.id.sectionContentAnalysis,
                "sectionContentAnalysis"
        );

        encodingDetailsContainer = requireView(
                R.id.sectionEncodingDetails,
                "sectionEncodingDetails"
        );

        generationDetailsContainer = requireView(
                R.id.sectionGenerationDetails,
                "sectionGenerationDetails"
        );

        characterCompositionContainer = requireView(
                R.id.chartCharacterComposition,
                "chartCharacterComposition"
        );

        characterFrequencyContainer = requireView(
                R.id.chartCharacterFrequency,
                "chartCharacterFrequency"
        );

        characterPositionContainer = requireView(
                R.id.chartCharacterPosition,
                "chartCharacterPosition"
        );
    }

    /**
     * Retrieves the existing application ViewModel.
     */
    private void initializeViewModel() {

        mainViewModel = new ViewModelProvider(this)
                .get(MainViewModel.class);
    }

    /**
     * Creates the component responsible for rendering statistics.
     */
    private void initializeStatisticsRenderer() {

        statisticsRenderer = new BarcodeStatisticsRenderer(
                this,
                generalStatisticsContainer,
                characterAnalysisContainer,
                contentAnalysisContainer,
                encodingDetailsContainer,
                generationDetailsContainer
        );
    }

    /**
     * Creates and attaches the three character analysis charts.
     */
    private void initializeCharts() {

        characterCompositionChart =
                new CharacterCompositionChart(this);

        characterFrequencyChart =
                new CharacterFrequencyChart(this);

        characterPositionChart =
                new CharacterPositionChart(this);

        attachChart(
                characterCompositionContainer,
                characterCompositionChart,
                ViewGroup.LayoutParams.MATCH_PARENT
        );

        attachChart(
                characterFrequencyContainer,
                characterFrequencyChart,
                ViewGroup.LayoutParams.MATCH_PARENT
        );

        attachChart(
                characterPositionContainer,
                characterPositionChart,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
    }

    /**
     * Attaches a chart to its corresponding XML container.
     */
    private void attachChart(
            @NonNull FrameLayout chartContainer,
            @NonNull View chart,
            int chartHeight
    ) {

        chartContainer.removeAllViews();

        chartContainer.addView(
                chart,
                new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        chartHeight
                )
        );
    }

    /**
     * Configures the initial visibility of the preview sections.
     */
    private void configureLayout() {

        barcodeContentContainer.setVisibility(View.VISIBLE);
        barcodeInformationContainer.setVisibility(View.VISIBLE);

        hideLegacyDropdown(R.id.buttonContentDropDown);
        hideLegacyDropdown(R.id.buttonDropDown);
    }

    /**
     * Hides obsolete dropdown controls when present in the XML layout.
     */
    private void hideLegacyDropdown(int viewId) {

        View dropdown = findViewById(viewId);

        if (dropdown != null) {
            dropdown.setVisibility(View.GONE);
        }
    }

    /**
     * Registers the preview screen's navigation listeners.
     */
    private void configureListeners() {
        backButton.setOnClickListener(view -> finish());
    }

    /**
     * Retrieves the barcode information supplied by the launching Activity.
     */
    private void loadBarcodeDetails() {

        String barcodeName = getIntent().getStringExtra(
                BarcodeActionController.EXTRA_BARCODE_NAME
        );

        String barcodeContent = getIntent().getStringExtra(
                EXTRA_BARCODE_CONTENT
        );

        String barcodeFormat = getIntent().getStringExtra(
                EXTRA_BARCODE_FORMAT
        );

        barcodeName = normalizeBarcodeName(barcodeName);
        barcodeContent = barcodeContent == null ? "" : barcodeContent;
        barcodeFormat = normalizeBarcodeFormat(barcodeFormat);

        currentBarcodeContent = barcodeContent;

        barcodeNameTextView.setText(barcodeName);

        barcodeContentTextView.setText(barcodeContent);

        BarcodeContentLinkHelper.makeClickable(
                this,
                barcodeContentTextView
        );

        barcodeFormatTextView.setText(
                formatBarcodeDisplayName(barcodeFormat)
        );

        if (currentBarcodeContent.isEmpty()) {

            barcodeLengthTextView.setText(MESSAGE_NO_CONTENT);

            clearStatistics();
            clearCharts();

            return;
        }

        renderCharacterCharts(currentBarcodeContent);

        generateBarcode(
                currentBarcodeContent,
                barcodeFormat
        );
    }

    @NonNull
    private String normalizeBarcodeName(@Nullable String barcodeName) {

        if (barcodeName == null || barcodeName.trim().isEmpty()) {
            return DEFAULT_BARCODE_NAME;
        }

        return barcodeName;
    }

    @NonNull
    private String normalizeBarcodeFormat(@Nullable String barcodeFormat) {

        if (barcodeFormat == null || barcodeFormat.trim().isEmpty()) {
            return DEFAULT_BARCODE_FORMAT;
        }

        return barcodeFormat;
    }

    /**
     * Analyzes the barcode content and updates each chart.
     */
    private void renderCharacterCharts(@NonNull String content) {

        BarcodeContentAnalyzer.CharacterAnalysis characterAnalysis =
                BarcodeContentAnalyzer.analyze(content);

        characterCompositionChart.setData(characterAnalysis);
        characterFrequencyChart.setData(characterAnalysis);
        characterPositionChart.setData(characterAnalysis);
    }

    /**
     * Resets all chart components to their empty state.
     */
    private void clearCharts() {

        BarcodeContentAnalyzer.CharacterAnalysis emptyAnalysis =
                BarcodeContentAnalyzer.analyze("");

        if (characterCompositionChart != null) {
            characterCompositionChart.setData(emptyAnalysis);
        }

        if (characterFrequencyChart != null) {
            characterFrequencyChart.setData(emptyAnalysis);
        }

        if (characterPositionChart != null) {
            characterPositionChart.setData(emptyAnalysis);
        }
    }

    /**
     * Validates the barcode format and delegates generation to MainViewModel.
     */
    private void generateBarcode(
            @NonNull String content,
            @NonNull String formatValue
    ) {

        final BarcodeFormat barcodeFormat;

        try {

            barcodeFormat = BarcodeFormat.valueOf(
                    formatValue.trim().toUpperCase(Locale.ROOT)
            );

        } catch (IllegalArgumentException exception) {

            barcodeFormatTextView.setText(formatValue);

            barcodeLengthTextView.setText(
                    "Unsupported barcode format"
            );

            clearStatistics();
            clearCharts();

            return;
        }

        mainViewModel.generateBarcode(
                content,
                barcodeFormat,
                false
        );
    }

    /**
     * Converts ZXing format identifiers into readable display names.
     */
    @NonNull
    private String formatBarcodeDisplayName(@Nullable String format) {

        if (format == null || format.trim().isEmpty()) {
            return "Barcode";
        }

        switch (format.trim().toUpperCase(Locale.ROOT)) {

            case "QR_CODE":
                return "QR Code";

            case "CODE_128":
                return "Code 128";

            case "CODE_39":
                return "Code 39";

            case "EAN_13":
                return "EAN-13";

            case "EAN_8":
                return "EAN-8";

            case "UPC_A":
                return "UPC-A";

            case "UPC_E":
                return "UPC-E";

            case "ITF":
                return "ITF";

            default:
                return format.replace("_", " ");
        }
    }

    /**
     * Observes generated barcode images and updates the preview.
     */
    private void observeBarcodeImage() {

        mainViewModel.getBarcodeImage().observe(
                this,
                bitmap -> {

                    if (bitmap != null) {
                        barcodeImageView.setImageBitmap(bitmap);
                    } else {
                        barcodeImageView.setImageDrawable(null);
                    }
                }
        );
    }

    /**
     * Observes barcode statistics and delegates their presentation
     * to BarcodeStatisticsRenderer.
     */
    private void observeBarcodeStatistics() {

        mainViewModel.getBarcodeStatistics().observe(
                this,
                statistics -> {

                    if (statistics == null) {

                        barcodeLengthTextView.setText(
                                currentBarcodeContent.isEmpty()
                                        ? MESSAGE_NO_CONTENT
                                        : MESSAGE_NO_STATISTICS
                        );

                        clearStatistics();
                        return;
                    }

                    barcodeLengthTextView.setText(
                            statistics.getCharacterCount()
                                    + " characters  •  "
                                    + statistics.getByteCount()
                                    + " bytes"
                    );

                    statisticsRenderer.render(statistics);
                }
        );
    }

    /**
     * Clears all dynamically generated statistics sections.
     */
    private void clearStatistics() {
        statisticsRenderer.clear();
    }

    /**
     * Retrieves a required view and reports missing XML references immediately.
     */
    @NonNull
    private <T extends View> T requireView(
            int viewId,
            @NonNull String viewName
    ) {

        T view = findViewById(viewId);

        if (view == null) {
            throw new IllegalStateException(
                    "Required view is missing from activity_barcode_preview.xml: "
                            + viewName
            );
        }

        return view;
    }
}

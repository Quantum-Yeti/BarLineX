package me.theoria.barlinex.ui.history;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.MultiFormatWriter;
import com.google.zxing.common.BitMatrix;

import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;

import me.theoria.barlinex.R;
import me.theoria.barlinex.data.local.BarcodeEntity;
import me.theoria.barlinex.ui.advanced.AdvancedActivity;
import me.theoria.barlinex.ui.common.BottomNavigationHelper;
import me.theoria.barlinex.ui.common.WindowsInsetHelper;
import me.theoria.barlinex.ui.controller.BarcodeActionController;
import me.theoria.barlinex.ui.main.MainActivity;
import me.theoria.barlinex.ui.settings.SettingsActivity;
import me.theoria.barlinex.ui.preview.BarcodePreviewActivity;

public class HistoryActivity extends AppCompatActivity {

    // Views
    private BarcodeHistoryAdapter adapter;
    private RecyclerView recyclerHistory;
    private View historyEmptyContainer;

    private TextView textHistoryCount;
    private TextView textHistoryEmpty;

    private TextInputEditText editHistorySearch;
    private BottomNavigationView bottomNavigationView;

    // ViewModel
    private HistoryViewModel historyViewModel;

    // Lifecycle
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_history);

        WindowsInsetHelper.applySystemBarInsets(
                findViewById(R.id.historyRoot)
        );

        initializeViews();
        initializeViewModel();
        setupRecyclerView();
        setupSearch();
        setupSettingsNavigation();
        observeBarcodes();
        setupBottomNavigation();
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (historyViewModel != null) {
            historyViewModel.loadBarcodes();
        }
    }

    // Initialization
    private void initializeViews() {

        recyclerHistory = findViewById(R.id.recyclerHistory);
        historyEmptyContainer = findViewById(R.id.historyEmptyContainer);

        textHistoryCount = findViewById(R.id.textHistoryCount);
        textHistoryEmpty = findViewById(R.id.textHistoryEmpty);

        editHistorySearch = findViewById(R.id.editHistorySearch);
        bottomNavigationView = findViewById(R.id.bottomNavigation);
    }

    private void initializeViewModel() {

        historyViewModel = new ViewModelProvider(this)
                .get(HistoryViewModel.class);

        adapter = new BarcodeHistoryAdapter(
                this::openBarcode,
                this::deleteBarcode,
                this::toggleFavorite,
                this::editBarcode,
                this::exportBarcode
        );
    }

    private void setupRecyclerView() {

        recyclerHistory.setLayoutManager(
                new LinearLayoutManager(this)
        );

        recyclerHistory.setAdapter(adapter);
    }

    // Search
    private void setupSearch() {

        editHistorySearch.addTextChangedListener(new TextWatcher() {

            @Override
            public void beforeTextChanged(
                    CharSequence s,
                    int start,
                    int count,
                    int after
            ) {
            }

            @Override
            public void onTextChanged(
                    CharSequence s,
                    int start,
                    int before,
                    int count
            ) {
                filterHistory(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    private void filterHistory(String query) {

        adapter.filter(query);
        updateHistoryDisplay();
    }

    // History
    private void observeBarcodes() {

        historyViewModel.getBarcodes().observe(this, barcodes -> {

            adapter.setBarcodes(barcodes);

            String query = getSearchQuery();
            adapter.filter(query);

            int count = barcodes == null ? 0 : barcodes.size();

            textHistoryCount.setText(count + " saved");

            updateHistoryDisplay();
        });
    }

    private String getSearchQuery() {

        return editHistorySearch.getText() == null
                ? ""
                : editHistorySearch.getText().toString().trim();
    }

    private void updateHistoryDisplay() {

        boolean hasResults = adapter.getItemCount() > 0;
        boolean hasSearchQuery = !getSearchQuery().isEmpty();

        historyEmptyContainer.setVisibility(
                hasResults ? View.GONE : View.VISIBLE
        );

        recyclerHistory.setVisibility(
                hasResults ? View.VISIBLE : View.GONE
        );

        if (!hasResults) {

            textHistoryEmpty.setText(
                    hasSearchQuery
                            ? "No barcodes match your search. \nTry a different name, value, or format."
                            : "Barcodes you save will appear here. \nCreate your first barcode to get started."
            );
        }
    }

    // Preview
    private void openBarcode(BarcodeEntity barcode) {

        Intent intent = new Intent(
                this,
                BarcodePreviewActivity.class
        );

        intent.putExtra(
                BarcodeActionController.EXTRA_BARCODE_NAME,
                barcode.barcodeName
        );

        intent.putExtra(
                BarcodeActionController.EXTRA_BARCODE_CONTENT,
                barcode.barcodeContent
        );

        intent.putExtra(
                BarcodeActionController.EXTRA_BARCODE_FORMAT,
                barcode.barcodeFormat
        );

        startActivity(intent);
    }

    // Favorite
    private void toggleFavorite(BarcodeEntity barcode) {

        historyViewModel.toggleFavorite(barcode);
    }

    // Delete
    private void deleteBarcode(BarcodeEntity barcode) {

        historyViewModel.deleteBarcode(
                barcode,
                () -> Toast.makeText(
                        this,
                        "Barcode deleted",
                        Toast.LENGTH_SHORT
                ).show(),
                error -> Toast.makeText(
                        this,
                        "Unable to delete barcode",
                        Toast.LENGTH_SHORT
                ).show()
        );
    }

    // Edit Barcode
    private void editBarcode(BarcodeEntity barcode) {

        Intent result = new Intent();

        result.putExtra(
                MainActivity.EXTRA_SELECTED_TAB,
                R.id.nav_create
        );

        result.putExtra(
                BarcodeActionController.EXTRA_BARCODE_ID,
                barcode.id
        );

        result.putExtra(
                BarcodeActionController.EXTRA_BARCODE_NAME,
                barcode.barcodeName
        );

        result.putExtra(
                BarcodeActionController.EXTRA_BARCODE_CONTENT,
                barcode.barcodeContent
        );

        result.putExtra(
                BarcodeActionController.EXTRA_BARCODE_FORMAT,
                barcode.barcodeFormat
        );

        result.putExtra(
                BarcodeActionController.EXTRA_BARCODE_NOTE,
                barcode.barcodeNote
        );

        result.putExtra(
                BarcodeActionController.EXTRA_BARCODE_CATEGORY,
                barcode.barcodeCategory
        );

        setResult(RESULT_OK, result);
        finish();
    }

    /**
     * Exports the selected saved barcode as a PNG image.
     *
     * @param barcode Saved barcode selected from History.
     */
    private void exportBarcode(BarcodeEntity barcode) {

        if (barcode == null
                || barcode.barcodeContent == null
                || barcode.barcodeContent.trim().isEmpty()
                || barcode.barcodeFormat == null) {

            Toast.makeText(
                    this,
                    "Unable to export barcode",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        Bitmap bitmap = null;

        try {

            BarcodeFormat format = parseBarcodeFormat(barcode.barcodeFormat);

            if (format == null) {
                throw new IllegalArgumentException("Unsupported barcode format");
            }

            boolean isQrCode = format == BarcodeFormat.QR_CODE;

            int width = isQrCode ? 1000 : 1200;
            int height = isQrCode ? 1000 : 400;

            Map<EncodeHintType, Object> hints =
                    new EnumMap<>(EncodeHintType.class);

            hints.put(EncodeHintType.MARGIN, 2);

            BitMatrix matrix = new MultiFormatWriter().encode(
                    barcode.barcodeContent,
                    format,
                    width,
                    height,
                    hints
            );

            int matrixWidth = matrix.getWidth();
            int matrixHeight = matrix.getHeight();

            int[] pixels = new int[matrixWidth * matrixHeight];

            for (int y = 0; y < matrixHeight; y++) {
                for (int x = 0; x < matrixWidth; x++) {

                    pixels[y * matrixWidth + x] =
                            matrix.get(x, y) ? Color.BLACK : Color.WHITE;
                }
            }

            bitmap = Bitmap.createBitmap(
                    matrixWidth,
                    matrixHeight,
                    Bitmap.Config.ARGB_8888
            );

            bitmap.setPixels(
                    pixels,
                    0,
                    matrixWidth,
                    0,
                    0,
                    matrixWidth,
                    matrixHeight
            );

            BarcodeActionController.exportBarcodeImage(this, bitmap);

        } catch (Exception exception) {

            android.util.Log.e(
                    "HistoryActivity",
                    "Failed to generate barcode image for export",
                    exception
            );

            Toast.makeText(
                    this,
                    "Unable to export barcode image",
                    Toast.LENGTH_SHORT
            ).show();

        } finally {

            if (bitmap != null && !bitmap.isRecycled()) {
                bitmap.recycle();
            }
        }
    }

    /**
     * Converts a stored barcode format name into a ZXing format.
     */
    @Nullable
    private BarcodeFormat parseBarcodeFormat(String formatName) {

        if (formatName == null || formatName.trim().isEmpty()) {
            return null;
        }

        String normalized = formatName.trim()
                .toUpperCase(Locale.US)
                .replace(" ", "_")
                .replace("-", "_");

        try {
            return BarcodeFormat.valueOf(normalized);
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    // Navigation
    private void setupBottomNavigation() {

        BottomNavigationHelper.setup(
                bottomNavigationView,
                R.id.nav_history,
                new BottomNavigationHelper.Listener() {

                    @Override
                    public void onCreateSelected() {
                        navigateToMain(R.id.nav_create);
                    }

                    @Override
                    public void onAdvancedSelected() {

                        startActivity(
                                new Intent(
                                        HistoryActivity.this,
                                        AdvancedActivity.class
                                )
                        );
                    }

                    @Override
                    public void onHistorySelected() {
                        // Already on History.
                    }
                }
        );
    }

    private void setupSettingsNavigation() {

        findViewById(R.id.buttonSettings).setOnClickListener(view -> {

            Intent intent = new Intent(
                    HistoryActivity.this,
                    SettingsActivity.class
            );

            startActivity(intent);
        });
    }

    private void navigateToMain(int selectedTab) {

        Intent result = new Intent();

        result.putExtra(
                MainActivity.EXTRA_SELECTED_TAB,
                selectedTab
        );

        setResult(RESULT_OK, result);
        finish();
    }
}
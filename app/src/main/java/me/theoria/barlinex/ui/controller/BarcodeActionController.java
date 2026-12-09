package me.theoria.barlinex.ui.controller;

import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.os.ParcelFileDescriptor;
import android.print.PageRange;
import android.print.PrintAttributes;
import android.print.PrintDocumentAdapter;
import android.print.PrintDocumentInfo;
import android.print.PrintManager;
import android.print.pdf.PrintedPdfDocument;
import android.util.Log;
import android.view.HapticFeedbackConstants;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.zxing.BarcodeFormat;

import java.io.IOException;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.Objects;

import me.theoria.barlinex.R;
import me.theoria.barlinex.data.repository.BarcodeRepository;
import me.theoria.barlinex.ui.common.BarcodeImageHelper;
import me.theoria.barlinex.ui.main.MainViewModel;
import me.theoria.barlinex.ui.preview.BarcodePreviewActivity;

/**
 * Handles barcode-related user actions, including saving, sharing,
 * copying, exporting, printing, and opening an enlarged preview.
 *
 * This controller coordinates UI actions with MainViewModel.
 * It does not own barcode-generation or database logic.
 */
public class BarcodeActionController {

    private static final String TAG = "BarcodeActionController";

    private static final String CSV_FILE_NAME = "BarLineX_Barcode.csv";
    private static final String CSV_HEADER = "Content,Format,Exported At\r\n";

    private static final String IMAGE_MIME_TYPE = "image/png";
    private static final String IMAGE_CLIP_LABEL = "Barcode Image";

    // Intent extras.
    // Kept public for compatibility with other app components.
    public static final String EXTRA_BARCODE_NAME = "barcode_name";
    public static final String EXTRA_BARCODE_CONTENT = "barcode_content";
    public static final String EXTRA_BARCODE_FORMAT = "barcode_format";
    public static final String EXTRA_BARCODE_ID = "barcode_id";
    public static final String EXTRA_BARCODE_NOTE = "barcode_note";
    public static final String EXTRA_BARCODE_CATEGORY = "barcode_category";

    // Dependencies.
    private final AppCompatActivity activity;
    private final MainViewModel mainViewModel;
    private final MaterialButton buttonSaveBarcode;
    private final Runnable onOpenHistory;
    private final ActivityResultLauncher<String> csvExportLauncher;

    // Temporary CSV export state.
    // These fields are cleared after the export attempt.
    @Nullable
    private String pendingCsvContent;

    @Nullable
    private BarcodeFormat pendingCsvFormat;

    /**
     * Creates the action controller.
     *
     * @param activity             Hosting activity.
     * @param mainViewModel        Shared barcode ViewModel.
     * @param buttonSaveBarcode    Save button used for feedback anchoring.
     * @param onOpenHistory        Callback for opening barcode history.
     * @param csvExportLauncher   Activity result launcher for CSV creation.
     */
    public BarcodeActionController(
            @NonNull AppCompatActivity activity,
            @NonNull MainViewModel mainViewModel,
            @NonNull MaterialButton buttonSaveBarcode,
            @NonNull Runnable onOpenHistory,
            @NonNull ActivityResultLauncher<String> csvExportLauncher
    ) {
        this.activity = Objects.requireNonNull(activity);
        this.mainViewModel = Objects.requireNonNull(mainViewModel);
        this.buttonSaveBarcode = Objects.requireNonNull(buttonSaveBarcode);
        this.onOpenHistory = Objects.requireNonNull(onOpenHistory);
        this.csvExportLauncher = Objects.requireNonNull(csvExportLauncher);
    }

    // Save
    /**
     * Saves the currently generated barcode to the database.
     */
    public void saveBarcode() {

        String content = getCurrentContent();
        BarcodeFormat format = getSelectedFormat();

        if (content.isEmpty()) {
            showToast("Enter some text first");
            return;
        }

        mainViewModel.generateBarcodeAsync(
                content,
                format,
                true,
                new BarcodeRepository.SaveCallback() {

                    @Override
                    public void onSaved(long id) {
                        if (!isActivityAvailable()) {
                            return;
                        }

                        showSaveSuccess();
                    }

                    @Override
                    public void onError(Exception error) {

                        Log.e(TAG, "Failed to save barcode", error);

                        if (!isActivityAvailable()) {
                            return;
                        }

                        showSnackbar(
                                "Barcode generated, but could not be saved",
                                Snackbar.LENGTH_LONG
                        );
                    }
                },
                success -> {

                    if (success && isActivityAvailable()) {

                        int feedbackType =
                                Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
                                        ? HapticFeedbackConstants.CONFIRM
                                        : HapticFeedbackConstants.VIRTUAL_KEY;

                        buttonSaveBarcode.performHapticFeedback(feedbackType);
                    }
                }
        );
    }

    // Share
    /**
     * Shares the current barcode image through Android's system share sheet.
     */
    public void shareBarcodeImage() {

        Bitmap bitmap = getCurrentBarcodeImage();

        if (bitmap == null) {
            showToast("Generate a barcode first");
            return;
        }

        try {

            Uri imageUri = BarcodeImageHelper.createShareableImageUri(
                    activity,
                    bitmap
            );

            Intent sendIntent = new Intent(Intent.ACTION_SEND);
            sendIntent.setType(IMAGE_MIME_TYPE);
            sendIntent.putExtra(Intent.EXTRA_STREAM, imageUri);

            sendIntent.setClipData(
                    ClipData.newUri(
                            activity.getContentResolver(),
                            IMAGE_CLIP_LABEL,
                            imageUri
                    )
            );

            sendIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

            Intent chooser = Intent.createChooser(
                    sendIntent,
                    "Share barcode image"
            );

            activity.startActivity(chooser);

        } catch (IOException | SecurityException | ActivityNotFoundException e) {

            Log.e(TAG, "Failed to share barcode image", e);

            showToast("Unable to share barcode image");
        }
    }

    // Copy
    /**
     * Copies the barcode image URI to the system clipboard.
     */
    public void copyBarcodeImage() {

        Bitmap bitmap = getCurrentBarcodeImage();

        if (bitmap == null) {
            showToast("Generate a barcode first");
            return;
        }

        try {

            Uri imageUri = BarcodeImageHelper.createShareableImageUri(
                    activity,
                    bitmap
            );

            ClipboardManager clipboardManager =
                    (ClipboardManager) activity.getSystemService(
                            Context.CLIPBOARD_SERVICE
                    );

            if (clipboardManager == null) {
                showToast("Clipboard is unavailable");
                return;
            }

            ClipData clipData = ClipData.newUri(
                    activity.getContentResolver(),
                    IMAGE_CLIP_LABEL,
                    imageUri
            );

            clipboardManager.setPrimaryClip(clipData);

            showToast("Barcode image copied");

        } catch (IOException | SecurityException e) {

            Log.e(TAG, "Failed to copy barcode image", e);

            showToast("Unable to copy barcode image");
        }
    }

    // Export PNG
    /**
     * Saves the current barcode image using BarcodeImageHelper.
     */
    /**
     * Saves the currently generated barcode image.
     */
    public void exportBarcodeImage() {

        Bitmap bitmap = getCurrentBarcodeImage();

        if (bitmap == null) {
            showToast("No barcode image available. Generate one first.");
            return;
        }

        exportBarcodeImage(activity, bitmap);
    }

    /**
     * Saves a supplied barcode image using the shared image helper.
     *
     * @param activity Hosting activity.
     * @param bitmap   Barcode image to export.
     */
    public static void exportBarcodeImage(
            @NonNull AppCompatActivity activity,
            @Nullable Bitmap bitmap
    ) {

        if (activity.isFinishing() || activity.isDestroyed()) {
            return;
        }

        if (bitmap == null || bitmap.isRecycled()) {
            Toast.makeText(
                    activity,
                    "No barcode image available",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        try {

            BarcodeImageHelper.saveImage(activity, bitmap);

            Toast.makeText(
                    activity,
                    "PNG saved to Pictures/BarLineX",
                    Toast.LENGTH_SHORT
            ).show();

        } catch (IOException | SecurityException e) {

            Log.e(TAG, "Failed to save barcode PNG", e);

            Toast.makeText(
                    activity,
                    "Image save failed",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    // Export menu
    /**
     * Displays the available barcode export options.
     */
    public void showExportMenu() {

        String[] exportOptions = {
                "PNG Image",
                "CSV File"
        };

        new MaterialAlertDialogBuilder(activity)
                .setTitle("Export Barcode")
                .setItems(exportOptions, (dialog, which) -> {

                    switch (which) {

                        case 0:
                            exportBarcodeImage();
                            break;

                        case 1:
                            exportBarcodeCsv();
                            break;

                        default:
                            Log.w(TAG, "Unknown export option selected");
                            break;
                    }
                })
                .show();
    }

    // CSV export
    /**
     * Captures the current barcode data and launches Android's
     * document creation interface.
     */
    private void exportBarcodeCsv() {

        String content = getCurrentContent();

        if (content.isEmpty()) {
            showToast("Enter some text first");
            return;
        }

        pendingCsvContent = content;
        pendingCsvFormat = getSelectedFormat();

        try {

            csvExportLauncher.launch(CSV_FILE_NAME);

        } catch (RuntimeException e) {

            clearPendingCsvData();

            Log.e(TAG, "Unable to launch CSV export", e);

            showToast("Unable to start CSV export");
        }
    }

    /**
     * Writes the pending barcode data to the user-selected document URI.
     *
     * @param uri Destination URI returned by the document picker.
     */
    public void writeBarcodeCsv(@Nullable Uri uri) {

        // Capture the pending data locally.
        // This prevents stale state from being reused by another export.
        String content = pendingCsvContent;
        BarcodeFormat format = pendingCsvFormat;

        clearPendingCsvData();

        if (uri == null) {
            return;
        }

        if (content == null || content.trim().isEmpty() || format == null) {
            showToast("No barcode data available to export");
            return;
        }

        String exportedAt = new SimpleDateFormat(
                "yyyy-MM-dd HH:mm:ss",
                Locale.US
        ).format(new Date());

        String csvContent =
                CSV_HEADER
                        + escapeCsv(content) + ","
                        + escapeCsv(format.name()) + ","
                        + escapeCsv(exportedAt)
                        + "\r\n";

        try (OutputStreamWriter writer = new OutputStreamWriter(
                Objects.requireNonNull(
                        activity.getContentResolver().openOutputStream(uri),
                        "Unable to open CSV output stream"
                ),
                StandardCharsets.UTF_8
        )) {

            writer.write(csvContent);
            writer.flush();

            showToast("CSV exported successfully");

        } catch (IOException | SecurityException | NullPointerException e) {

            Log.e(TAG, "CSV export failed", e);

            showToast("Unable to export CSV");
        }
    }

    /**
     * Escapes a CSV field and protects against spreadsheet formula injection.
     *
     * Values beginning with =, +, -, or @ are prefixed with an apostrophe
     * when preceded by whitespace or control characters.
     *
     * Embedded quotation marks are escaped according to CSV conventions.
     *
     * @param value Raw field value.
     * @return Safely escaped CSV field.
     */
    @NonNull
    private static String escapeCsv(@Nullable String value) {

        if (value == null) {
            value = "";
        }

        // Check the first meaningful character.
        // This also catches formula characters preceded by tabs,
        // line breaks, and other whitespace/control characters.
        int index = 0;

        while (index < value.length()) {

            char character = value.charAt(index);

            if (!Character.isWhitespace(character)
                    && !Character.isISOControl(character)) {
                break;
            }

            index++;
        }

        if (index < value.length()) {

            char firstMeaningfulCharacter = value.charAt(index);

            if (firstMeaningfulCharacter == '='
                    || firstMeaningfulCharacter == '+'
                    || firstMeaningfulCharacter == '-'
                    || firstMeaningfulCharacter == '@') {

                value = "'" + value;
            }
        }

        // CSV requires embedded quotation marks to be doubled.
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }

    /**
     * Clears temporary CSV export data.
     */
    private void clearPendingCsvData() {
        pendingCsvContent = null;
        pendingCsvFormat = null;
    }

    // Print
    /**
     * Opens Android's system printing interface for the current barcode.
     */
    public void printBarcodeImage() {

        Bitmap bitmap = getCurrentBarcodeImage();

        if (bitmap == null) {
            showToast("Generate a barcode first");
            return;
        }

        PrintManager printManager =
                (PrintManager) activity.getSystemService(Context.PRINT_SERVICE);

        if (printManager == null) {
            showToast("Printing is unavailable");
            return;
        }

        try {

            PrintAttributes printAttributes =
                    new PrintAttributes.Builder()
                            .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                            .setColorMode(PrintAttributes.COLOR_MODE_COLOR)
                            .build();

            printManager.print(
                    "BarLineX Barcode",
                    new BarcodePrintAdapter(bitmap),
                    printAttributes
            );

        } catch (SecurityException | IllegalStateException e) {

            Log.e(TAG, "Unable to start barcode printing", e);

            showToast("Unable to start printing");
        }
    }

    /**
     * Handles rendering the barcode into a single-page PDF print document.
     */
    private class BarcodePrintAdapter extends PrintDocumentAdapter {

        private final Bitmap bitmap;

        @Nullable
        private PrintedPdfDocument pdfDocument;

        BarcodePrintAdapter(@NonNull Bitmap bitmap) {
            this.bitmap = bitmap;
        }

        /**
         * Prepares the one-page print document.
         */
        @Override
        public void onLayout(
                PrintAttributes oldAttributes,
                PrintAttributes newAttributes,
                CancellationSignal cancellationSignal,
                LayoutResultCallback callback,
                Bundle extras
        ) {

            if (cancellationSignal.isCanceled()) {
                callback.onLayoutCancelled();
                return;
            }

            closePdfDocument();

            try {

                pdfDocument = new PrintedPdfDocument(
                        activity,
                        newAttributes
                );

                PrintDocumentInfo info =
                        new PrintDocumentInfo.Builder("BarLineX_Barcode.pdf")
                                .setContentType(
                                        PrintDocumentInfo.CONTENT_TYPE_DOCUMENT
                                )
                                .setPageCount(1)
                                .build();

                callback.onLayoutFinished(info, true);

            } catch (RuntimeException e) {

                Log.e(TAG, "Failed to prepare print document", e);

                closePdfDocument();

                callback.onLayoutFailed("Unable to prepare barcode document");
            }
        }

        /**
         * Writes the barcode image to the requested PDF page.
         */
        @Override
        public void onWrite(
                PageRange[] pages,
                ParcelFileDescriptor destination,
                CancellationSignal cancellationSignal,
                WriteResultCallback callback
        ) {

            if (cancellationSignal.isCanceled()) {
                callback.onWriteCancelled();
                closePdfDocument();
                return;
            }

            if (pdfDocument == null) {
                callback.onWriteFailed("Print document is unavailable");
                return;
            }

            if (destination == null) {
                callback.onWriteFailed("Print destination is unavailable");
                closePdfDocument();
                return;
            }

            if (!isPageRequested(pages, 0)) {
                callback.onWriteFinished(new PageRange[0]);
                closePdfDocument();
                return;
            }

            try {

                PdfDocument.Page page = pdfDocument.startPage(0);

                Canvas canvas = page.getCanvas();

                // Leave margins around the barcode.
                RectF contentRect = new RectF(
                        40f,
                        40f,
                        canvas.getWidth() - 40f,
                        canvas.getHeight() - 40f
                );

                // Preserve the barcode's original aspect ratio.
                RectF destinationRect = calculateDestinationRect(
                        bitmap,
                        contentRect
                );

                Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);

                canvas.drawBitmap(
                        bitmap,
                        null,
                        destinationRect,
                        paint
                );

                pdfDocument.finishPage(page);

                if (cancellationSignal.isCanceled()) {
                    callback.onWriteCancelled();
                    return;
                }

                try (ParcelFileDescriptor.AutoCloseOutputStream outputStream =
                             new ParcelFileDescriptor.AutoCloseOutputStream(
                                     destination
                             )) {

                    pdfDocument.writeTo(outputStream);
                    outputStream.flush();
                }

                callback.onWriteFinished(
                        new PageRange[]{PageRange.ALL_PAGES}
                );

            } catch (IOException | RuntimeException e) {

                Log.e(TAG, "Failed to write barcode print document", e);

                callback.onWriteFailed("Unable to print barcode");

            } finally {

                closePdfDocument();
            }
        }

        /**
         * Releases any remaining print resources.
         */
        @Override
        public void onFinish() {
            closePdfDocument();
            super.onFinish();
        }

        /**
         * Checks whether the requested page ranges include the given page.
         */
        private boolean isPageRequested(
                @Nullable PageRange[] pages,
                int pageNumber
        ) {

            if (pages == null || pages.length == 0) {
                return false;
            }

            for (PageRange range : pages) {

                if (range.getStart() <= pageNumber
                        && range.getEnd() >= pageNumber) {
                    return true;
                }
            }

            return false;
        }

        /**
         * Calculates a centered destination rectangle without stretching
         * the original barcode image.
         */
        @NonNull
        private RectF calculateDestinationRect(
                @NonNull Bitmap bitmap,
                @NonNull RectF bounds
        ) {

            float imageWidth = bitmap.getWidth();
            float imageHeight = bitmap.getHeight();

            float scale = Math.min(
                    bounds.width() / imageWidth,
                    bounds.height() / imageHeight
            );

            float scaledWidth = imageWidth * scale;
            float scaledHeight = imageHeight * scale;

            float left = bounds.centerX() - (scaledWidth / 2f);
            float top = bounds.centerY() - (scaledHeight / 2f);

            return new RectF(
                    left,
                    top,
                    left + scaledWidth,
                    top + scaledHeight
            );
        }

        /**
         * Safely closes the current PDF document.
         */
        private void closePdfDocument() {

            if (pdfDocument != null) {

                try {
                    pdfDocument.close();

                } catch (RuntimeException e) {
                    Log.w(TAG, "Failed to close print document", e);

                } finally {
                    pdfDocument = null;
                }
            }
        }
    }

    // Enlarged preview
    /**
     * Generates and opens the enlarged barcode preview.
     */
    public void openEnlargedPreview() {

        String content = getCurrentContent();
        BarcodeFormat format = getSelectedFormat();

        if (content.isEmpty()) {
            showToast("Enter some text first");
            return;
        }

        mainViewModel.generateBarcodeAsync(
                content,
                format,
                false,
                null,
                success -> {

                    if (!success || !isActivityAvailable()) {
                        return;
                    }

                    Intent intent = new Intent(
                            activity,
                            BarcodePreviewActivity.class
                    );

                    String barcodeName =
                            mainViewModel.getBarcodeName().getValue();

                    intent.putExtra(
                            EXTRA_BARCODE_NAME,
                            barcodeName != null ? barcodeName : ""
                    );

                    intent.putExtra(EXTRA_BARCODE_CONTENT, content);
                    intent.putExtra(EXTRA_BARCODE_FORMAT, format.name());

                    activity.startActivity(intent);
                }
        );
    }

    // Customize
    /**
     * Opens barcode customization functionality when implemented.
     */
    public void customizeBarcode() {
        showToast("Customization options coming soon.");
    }

    // State helpers
    /**
     * Returns the current barcode content.
     */
    @NonNull
    private String getCurrentContent() {

        String content = mainViewModel.getBarcodeContent().getValue();

        return content != null ? content.trim() : "";
    }

    /**
     * Returns the currently selected barcode format.
     */
    @NonNull
    private BarcodeFormat getSelectedFormat() {

        BarcodeFormat format =
                mainViewModel.getSelectedBarcodeFormat().getValue();

        return format != null ? format : BarcodeFormat.QR_CODE;
    }

    /**
     * Returns the currently generated barcode image.
     */
    @Nullable
    private Bitmap getCurrentBarcodeImage() {

        return mainViewModel.getBarcodeImage().getValue();
    }

    /**
     * Checks whether the hosting activity is still available.
     */
    private boolean isActivityAvailable() {

        return !activity.isFinishing() && !activity.isDestroyed();
    }

    // Feedback helpers
    /**
     * Displays a short message while the activity is available.
     */
    private void showToast(@NonNull String message) {

        if (!isActivityAvailable()) {
            return;
        }

        Toast.makeText(
                activity,
                message,
                Toast.LENGTH_SHORT
        ).show();
    }

    /**
     * Displays the successful save message.
     */
    private void showSaveSuccess() {

        showSnackbar("Barcode saved", Snackbar.LENGTH_LONG, true);
    }

    /**
     * Displays a Snackbar using the main layout as its anchor.
     */
    private void showSnackbar(
            @NonNull String message,
            int duration
    ) {
        showSnackbar(message, duration, false);
    }

    /**
     * Displays a Snackbar, optionally providing the History action.
     */
    private void showSnackbar(
            @NonNull String message,
            int duration,
            boolean includeHistoryAction
    ) {

        if (!isActivityAvailable()) {
            return;
        }

        android.view.View root = activity.findViewById(R.id.main);

        if (root == null) {
            showToast(message);
            return;
        }

        Snackbar snackbar = Snackbar.make(
                root,
                message,
                duration
        );

        if (buttonSaveBarcode.getParent() != null) {
            snackbar.setAnchorView(buttonSaveBarcode);
        }

        if (includeHistoryAction) {
            snackbar.setAction("View", view -> onOpenHistory.run());
        }

        snackbar.show();
    }
}

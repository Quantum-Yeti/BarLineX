package me.theoria.barlinex.ui.history;

import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.os.Handler;
import android.os.Looper;
import androidx.appcompat.view.ContextThemeWrapper;

import android.text.SpannableString;
import android.text.style.ForegroundColorSpan;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import androidx.appcompat.widget.PopupMenu;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.RecyclerView;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.MultiFormatWriter;
import com.google.zxing.common.BitMatrix;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import me.theoria.barlinex.R;
import me.theoria.barlinex.data.local.BarcodeEntity;
import me.theoria.barlinex.ui.common.BarcodeContentLinkHelper;

public class BarcodeHistoryAdapter
        extends RecyclerView.Adapter<BarcodeHistoryAdapter.BarcodeViewHolder> {

    private final List<BarcodeEntity> barcodes = new ArrayList<>();
    private final List<BarcodeEntity> filteredBarcodes = new ArrayList<>();

    private final OnBarcodeClickListener clickListener;
    private final OnBarcodeDeleteListener deleteListener;
    private final OnFavoriteClickListener favoriteListener;
    private final OnBarcodeEditListener editListener;
    private final OnBarcodeExportListener exportListener;

    // Background barcode generation
    private static final ExecutorService barcodeExecutor =
            Executors.newFixedThreadPool(2);

    private static final Handler mainHandler =
            new Handler(Looper.getMainLooper());

    // Date formatting
    private final DateFormat dateFormat =
            DateFormat.getDateTimeInstance(
                    DateFormat.MEDIUM,
                    DateFormat.SHORT
            );

    // Listeners
    public interface OnBarcodeClickListener {
        void onClick(BarcodeEntity barcode);
    }

    public interface OnBarcodeDeleteListener {
        void onDelete(BarcodeEntity barcode);
    }

    public interface OnFavoriteClickListener {
        void onFavoriteClick(BarcodeEntity barcode);
    }

    public interface OnBarcodeEditListener {
        void onRename(BarcodeEntity barcode);
    }

    public interface OnBarcodeExportListener {
        void onExport(BarcodeEntity barcode);
    }

    // Constructor
    public BarcodeHistoryAdapter(
            OnBarcodeClickListener clickListener,
            OnBarcodeDeleteListener deleteListener,
            OnFavoriteClickListener favoriteListener,
            OnBarcodeEditListener editListener,
            OnBarcodeExportListener exportListener
    ) {
        this.clickListener = clickListener;
        this.deleteListener = deleteListener;
        this.favoriteListener = favoriteListener;
        this.editListener = editListener;
        this.exportListener = exportListener;
    }

    // Create ViewHolder
    @NonNull
    @Override
    public BarcodeViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent,
            int viewType
    ) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(
                        R.layout.item_saved_barcode,
                        parent,
                        false
                );

        return new BarcodeViewHolder(view);
    }

    // Bind ViewHolder
    @Override
    public void onBindViewHolder(
            @NonNull BarcodeViewHolder holder,
            int position
    ) {
        BarcodeEntity barcode = filteredBarcodes.get(position);

        // NAME
        if (barcode.barcodeName != null
                && !barcode.barcodeName.trim().isEmpty()) {

            holder.textBarcodeName.setText(barcode.barcodeName);
            holder.textBarcodeName.setVisibility(View.VISIBLE);

        } else {
            holder.textBarcodeName.setVisibility(View.GONE);
        }

        // CONTENT
        holder.textBarcodeContent.setText(
                barcode.barcodeContent != null
                        ? barcode.barcodeContent
                        : ""
        );

        BarcodeContentLinkHelper.makeClickable(
                holder.itemView.getContext(),
                holder.textBarcodeContent
        );

        // FORMAT
        holder.textBarcodeFormat.setText(
                barcode.barcodeFormat != null
                        ? barcode.barcodeFormat
                        .replace("_", " ")
                        .toUpperCase(Locale.getDefault())
                        : "UNKNOWN"
        );

        // DATE
        holder.textBarcodeDate.setText(
                dateFormat.format(new Date(barcode.barcodeCreatedAt))
        );

        // FAVORITE
        holder.buttonFavoriteBarcode.setImageResource(
                barcode.isFavorite
                        ? R.drawable.ic_favorite_red_filled
                        : R.drawable.ic_favorite
        );

        holder.buttonFavoriteBarcode.setContentDescription(
                barcode.isFavorite
                        ? "Remove from favorites"
                        : "Add to favorites"
        );

        // BARCODE PREVIEW
        generateBarcodePreview(
                holder.imageBarcodePreview,
                barcode
        );

        // OPEN BARCODE
        holder.itemView.setOnClickListener(v -> {
            if (clickListener != null) {
                clickListener.onClick(barcode);
            }
        });

        // FAVORITE
        holder.buttonFavoriteBarcode.setOnClickListener(v -> {
            if (favoriteListener != null) {
                favoriteListener.onFavoriteClick(barcode);
            }
        });

        // RENAME
        holder.buttonRenameBarcode.setOnClickListener(v -> {
            if (editListener != null) {
                editListener.onRename(barcode);
            }
        });

        // DELETE
        holder.buttonDeleteBarcode.setOnClickListener(v -> {
            if (deleteListener != null) {
                deleteListener.onDelete(barcode);
            }
        });

        // MORE OPTIONS
        holder.buttonMoreBarcode.setOnClickListener(v ->
                showBarcodeMenu(holder.buttonMoreBarcode, barcode)
        );
    }

    // More Options Menu
    private void showBarcodeMenu(View anchor, BarcodeEntity barcode) {

        PopupMenu popupMenu = new PopupMenu(
                new ContextThemeWrapper(
                        anchor.getContext(),
                        R.style.ThemeOverlay_BarLineX_PopupMenu
                ),
                anchor
        );

        popupMenu.getMenuInflater().inflate(
                R.menu.menu_history_more_options,
                popupMenu.getMenu()
        );

        popupMenu.setForceShowIcon(true);

        // Style menu titles and icons.
        for (int i = 0; i < popupMenu.getMenu().size(); i++) {

            MenuItem item = popupMenu.getMenu().getItem(i);

            SpannableString title = new SpannableString(item.getTitle());

            title.setSpan(
                    new ForegroundColorSpan(Color.parseColor("#F2F2F5")),
                    0,
                    title.length(),
                    0
            );

            item.setTitle(title);

            if (item.getIcon() == null) {
                continue;
            }

            int itemId = item.getItemId();
            int tintColor;

            if (itemId == R.id.action_rename
                    || itemId == R.id.action_export_barcode_png) {

                tintColor = Color.parseColor("#A9BDFF");

            } else if (itemId == R.id.action_delete) {

                tintColor = Color.parseColor("#FF8A8A");

            } else {
                continue;
            }

            item.setIconTintList(ColorStateList.valueOf(tintColor));
        }

        // Handle menu actions.
        popupMenu.setOnMenuItemClickListener(item -> {

            int itemId = item.getItemId();

            if (itemId == R.id.action_rename) {

                if (editListener != null) {
                    editListener.onRename(barcode);
                }

                return true;

            } else if (itemId == R.id.action_export_barcode_png) {

                if (exportListener != null) {
                    exportListener.onExport(barcode);
                }

                return true;

            } else if (itemId == R.id.action_delete) {

                if (deleteListener != null) {
                    deleteListener.onDelete(barcode);
                }

                return true;
            }

            return false;
        });

        popupMenu.show();
    }

    // Generate Barcode Preview
    private void generateBarcodePreview(
            ImageView imageView,
            BarcodeEntity barcode
    ) {
        // Set fallback while generating
        imageView.setImageTintList(null);
        imageView.clearColorFilter();
        imageView.setImageResource(R.drawable.ic_qr_code);

        imageView.setTag(barcode.id);

        if (barcode.barcodeContent == null
                || barcode.barcodeContent.trim().isEmpty()
                || barcode.barcodeFormat == null) {
            return;
        }

        final String content = barcode.barcodeContent;
        final String formatName = barcode.barcodeFormat;
        final int barcodeId = barcode.id;

        barcodeExecutor.execute(() -> {

            Bitmap bitmap = createBarcodeBitmap(
                    content,
                    formatName
            );

            if (bitmap == null) {
                return;
            }

            mainHandler.post(() -> {

                Object currentTag = imageView.getTag();

                // Prevent an old preview from appearing
                // inside a recycled RecyclerView item.
                if (currentTag instanceof Integer
                        && (Integer) currentTag == barcodeId) {

                    imageView.clearColorFilter();
                    imageView.setImageTintList(null);
                    imageView.setImageBitmap(bitmap);
                }
            });
        });
    }

    private Bitmap createBarcodeBitmap(
            String content,
            String formatName
    ) {
        try {
            BarcodeFormat format = parseBarcodeFormat(formatName);

            if (format == null) {
                return null;
            }

            boolean isQrCode = format == BarcodeFormat.QR_CODE;

            int width = isQrCode ? 240 : 420;
            int height = isQrCode ? 240 : 120;

            Map<EncodeHintType, Object> hints =
                    new EnumMap<>(EncodeHintType.class);

            hints.put(EncodeHintType.MARGIN, 1);

            BitMatrix matrix = new MultiFormatWriter().encode(
                    content,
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
                            matrix.get(x, y)
                                    ? Color.BLACK
                                    : Color.WHITE;
                }
            }

            Bitmap bitmap = Bitmap.createBitmap(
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

            return bitmap;

        } catch (Exception exception) {
            return null;
        }
    }

    private BarcodeFormat parseBarcodeFormat(String formatName) {

        String normalized = formatName
                .trim()
                .toUpperCase(Locale.US)
                .replace(" ", "_")
                .replace("-", "_");

        try {
            return BarcodeFormat.valueOf(normalized);
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    // ITEM COUNT

    @Override
    public int getItemCount() {
        return filteredBarcodes.size();
    }

    // UPDATE DATA

    public void setBarcodes(List<BarcodeEntity> newBarcodes) {

        barcodes.clear();

        if (newBarcodes != null) {
            barcodes.addAll(newBarcodes);
        }

        filter("");
    }

    // SEARCH FILTER

    public void filter(String query) {

        List<BarcodeEntity> newFilteredList = new ArrayList<>();

        String searchQuery = query == null
                ? ""
                : query.trim().toLowerCase(Locale.getDefault());

        for (BarcodeEntity barcode : barcodes) {

            if (searchQuery.isEmpty()
                    || contains(barcode.barcodeName, searchQuery)
                    || contains(barcode.barcodeContent, searchQuery)
                    || contains(barcode.barcodeFormat, searchQuery)) {

                newFilteredList.add(barcode);
            }
        }

        DiffUtil.DiffResult diffResult = DiffUtil.calculateDiff(
                new DiffUtil.Callback() {

                    @Override
                    public int getOldListSize() {
                        return filteredBarcodes.size();
                    }

                    @Override
                    public int getNewListSize() {
                        return newFilteredList.size();
                    }

                    @Override
                    public boolean areItemsTheSame(
                            int oldPosition,
                            int newPosition
                    ) {
                        return filteredBarcodes.get(oldPosition).id
                                == newFilteredList.get(newPosition).id;
                    }

                    @Override
                    public boolean areContentsTheSame(
                            int oldPosition,
                            int newPosition
                    ) {
                        BarcodeEntity oldItem =
                                filteredBarcodes.get(oldPosition);

                        BarcodeEntity newItem =
                                newFilteredList.get(newPosition);

                        return oldItem.isFavorite == newItem.isFavorite
                                && Objects.equals(
                                oldItem.barcodeName,
                                newItem.barcodeName
                        )
                                && Objects.equals(
                                oldItem.barcodeContent,
                                newItem.barcodeContent
                        )
                                && Objects.equals(
                                oldItem.barcodeFormat,
                                newItem.barcodeFormat
                        )
                                && oldItem.barcodeCreatedAt
                                == newItem.barcodeCreatedAt;
                    }
                }
        );

        filteredBarcodes.clear();
        filteredBarcodes.addAll(newFilteredList);

        diffResult.dispatchUpdatesTo(this);
    }

    private boolean contains(String value, String query) {
        return value != null
                && value.toLowerCase(Locale.getDefault())
                .contains(query);
    }

    // VIEW HOLDER

    static class BarcodeViewHolder extends RecyclerView.ViewHolder {

        TextView textBarcodeName;
        TextView textBarcodeContent;
        TextView textBarcodeFormat;
        TextView textBarcodeDate;

        ImageView imageBarcodePreview;

        ImageButton buttonFavoriteBarcode;
        ImageButton buttonMoreBarcode;
        ImageButton buttonRenameBarcode;
        ImageButton buttonDeleteBarcode;

        BarcodeViewHolder(@NonNull View itemView) {
            super(itemView);

            textBarcodeName =
                    itemView.findViewById(R.id.textBarcodeName);

            textBarcodeContent =
                    itemView.findViewById(R.id.textBarcodeContent);

            textBarcodeFormat =
                    itemView.findViewById(R.id.textBarcodeFormat);

            textBarcodeDate =
                    itemView.findViewById(R.id.textBarcodeDate);

            imageBarcodePreview =
                    itemView.findViewById(R.id.imageBarcodePreview);

            buttonFavoriteBarcode =
                    itemView.findViewById(R.id.buttonFavoriteBarcode);

            buttonMoreBarcode =
                    itemView.findViewById(R.id.buttonMoreBarcode);

            buttonRenameBarcode =
                    itemView.findViewById(R.id.buttonRenameBarcode);

            buttonDeleteBarcode =
                    itemView.findViewById(R.id.buttonDeleteBarcode);
        }
    }
}

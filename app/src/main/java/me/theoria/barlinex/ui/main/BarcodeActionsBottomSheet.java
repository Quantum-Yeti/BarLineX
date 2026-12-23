package me.theoria.barlinex.ui.main;

import android.app.Activity;
import android.view.View;

import com.google.android.material.bottomsheet.BottomSheetDialog;

import me.theoria.barlinex.R;
import me.theoria.barlinex.ui.controller.BarcodeActionController;

/**
 * Displays the barcode actions bottom sheet and delegates
 * user actions to the existing BarcodeActionController.
 */
public class BarcodeActionsBottomSheet {

    private final Activity activity;
    private final BarcodeActionController actionController;

    public BarcodeActionsBottomSheet(
            Activity activity,
            BarcodeActionController actionController
    ) {
        this.activity = activity;
        this.actionController = actionController;
    }

    /**
     * Displays the available barcode actions.
     */
    public void show() {
        BottomSheetDialog dialog = new BottomSheetDialog(activity);

        View sheetView = activity.getLayoutInflater().inflate(
                R.layout.layout_main_bottom_sheet_barcode_actions,
                dialog.findViewById(android.R.id.content),
                false
        );

        dialog.setContentView(sheetView);

        sheetView.findViewById(R.id.buttonShare).setOnClickListener(view -> {
            dialog.dismiss();
            actionController.shareBarcodeImage();
        });

        sheetView.findViewById(R.id.buttonCustomizeBarcode).setOnClickListener(view -> {
            dialog.dismiss();
            actionController.customizeBarcode();
        });

        sheetView.findViewById(R.id.buttonPrintText).setOnClickListener(view -> {
            dialog.dismiss();
            actionController.printBarcodeImage();
        });

        sheetView.findViewById(R.id.buttonEnlarge).setOnClickListener(view -> {
            dialog.dismiss();
            actionController.openEnlargedPreview();
        });

        dialog.show();
    }
}

package me.theoria.barlinex.domain.barcode;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;

import com.google.zxing.BarcodeFormat;

public final class BarcodeTextRenderer {

    private BarcodeTextRenderer() {
    }

    public static Bitmap addReadableText(
            Bitmap barcodeBitmap,
            String content,
            BarcodeFormat format
    ) {

        if (barcodeBitmap == null
                || content == null
                || !isLinearBarcode(format)) {
            return barcodeBitmap;
        }

        int textAreaHeight = 60;

        Bitmap result = Bitmap.createBitmap(
                barcodeBitmap.getWidth(),
                barcodeBitmap.getHeight() + textAreaHeight,
                Bitmap.Config.ARGB_8888
        );

        Canvas canvas = new Canvas(result);
        canvas.drawColor(Color.WHITE);

        canvas.drawBitmap(
                barcodeBitmap,
                0,
                0,
                null
        );

        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(Color.BLACK);
        paint.setTypeface(Typeface.MONOSPACE);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTextSize(30f);

        float maxWidth = result.getWidth() - 32;
        float measuredWidth = paint.measureText(content);

        if (measuredWidth > maxWidth) {
            paint.setTextSize(
                    paint.getTextSize() * maxWidth / measuredWidth
            );
        }

        canvas.drawText(
                content,
                result.getWidth() / 2f,
                barcodeBitmap.getHeight() + 40f,
                paint
        );

        return result;
    }

    private static boolean isLinearBarcode(BarcodeFormat format) {
        return format == BarcodeFormat.CODE_128
                || format == BarcodeFormat.CODE_39
                || format == BarcodeFormat.EAN_13
                || format == BarcodeFormat.EAN_8
                || format == BarcodeFormat.UPC_A
                || format == BarcodeFormat.UPC_E
                || format == BarcodeFormat.ITF;
    }
}


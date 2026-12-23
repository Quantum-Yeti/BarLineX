package me.theoria.barlinex.ui.common;

import android.content.Context;
import android.text.util.Linkify;
import android.widget.TextView;

import me.theoria.barlinex.R;

public final class BarcodeContentLinkHelper {

    private BarcodeContentLinkHelper() {
    }

    public static void makeClickable(Context context, TextView textView) {
        Linkify.addLinks(textView, Linkify.WEB_URLS);
        textView.setLinksClickable(true);
        textView.setLinkTextColor(context.getColor(R.color.brand_primary));
    }
}
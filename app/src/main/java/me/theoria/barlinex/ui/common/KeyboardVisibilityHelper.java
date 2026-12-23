
package me.theoria.barlinex.ui.common;

import android.view.View;

import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

/**
 * Handles keyboard visibility and adjusts screen elements accordingly.
 *
 * Hides the barcode preview and bottom dock while the keyboard is visible,
 * then restores them when the keyboard is dismissed.
 */
public class KeyboardVisibilityHelper {

    private final View contentView;
    private final View previewSection;
    private final View bottomDock;

    public KeyboardVisibilityHelper(
            View contentView,
            View previewSection,
            View bottomDock
    ) {
        this.contentView = contentView;
        this.previewSection = previewSection;
        this.bottomDock = bottomDock;
    }

    /**
     * Registers the keyboard visibility listener and requests insets.
     */
    public void setup() {
        ViewCompat.setOnApplyWindowInsetsListener(contentView, (view, insets) -> {

            // Determine whether the software keyboard is visible.
            boolean keyboardVisible = insets.isVisible(
                    WindowInsetsCompat.Type.ime()
            );

            // Hide the preview and bottom dock while typing.
            previewSection.setVisibility(
                    keyboardVisible ? View.GONE : View.VISIBLE
            );

            bottomDock.setVisibility(
                    keyboardVisible ? View.GONE : View.VISIBLE
            );

            return insets;
        });

        // Request the initial window insets.
        ViewCompat.requestApplyInsets(contentView);
    }
}


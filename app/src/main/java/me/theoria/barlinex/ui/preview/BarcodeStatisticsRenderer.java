package me.theoria.barlinex.ui.preview;

import android.content.Context;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Locale;

import me.theoria.barlinex.domain.barcode.BarcodeStatistics;

/**
 * Creates and displays barcode statistics inside the preview screen.
 */
public final class BarcodeStatisticsRenderer {

    private static final int COLOR_TEXT_PRIMARY = 0xFFF5F5F7;
    private static final int COLOR_TEXT_SECONDARY = 0xFF92929B;
    private static final int COLOR_TEXT_LABEL = 0xFFC4C4CE;

    private final Context context;

    private final LinearLayout generalStatisticsContainer;
    private final LinearLayout characterAnalysisContainer;
    private final LinearLayout contentAnalysisContainer;
    private final LinearLayout encodingDetailsContainer;
    private final LinearLayout generationDetailsContainer;

    public BarcodeStatisticsRenderer(
            @NonNull Context context,
            @NonNull LinearLayout generalStatisticsContainer,
            @NonNull LinearLayout characterAnalysisContainer,
            @NonNull LinearLayout contentAnalysisContainer,
            @NonNull LinearLayout encodingDetailsContainer,
            @NonNull LinearLayout generationDetailsContainer
    ) {

        this.context = context;

        this.generalStatisticsContainer = generalStatisticsContainer;
        this.characterAnalysisContainer = characterAnalysisContainer;
        this.contentAnalysisContainer = contentAnalysisContainer;
        this.encodingDetailsContainer = encodingDetailsContainer;
        this.generationDetailsContainer = generationDetailsContainer;
    }

    /**
     * Displays all supported statistics sections.
     */
    public void render(@NonNull BarcodeStatistics statistics) {

        clear();

        if (statistics.getSections() == null) {
            return;
        }

        for (BarcodeStatistics.Section section : statistics.getSections()) {

            if (section == null || section.getMetrics() == null) {
                continue;
            }

            LinearLayout sectionContainer =
                    getContainerForSection(section.getTitle());

            if (sectionContainer == null) {
                continue;
            }

            boolean hasVisibleMetrics = false;

            for (BarcodeStatistics.Metric metric : section.getMetrics()) {

                if (metric == null) {
                    continue;
                }

                if (!hasVisibleMetrics) {

                    sectionContainer.addView(
                            createSectionHeading(section.getTitle())
                    );

                    hasVisibleMetrics = true;
                }

                sectionContainer.addView(
                        createStatisticRow(
                                metric.getLabel(),
                                metric.getValue()
                        )
                );
            }

            sectionContainer.setVisibility(
                    hasVisibleMetrics ? View.VISIBLE : View.GONE
            );
        }
    }

    /**
     * Finds the XML container assigned to a statistics section.
     */
    @Nullable
    private LinearLayout getContainerForSection(
            @Nullable String sectionTitle
    ) {

        if (sectionTitle == null) {
            return null;
        }

        switch (sectionTitle.trim().toLowerCase(Locale.ROOT)) {

            case "general statistics":
                return generalStatisticsContainer;

            case "character analysis":
                return characterAnalysisContainer;

            case "content analysis":
                return contentAnalysisContainer;

            case "encoding details":
                return encodingDetailsContainer;

            case "generation details":
                return generationDetailsContainer;

            default:
                return null;
        }
    }

    /**
     * Creates the heading displayed above a statistics section.
     */
    @NonNull
    private TextView createSectionHeading(@Nullable String title) {

        TextView heading = new TextView(context);

        heading.setText(title == null ? "Statistics" : title);
        heading.setTextColor(COLOR_TEXT_SECONDARY);
        heading.setTextSize(12);
        heading.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        heading.setIncludeFontPadding(false);

        LinearLayout.LayoutParams headingParameters =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        headingParameters.bottomMargin = dp(12);
        heading.setLayoutParams(headingParameters);

        return heading;
    }

    /**
     * Creates a row containing a statistic label and its corresponding value.
     */
    @NonNull
    private View createStatisticRow(
            @Nullable String label,
            @Nullable String value
    ) {

        LinearLayout row = new LinearLayout(context);

        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        TextView labelView = new TextView(context);

        labelView.setText(label == null ? "—" : label);
        labelView.setTextColor(COLOR_TEXT_LABEL);
        labelView.setTextSize(13);
        labelView.setIncludeFontPadding(false);

        labelView.setLayoutParams(
                new LinearLayout.LayoutParams(
                        0,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        1f
                )
        );

        TextView valueView = new TextView(context);

        valueView.setText(value == null ? "—" : value);
        valueView.setTextColor(COLOR_TEXT_PRIMARY);
        valueView.setTextSize(13);
        valueView.setGravity(Gravity.END);
        valueView.setIncludeFontPadding(false);
        valueView.setTextIsSelectable(true);

        valueView.setLayoutParams(
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                )
        );

        row.addView(labelView);
        row.addView(valueView);

        LinearLayout.LayoutParams rowParameters =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        rowParameters.bottomMargin = dp(11);
        row.setLayoutParams(rowParameters);

        return row;
    }

    /**
     * Removes previously rendered statistics and hides every section.
     */
    public void clear() {

        clearContainer(generalStatisticsContainer);
        clearContainer(characterAnalysisContainer);
        clearContainer(contentAnalysisContainer);
        clearContainer(encodingDetailsContainer);
        clearContainer(generationDetailsContainer);
    }

    private void clearContainer(@NonNull LinearLayout container) {
        container.removeAllViews();
        container.setVisibility(View.GONE);
    }

    private int dp(int value) {
        return Math.round(
                value * context.getResources()
                        .getDisplayMetrics()
                        .density
        );
    }
}

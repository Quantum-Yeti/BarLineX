package me.theoria.barlinex.ui.preview.chart;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.List;
import java.util.Locale;
import java.util.Map;

import me.theoria.barlinex.domain.barcode.BarcodeContentAnalyzer;
import me.theoria.barlinex.domain.barcode.BarcodeContentAnalyzer.CharacterAnalysis;

/**
 * Contains the custom chart views used by the barcode preview screen.
 */
public final class BarcodeCharacterCharts {

    private static final int COLOR_BACKGROUND = 0xFF121212;
    private static final int COLOR_TEXT_PRIMARY = 0xFFF5F5F7;
    private static final int COLOR_TEXT_SECONDARY = 0xFF92929B;
    private static final int COLOR_TEXT_MUTED = 0xFF777781;
    private static final int COLOR_TRACK = 0xFF29292E;
    private static final int COLOR_ACCENT = 0xFF91A8FF;

    private static final int COLOR_NUMERIC = 0xFF91A8FF;
    private static final int COLOR_UPPERCASE = 0xFF75C9B0;
    private static final int COLOR_LOWERCASE = 0xFFE0B477;
    private static final int COLOR_WHITESPACE = 0xFFB59AE8;
    private static final int COLOR_SYMBOL = 0xFFE18DAB;

    private BarcodeCharacterCharts() {
    }

    /**
     * Shared drawing functionality for the character analysis charts.
     */
    public abstract static class BaseChartView extends View {

        protected final Paint paint =
                new Paint(Paint.ANTI_ALIAS_FLAG);

        protected CharacterAnalysis characterAnalysis =
                BarcodeContentAnalyzer.analyze("");

        protected BaseChartView(@NonNull Context context) {
            super(context);

            setLayerType(View.LAYER_TYPE_SOFTWARE, null);
        }

        /**
         * Supplies new character analysis data to the chart.
         */
        public void setData(@NonNull CharacterAnalysis characterAnalysis) {

            this.characterAnalysis = characterAnalysis;

            requestLayout();
            invalidate();
        }

        protected float dp(float value) {
            return TypedValue.applyDimension(
                    TypedValue.COMPLEX_UNIT_DIP,
                    value,
                    getResources().getDisplayMetrics()
            );
        }

        protected float sp(float value) {
            return TypedValue.applyDimension(
                    TypedValue.COMPLEX_UNIT_SP,
                    value,
                    getResources().getDisplayMetrics()
            );
        }

        protected void setTextPaint(
                int color,
                float textSize,
                boolean bold
        ) {

            paint.setColor(color);
            paint.setTextSize(sp(textSize));

            paint.setTypeface(
                    Typeface.create(
                            Typeface.DEFAULT,
                            bold ? Typeface.BOLD : Typeface.NORMAL
                    )
            );

            paint.setStyle(Paint.Style.FILL);
        }

        protected int getCategoryColor(int category) {

            switch (category) {

                case BarcodeContentAnalyzer.CATEGORY_NUMBER:
                    return COLOR_NUMERIC;

                case BarcodeContentAnalyzer.CATEGORY_UPPERCASE:
                    return COLOR_UPPERCASE;

                case BarcodeContentAnalyzer.CATEGORY_LOWERCASE:
                    return COLOR_LOWERCASE;

                case BarcodeContentAnalyzer.CATEGORY_WHITESPACE:
                    return COLOR_WHITESPACE;

                default:
                    return COLOR_SYMBOL;
            }
        }

        /**
         * Replaces whitespace and control characters with visible symbols.
         */
        @NonNull
        protected String displayCharacter(@Nullable String character) {

            if (character == null || character.isEmpty()) {
                return "·";
            }

            int codePoint = character.codePointAt(0);

            if (Character.isWhitespace(codePoint)
                    || Character.isSpaceChar(codePoint)) {

                if (codePoint == '\n') {
                    return "↵";
                }

                if (codePoint == '\t') {
                    return "⇥";
                }

                return "·";
            }

            if (Character.isISOControl(codePoint)) {
                return "·";
            }

            return character;
        }

        protected void drawEmptyState(
                @NonNull Canvas canvas,
                @NonNull String message
        ) {

            setTextPaint(
                    COLOR_TEXT_MUTED,
                    12,
                    false
            );

            canvas.drawText(
                    message,
                    0,
                    dp(24),
                    paint
            );
        }
    }

    /**
     * Displays character category proportions using a segmented bar
     * and a two-column legend.
     */
    public static final class CharacterCompositionChart
            extends BaseChartView {

        private static final String[] CATEGORY_LABELS = {
                "Numbers",
                "Uppercase",
                "Lowercase",
                "Spaces",
                "Symbols"
        };

        public CharacterCompositionChart(@NonNull Context context) {
            super(context);
        }

        @Override
        protected void onDraw(@NonNull Canvas canvas) {
            super.onDraw(canvas);

            int totalCharacters =
                    characterAnalysis.getTotalCharacterCount();

            float chartWidth = getWidth();

            if (totalCharacters == 0 || chartWidth <= 0) {
                drawEmptyState(canvas, "No character data");
                return;
            }

            float barTop = dp(5);
            float barHeight = dp(16);

            RectF trackBounds = new RectF(
                    0,
                    barTop,
                    chartWidth,
                    barTop + barHeight
            );

            paint.setColor(COLOR_TRACK);
            paint.setStyle(Paint.Style.FILL);

            canvas.drawRoundRect(
                    trackBounds,
                    dp(8),
                    dp(8),
                    paint
            );

            canvas.save();
            canvas.clipRect(trackBounds);

            float segmentStart = 0;

            for (int category = 0;
                 category < BarcodeContentAnalyzer.CATEGORY_COUNT;
                 category++) {

                int categoryCount =
                        characterAnalysis.getCategoryCount(category);

                if (categoryCount <= 0) {
                    continue;
                }

                float segmentWidth =
                        chartWidth * categoryCount / totalCharacters;

                paint.setColor(getCategoryColor(category));

                canvas.drawRect(
                        segmentStart,
                        barTop,
                        segmentStart + segmentWidth,
                        barTop + barHeight,
                        paint
                );

                segmentStart += segmentWidth;
            }

            canvas.restore();

            float columnWidth = chartWidth / 2f;
            float firstRowBaseline = dp(47);
            float rowSpacing = dp(26);

            for (int category = 0;
                 category < CATEGORY_LABELS.length;
                 category++) {

                int column = category % 2;
                int row = category / 2;

                float columnStart = column * columnWidth;
                float baseline = firstRowBaseline + row * rowSpacing;

                paint.setColor(getCategoryColor(category));

                canvas.drawCircle(
                        columnStart + dp(5),
                        baseline - dp(4),
                        dp(4),
                        paint
                );

                setTextPaint(
                        COLOR_TEXT_SECONDARY,
                        11,
                        false
                );

                canvas.drawText(
                        CATEGORY_LABELS[category],
                        columnStart + dp(15),
                        baseline,
                        paint
                );

                int categoryCount =
                        characterAnalysis.getCategoryCount(category);

                String percentage = String.format(
                        Locale.ROOT,
                        "%.0f%%",
                        categoryCount * 100f / totalCharacters
                );

                setTextPaint(
                        COLOR_TEXT_PRIMARY,
                        11,
                        true
                );

                float percentageWidth =
                        paint.measureText(percentage);

                canvas.drawText(
                        percentage,
                        columnStart + columnWidth
                                - percentageWidth - dp(5),
                        baseline,
                        paint
                );
            }
        }
    }

    /**
     * Displays the most frequent characters using proportional bars.
     */
    public static final class CharacterFrequencyChart
            extends BaseChartView {

        public CharacterFrequencyChart(@NonNull Context context) {
            super(context);
        }

        @Override
        protected void onDraw(@NonNull Canvas canvas) {
            super.onDraw(canvas);

            if (characterAnalysis.getTotalCharacterCount() == 0) {
                drawEmptyState(
                        canvas,
                        "No character frequency data"
                );
                return;
            }

            List<Map.Entry<String, Integer>> frequentCharacters =
                    characterAnalysis.getMostFrequentCharacters();

            if (frequentCharacters.isEmpty()) {
                drawEmptyState(
                        canvas,
                        "No character frequency data"
                );
                return;
            }

            float chartWidth = getWidth();

            if (chartWidth <= 0) {
                return;
            }

            float rowSpacing = dp(27);
            float characterLabelWidth = dp(45);
            float frequencyLabelWidth = dp(28);

            float barStart = characterLabelWidth;

            float barEnd = Math.max(
                    barStart + dp(20),
                    chartWidth - frequencyLabelWidth
            );

            float availableBarWidth = barEnd - barStart;

            int highestFrequency =
                    frequentCharacters.get(0).getValue();

            for (int index = 0;
                 index < frequentCharacters.size();
                 index++) {

                Map.Entry<String, Integer> characterEntry =
                        frequentCharacters.get(index);

                float rowCenter = dp(14) + index * rowSpacing;
                float barHeight = dp(7);

                String visibleCharacter =
                        displayCharacter(characterEntry.getKey());

                setTextPaint(
                        COLOR_TEXT_PRIMARY,
                        12,
                        true
                );

                canvas.drawText(
                        visibleCharacter,
                        0,
                        rowCenter + dp(4),
                        paint
                );

                RectF trackBounds = new RectF(
                        barStart,
                        rowCenter - barHeight / 2f,
                        barEnd,
                        rowCenter + barHeight / 2f
                );

                paint.setColor(COLOR_TRACK);

                canvas.drawRoundRect(
                        trackBounds,
                        dp(5),
                        dp(5),
                        paint
                );

                float frequencyRatio =
                        characterEntry.getValue()
                                / (float) highestFrequency;

                float filledBarWidth =
                        availableBarWidth * frequencyRatio;

                RectF frequencyBounds = new RectF(
                        barStart,
                        rowCenter - barHeight / 2f,
                        barStart + filledBarWidth,
                        rowCenter + barHeight / 2f
                );

                paint.setColor(COLOR_ACCENT);

                canvas.drawRoundRect(
                        frequencyBounds,
                        dp(5),
                        dp(5),
                        paint
                );

                String frequencyLabel =
                        String.valueOf(characterEntry.getValue());

                setTextPaint(
                        COLOR_TEXT_SECONDARY,
                        11,
                        false
                );

                canvas.drawText(
                        frequencyLabel,
                        chartWidth - paint.measureText(frequencyLabel),
                        rowCenter + dp(4),
                        paint
                );
            }
        }
    }

    /**
     * Displays characters in their original order using a responsive grid.
     */
    public static final class CharacterPositionChart
            extends BaseChartView {

        private static final int CELL_SIZE_DP = 27;
        private static final int CELL_GAP_DP = 5;
        private static final int HORIZONTAL_PADDING_DP = 2;

        private int columnCount = 1;
        private int rowCount = 1;

        private boolean hasHiddenCharacters;

        public CharacterPositionChart(@NonNull Context context) {
            super(context);
        }

        @Override
        protected void onMeasure(
                int widthMeasureSpec,
                int heightMeasureSpec
        ) {

            int widthMode = MeasureSpec.getMode(widthMeasureSpec);
            int availableWidth = MeasureSpec.getSize(widthMeasureSpec);

            if (widthMode == MeasureSpec.UNSPECIFIED
                    || availableWidth <= 0) {

                availableWidth = Math.round(dp(320));
            }

            float cellSize = dp(CELL_SIZE_DP);
            float cellGap = dp(CELL_GAP_DP);
            float horizontalPadding = dp(HORIZONTAL_PADDING_DP);

            float usableWidth = Math.max(
                    cellSize,
                    availableWidth - horizontalPadding * 2
            );

            columnCount = Math.max(
                    1,
                    (int) (
                            (usableWidth + cellGap)
                                    / (cellSize + cellGap)
                    )
            );

            int visibleCharacterCount = Math.min(
                    characterAnalysis.getCharactersInOrder().size(),
                    BarcodeContentAnalyzer.MAX_POSITION_CHARACTERS
            );

            rowCount = Math.max(
                    1,
                    (int) Math.ceil(
                            visibleCharacterCount / (double) columnCount
                    )
            );

            hasHiddenCharacters =
                    characterAnalysis.getCharactersInOrder().size()
                            > BarcodeContentAnalyzer.MAX_POSITION_CHARACTERS;

            int desiredHeight = Math.round(
                    rowCount * cellSize
                            + Math.max(0, rowCount - 1) * cellGap
                            + horizontalPadding * 2
            );

            if (hasHiddenCharacters) {
                desiredHeight += Math.round(dp(23));
            }

            int measuredWidth = resolveSize(
                    availableWidth,
                    widthMeasureSpec
            );

            int measuredHeight = resolveSize(
                    desiredHeight,
                    heightMeasureSpec
            );

            setMeasuredDimension(
                    measuredWidth,
                    measuredHeight
            );
        }

        @Override
        protected void onDraw(@NonNull Canvas canvas) {
            super.onDraw(canvas);

            List<String> characters =
                    characterAnalysis.getCharactersInOrder();

            if (characters.isEmpty()) {
                drawEmptyState(
                        canvas,
                        "No character positions available"
                );
                return;
            }

            float cellSize = dp(CELL_SIZE_DP);
            float cellGap = dp(CELL_GAP_DP);
            float horizontalPadding = dp(HORIZONTAL_PADDING_DP);

            int visibleCharacterCount = Math.min(
                    characters.size(),
                    BarcodeContentAnalyzer.MAX_POSITION_CHARACTERS
            );

            for (int characterIndex = 0;
                 characterIndex < visibleCharacterCount;
                 characterIndex++) {

                String character = characters.get(characterIndex);

                int column = characterIndex % columnCount;
                int row = characterIndex / columnCount;

                float cellLeft =
                        horizontalPadding
                                + column * (cellSize + cellGap);

                float cellTop =
                        horizontalPadding
                                + row * (cellSize + cellGap);

                int characterCategory =
                        BarcodeContentAnalyzer.getCharacterCategory(
                                character.codePointAt(0)
                        );

                paint.setColor(
                        getCategoryColor(characterCategory)
                );

                paint.setStyle(Paint.Style.FILL);

                RectF cellBounds = new RectF(
                        cellLeft,
                        cellTop,
                        cellLeft + cellSize,
                        cellTop + cellSize
                );

                canvas.drawRoundRect(
                        cellBounds,
                        dp(6),
                        dp(6),
                        paint
                );

                String visibleCharacter =
                        displayCharacter(character);

                setTextPaint(
                        COLOR_BACKGROUND,
                        12,
                        true
                );

                float characterWidth =
                        paint.measureText(visibleCharacter);

                Paint.FontMetrics fontMetrics =
                        paint.getFontMetrics();

                float characterHeight =
                        fontMetrics.descent - fontMetrics.ascent;

                float textLeft =
                        cellLeft + (cellSize - characterWidth) / 2f;

                float textBaseline =
                        cellTop
                                + (cellSize - characterHeight) / 2f
                                - fontMetrics.ascent;

                canvas.drawText(
                        visibleCharacter,
                        textLeft,
                        textBaseline,
                        paint
                );
            }

            if (hasHiddenCharacters) {

                setTextPaint(
                        COLOR_TEXT_MUTED,
                        11,
                        false
                );

                float captionBaseline =
                        horizontalPadding
                                + rowCount * (cellSize + cellGap)
                                + dp(12);

                canvas.drawText(
                        "Showing first "
                                + BarcodeContentAnalyzer.MAX_POSITION_CHARACTERS
                                + " characters",
                        horizontalPadding,
                        captionBaseline,
                        paint
                );
            }
        }
    }
}


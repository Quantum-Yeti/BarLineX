package me.theoria.barlinex.domain.barcode;

import androidx.annotation.NonNull;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Analyzes barcode content and provides character statistics
 * for the preview screen's visualization components.
 */
public final class BarcodeContentAnalyzer {

    public static final int CATEGORY_NUMBER = 0;
    public static final int CATEGORY_UPPERCASE = 1;
    public static final int CATEGORY_LOWERCASE = 2;
    public static final int CATEGORY_WHITESPACE = 3;
    public static final int CATEGORY_SYMBOL = 4;

    public static final int CATEGORY_COUNT = 5;
    public static final int MAX_FREQUENCY_ITEMS = 6;
    public static final int MAX_POSITION_CHARACTERS = 120;

    private BarcodeContentAnalyzer() {
        // Utility class.
    }

    /**
     * Analyzes the supplied content using Unicode code points.
     *
     * @param content barcode content to analyze
     * @return immutable character analysis results
     */
    @NonNull
    public static CharacterAnalysis analyze(@NonNull String content) {

        int[] categoryCounts = new int[CATEGORY_COUNT];

        Map<String, Integer> characterFrequencies =
                new LinkedHashMap<>();

        List<String> charactersInOrder = new ArrayList<>();

        content.codePoints().forEach(codePoint -> {

            String character = new String(
                    Character.toChars(codePoint)
            );

            charactersInOrder.add(character);

            int category = getCharacterCategory(codePoint);
            categoryCounts[category]++;

            characterFrequencies.merge(
                    character,
                    1,
                    Integer::sum
            );
        });

        return new CharacterAnalysis(
                categoryCounts,
                characterFrequencies,
                charactersInOrder,
                charactersInOrder.size()
        );
    }

    /**
     * Determines which visualization category contains a character.
     *
     * @param codePoint Unicode code point
     * @return corresponding character category
     */
    public static int getCharacterCategory(int codePoint) {

        if (Character.isDigit(codePoint)) {
            return CATEGORY_NUMBER;
        }

        if (Character.isUpperCase(codePoint)) {
            return CATEGORY_UPPERCASE;
        }

        if (Character.isLowerCase(codePoint)) {
            return CATEGORY_LOWERCASE;
        }

        if (Character.isWhitespace(codePoint)
                || Character.isSpaceChar(codePoint)) {
            return CATEGORY_WHITESPACE;
        }

        return CATEGORY_SYMBOL;
    }

    /**
     * Stores the results of a barcode content analysis.
     */
    public static final class CharacterAnalysis {

        private final int[] categoryCounts;
        private final Map<String, Integer> characterFrequencies;
        private final List<String> charactersInOrder;
        private final int totalCharacterCount;

        private CharacterAnalysis(
                int[] categoryCounts,
                Map<String, Integer> characterFrequencies,
                List<String> charactersInOrder,
                int totalCharacterCount
        ) {

            this.categoryCounts = categoryCounts.clone();

            this.characterFrequencies =
                    Collections.unmodifiableMap(
                            new LinkedHashMap<>(characterFrequencies)
                    );

            this.charactersInOrder =
                    Collections.unmodifiableList(
                            new ArrayList<>(charactersInOrder)
                    );

            this.totalCharacterCount = totalCharacterCount;
        }

        public int getCategoryCount(int category) {

            if (category < 0 || category >= CATEGORY_COUNT) {
                throw new IllegalArgumentException(
                        "Invalid character category: " + category
                );
            }

            return categoryCounts[category];
        }

        public int getTotalCharacterCount() {
            return totalCharacterCount;
        }

        @NonNull
        public List<String> getCharactersInOrder() {
            return charactersInOrder;
        }

        @NonNull
        public List<Map.Entry<String, Integer>>
        getMostFrequentCharacters() {

            List<Map.Entry<String, Integer>> entries =
                    new ArrayList<>(characterFrequencies.entrySet());

            entries.sort(
                    Comparator
                            .<Map.Entry<String, Integer>>
                                    comparingInt(Map.Entry::getValue)
                            .reversed()
                            .thenComparing(Map.Entry::getKey)
            );

            if (entries.size() > MAX_FREQUENCY_ITEMS) {
                entries = new ArrayList<>(
                        entries.subList(0, MAX_FREQUENCY_ITEMS)
                );
            }

            return Collections.unmodifiableList(entries);
        }
    }
}

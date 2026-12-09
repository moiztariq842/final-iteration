package edu.persianlearningapp.dto;

/**
 * Which similarity measure produced a question score (FR-TE-09, FR-PE-07, BR-13).
 * NONE is used for the objective exercise types, which are scored as right or wrong.
 */
public enum SimilarityType {

    NONE("", ""),
    BLEU("متن کی مشابہت (BLEU)", "Textual similarity (BLEU)"),
    LEVENSHTEIN("حروف کی مشابہت (Levenshtein)", "Character similarity (Levenshtein)");

    private final String urduLabel;
    private final String englishLabel;

    SimilarityType(String urduLabel, String englishLabel) {
        this.urduLabel = urduLabel;
        this.englishLabel = englishLabel;
    }

    public String getUrduLabel() {
        return urduLabel;
    }

    public String getEnglishLabel() {
        return englishLabel;
    }

    public String getDisplayLabel() {
        return this == NONE ? "" : urduLabel + " — " + englishLabel;
    }
}

package edu.persianlearningapp.dataaccesslayer;

/**
 * The five supported exercise types: the four of Iteration 2 (FR-EX-01) and Persian typing,
 * added in Iteration 3 (FR-PT-01). Each value carries its Urdu and English label so every
 * screen shows the same name. Stored in the database by name().
 */
public enum ExerciseType {

    MULTIPLE_CHOICE("کثیر انتخابی سوال", "Multiple Choice"),
    VOCABULARY_MATCHING("الفاظ کی جوڑیاں ملانا", "Vocabulary Matching"),
    SENTENCE_COMPLETION("جملہ مکمل کریں", "Sentence Completion"),
    TRANSLATION("ترجمہ", "Translation"),
    PERSIAN_TYPING("فارسی ٹائپنگ", "Persian Typing");

    private final String urduLabel;
    private final String englishLabel;

    ExerciseType(String urduLabel, String englishLabel) {
        this.urduLabel = urduLabel;
        this.englishLabel = englishLabel;
    }

    public String getUrduLabel() {
        return urduLabel;
    }

    public String getEnglishLabel() {
        return englishLabel;
    }

    /** Label shown on screen, e.g. "ترجمہ — Translation". */
    public String getDisplayLabel() {
        return urduLabel + " — " + englishLabel;
    }
}

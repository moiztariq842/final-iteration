package edu.persianlearningapp.dataaccesslayer;

/**
 * The seven kinds of chapter component supported by the application (FR-CS-01).
 * Each value carries its Urdu and English label so every screen shows the same name.
 */
public enum ComponentType {

    LEARNING_OBJECTIVES("سیکھنے کے مقاصد", "Learning Objectives"),
    PERSIAN_DIALOGUE("فارسی مکالمہ", "Persian Dialogue"),
    PERSIAN_READING_PASSAGE("فارسی عبارت برائے مطالعہ", "Persian Reading Passage"),
    URDU_EXPLANATION("اردو ترجمہ یا وضاحت", "Urdu Translation / Explanation"),
    GRAMMAR_NOTE("قواعد یا زبان کا نوٹ", "Grammar / Language Note"),
    EXAMPLES("مثالیں", "Examples"),
    GLOSSARY("لغت", "Glossary");

    private final String urduLabel;
    private final String englishLabel;

    ComponentType(String urduLabel, String englishLabel) {
        this.urduLabel = urduLabel;
        this.englishLabel = englishLabel;
    }

    public String getUrduLabel() {
        return urduLabel;
    }

    public String getEnglishLabel() {
        return englishLabel;
    }

    /** Label shown on screen, e.g. "مثالیں — Examples". */
    public String getDisplayLabel() {
        return urduLabel + " — " + englishLabel;
    }
}

package edu.persianlearningapp.dto;

/**
 * The outcome of one evaluated question (SRS 7.4, FR-RF-04, FR-RF-06).
 * Objective types (multiple choice, matching, sentence completion) are correct, partly correct
 * (matching only) or incorrect; translation and Persian typing are similarity-based (BR-13).
 * An unanswered question is always its own status, never "incorrect".
 */
public enum ResultStatus {

    CORRECT("درست", "Correct"),
    PARTLY_CORRECT("جزوی طور پر درست", "Partly correct"),
    INCORRECT("غلط", "Incorrect"),
    SIMILARITY("مشابہت پر مبنی", "Similarity-based"),
    UNANSWERED("جواب نہیں دیا گیا", "Not answered");

    private final String urduLabel;
    private final String englishLabel;

    ResultStatus(String urduLabel, String englishLabel) {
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
        return urduLabel + " — " + englishLabel;
    }
}

package edu.persianlearningapp.dto;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * One question of the result screen, ready to display (UC-12, FR-RF-02 to FR-RF-06): every text is
 * already formatted and labelled, so the screen only lays it out (NFR-MT-04).
 */
public class FeedbackRowDTO implements Serializable {

    /** Iteration 4 (WP-01): sent between client and server, so the class version is fixed. */
    private static final long serialVersionUID = 1L;

    private final int number;
    private final String typeLabel;
    private final String prompt;
    private final String learnerAnswerText;
    private final String modelAnswerText;
    private final String scoreText;
    private final ResultStatus status;
    private final String statusLabel;
    private final String similarityLabel;
    private final List<FeedbackItemDTO> details;

    public FeedbackRowDTO(int number, String typeLabel, String prompt, String learnerAnswerText,
                          String modelAnswerText, String scoreText, ResultStatus status, String statusLabel,
                          String similarityLabel, List<FeedbackItemDTO> details) {
        this.number = number;
        this.typeLabel = typeLabel;
        this.prompt = prompt;
        this.learnerAnswerText = learnerAnswerText;
        this.modelAnswerText = modelAnswerText;
        this.scoreText = scoreText;
        this.status = status;
        this.statusLabel = statusLabel;
        this.similarityLabel = similarityLabel;
        this.details = Collections.unmodifiableList(
                details == null ? new ArrayList<FeedbackItemDTO>() : new ArrayList<FeedbackItemDTO>(details));
    }

    public int getNumber() {
        return number;
    }

    public String getTypeLabel() {
        return typeLabel;
    }

    public String getPrompt() {
        return prompt;
    }

    public String getLearnerAnswerText() {
        return learnerAnswerText;
    }

    public String getModelAnswerText() {
        return modelAnswerText;
    }

    public String getScoreText() {
        return scoreText;
    }

    public ResultStatus getStatus() {
        return status;
    }

    public String getStatusLabel() {
        return statusLabel;
    }

    /** "" for objective questions; e.g. "Textual similarity (BLEU)" for translation (FR-RF-05). */
    public String getSimilarityLabel() {
        return similarityLabel;
    }

    public boolean isSimilarityBased() {
        return !similarityLabel.isEmpty();
    }

    public List<FeedbackItemDTO> getDetails() {
        return details;
    }
}

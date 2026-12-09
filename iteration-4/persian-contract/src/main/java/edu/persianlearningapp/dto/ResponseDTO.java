package edu.persianlearningapp.dto;

import java.io.Serializable;

/**
 * DTO for the learner's current response to one question of the active attempt (SRS 7.3).
 * Each kind of answer has its own subclass: a chosen option, formed pairs, or typed text.
 * Part of the shared Iteration 3 contract between UC-11 (attempt) and the evaluators.
 */
public abstract class ResponseDTO implements Serializable {

    /** Iteration 4 (WP-01): sent between client and server, so the class version is fixed. */
    private static final long serialVersionUID = 1L;

    private final String questionId;

    protected ResponseDTO(String questionId) {
        this.questionId = questionId;
    }

    public String getQuestionId() {
        return questionId;
    }

    /** FR-EA-09: false when the learner has not given any answer to this question yet. */
    public abstract boolean isAnswered();
}

package edu.persianlearningapp.dto;

import java.io.Serializable;

/**
 * Iteration 4 (WP-01): one option of a multiple-choice question AS THE LEARNER SEES IT - its id and text
 * only. Unlike AnswerOptionDTO it has no "correct" flag, so the answer key never leaves the server.
 */
public class ChoiceOptionViewDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String id;
    private final String text;

    public ChoiceOptionViewDTO(String id, String text) {
        this.id = id;
        this.text = text;
    }

    public String getId() {
        return id;
    }

    public String getText() {
        return text;
    }

    @Override
    public String toString() {
        return text;
    }
}

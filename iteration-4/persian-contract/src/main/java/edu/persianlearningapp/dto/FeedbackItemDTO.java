package edu.persianlearningapp.dto;

import java.io.Serializable;

/**
 * One line of detailed feedback inside a question result, for example one matched pair
 * of a vocabulary-matching question and whether the learner got it right (FR-RF-04).
 */
public class FeedbackItemDTO implements Serializable {

    /** Iteration 4 (WP-01): sent between client and server, so the class version is fixed. */
    private static final long serialVersionUID = 1L;

    private final String text;
    private final boolean correct;

    public FeedbackItemDTO(String text, boolean correct) {
        this.text = text;
        this.correct = correct;
    }

    public String getText() {
        return text;
    }

    public boolean isCorrect() {
        return correct;
    }
}

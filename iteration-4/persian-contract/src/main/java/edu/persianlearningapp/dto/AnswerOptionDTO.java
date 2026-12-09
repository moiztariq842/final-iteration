package edu.persianlearningapp.dto;

import java.io.Serializable;

/**
 * DTO for one answer option of a multiple-choice question (SRS 6.3).
 * The "correct" mark belongs to the option itself, so re-ordering or editing the
 * other options never silently moves it (FR-MC-05).
 */
public class AnswerOptionDTO implements Serializable {

    /** Iteration 4 (WP-01): sent between client and server, so the class version is fixed. */
    private static final long serialVersionUID = 1L;

    private String id;
    private String text;
    private boolean correct;

    public AnswerOptionDTO() {
    }

    public AnswerOptionDTO(String id, String text, boolean correct) {
        this.id = id;
        this.text = text;
        this.correct = correct;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }

    public boolean isCorrect() {
        return correct;
    }

    public void setCorrect(boolean correct) {
        this.correct = correct;
    }

    @Override
    public String toString() {
        return text;
    }
}

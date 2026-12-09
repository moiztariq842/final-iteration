package edu.persianlearningapp.dto;

/**
 * One line of detailed feedback inside a question result, for example one matched pair
 * of a vocabulary-matching question and whether the learner got it right (FR-RF-04).
 */
public class FeedbackItemDTO {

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

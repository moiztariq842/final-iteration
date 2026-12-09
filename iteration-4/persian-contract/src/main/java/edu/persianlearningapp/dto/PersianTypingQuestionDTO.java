package edu.persianlearningapp.dto;

import java.util.ArrayList;
import java.util.List;

/**
 * DTO for a Persian-typing question (Iteration 3, SRS 7.2): the common question data plus the
 * required model Persian answer and the optional, ordered alternative accepted answers.
 *
 * It is part of the shared Iteration 3 contract: UC-09 creates and stores it, UC-11 evaluates
 * learner responses against its accepted answers.
 */
public class PersianTypingQuestionDTO extends QuestionDTO {

    /** Iteration 4 (WP-01): sent between client and server, so the class version is fixed. */
    private static final long serialVersionUID = 1L;

    private String modelAnswer;
    private List<String> alternativeAnswers = new ArrayList<String>();

    public PersianTypingQuestionDTO() {
        setExerciseType(ExerciseType.PERSIAN_TYPING);
    }

    public PersianTypingQuestionDTO(String id, String chapterId, int displayOrder, String prompt,
                                    String modelAnswer, List<String> alternativeAnswers) {
        super(id, chapterId, ExerciseType.PERSIAN_TYPING, displayOrder, prompt);
        this.modelAnswer = modelAnswer;
        setAlternativeAnswers(alternativeAnswers);
    }

    public String getModelAnswer() {
        return modelAnswer;
    }

    public void setModelAnswer(String modelAnswer) {
        this.modelAnswer = modelAnswer;
    }

    public List<String> getAlternativeAnswers() {
        return alternativeAnswers;
    }

    public void setAlternativeAnswers(List<String> alternativeAnswers) {
        this.alternativeAnswers = (alternativeAnswers == null)
                ? new ArrayList<String>() : new ArrayList<String>(alternativeAnswers);
    }

    /** Every accepted answer, the model answer first. */
    public List<String> getAcceptedAnswers() {
        List<String> all = new ArrayList<String>();
        all.add(modelAnswer);
        all.addAll(alternativeAnswers);
        return all;
    }
}

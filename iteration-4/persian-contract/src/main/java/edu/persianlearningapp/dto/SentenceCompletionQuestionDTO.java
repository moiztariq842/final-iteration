package edu.persianlearningapp.dto;

import java.util.ArrayList;
import java.util.List;

/**
 * DTO for a sentence-completion question (UC-07): the common question data plus the
 * incomplete sentence (with a blank marker), the required model completion and the
 * optional, ordered alternative accepted completions.
 */
public class SentenceCompletionQuestionDTO extends QuestionDTO {

    /** Iteration 4 (WP-01): sent between client and server, so the class version is fixed. */
    private static final long serialVersionUID = 1L;

    private String sentence;
    private String modelCompletion;
    private List<String> alternativeCompletions = new ArrayList<String>();

    public SentenceCompletionQuestionDTO() {
        setExerciseType(ExerciseType.SENTENCE_COMPLETION);
    }

    public SentenceCompletionQuestionDTO(String id, String chapterId, int displayOrder, String prompt,
                                      String sentence, String modelCompletion,
                                      List<String> alternativeCompletions) {
        super(id, chapterId, ExerciseType.SENTENCE_COMPLETION, displayOrder, prompt);
        this.sentence = sentence;
        this.modelCompletion = modelCompletion;
        setAlternativeCompletions(alternativeCompletions);
    }

    public String getSentence() {
        return sentence;
    }

    public void setSentence(String sentence) {
        this.sentence = sentence;
    }

    public String getModelCompletion() {
        return modelCompletion;
    }

    public void setModelCompletion(String modelCompletion) {
        this.modelCompletion = modelCompletion;
    }

    public List<String> getAlternativeCompletions() {
        return alternativeCompletions;
    }

    public void setAlternativeCompletions(List<String> alternativeCompletions) {
        this.alternativeCompletions = (alternativeCompletions == null)
                ? new ArrayList<String>() : new ArrayList<String>(alternativeCompletions);
    }

    /** BR-10: every accepted answer, the model completion first. */
    public List<String> getAcceptedAnswers() {
        List<String> all = new ArrayList<String>();
        all.add(modelCompletion);
        all.addAll(alternativeCompletions);
        return all;
    }
}

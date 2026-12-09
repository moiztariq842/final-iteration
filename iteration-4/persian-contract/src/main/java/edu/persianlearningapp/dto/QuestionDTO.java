package edu.persianlearningapp.dto;

import java.io.Serializable;

/**
 * DTO with the data every question has (SRS 6.2): id, parent chapter, exercise type,
 * display order and prompt. Each exercise type extends it with its own data
 * (MultipleChoiceQuestionDTO, VocabularyMatchingQuestionDTO, SentenceCompletionQuestionDTO,
 * TranslationQuestionDTO).
 */
public class QuestionDTO implements Serializable, Versioned {

    /** Iteration 4 (WP-01): sent between client and server, so the class version is fixed. */
    private static final long serialVersionUID = 1L;

    private String id;
    private String chapterId;
    private ExerciseType exerciseType;
    private int displayOrder;   // position in the chapter's saved question sequence (unique per chapter)
    private String prompt;

    private int version;    // Iteration 4: row version for optimistic locking (0 for a new row)

    public QuestionDTO() {
    }

    public QuestionDTO(String id, String chapterId, ExerciseType exerciseType, int displayOrder, String prompt) {
        this.id = id;
        this.chapterId = chapterId;
        this.exerciseType = exerciseType;
        this.displayOrder = displayOrder;
        this.prompt = prompt;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getChapterId() {
        return chapterId;
    }

    public void setChapterId(String chapterId) {
        this.chapterId = chapterId;
    }

    public ExerciseType getExerciseType() {
        return exerciseType;
    }

    public void setExerciseType(ExerciseType exerciseType) {
        this.exerciseType = exerciseType;
    }

    public int getDisplayOrder() {
        return displayOrder;
    }

    public void setDisplayOrder(int displayOrder) {
        this.displayOrder = displayOrder;
    }

    public String getPrompt() {
        return prompt;
    }

    public void setPrompt(String prompt) {
        this.prompt = prompt;
    }

    /** Iteration 4 (WP-01): the row version this copy was loaded with (optimistic locking). */
    @Override
    public int getVersion() {
        return version;
    }

    public void setVersion(int version) {
        this.version = version;
    }

    @Override
    public String toString() {
        return prompt;
    }
}

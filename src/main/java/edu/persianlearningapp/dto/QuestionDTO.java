package edu.persianlearningapp.dto;

import edu.persianlearningapp.dataaccesslayer.ExerciseType;

/**
 * DTO with the data every question has (SRS 6.2): id, parent chapter, exercise type,
 * display order and prompt. Each exercise type extends it with its own data
 * (MultipleChoiceQuestionDTO, VocabularyMatchingQuestionDTO, SentenceCompletionQuestionDTO,
 * TranslationQuestionDTO).
 */
public class QuestionDTO {

    private String id;
    private String chapterId;
    private ExerciseType exerciseType;
    private int displayOrder;   // position in the chapter's saved question sequence (unique per chapter)
    private String prompt;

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

    @Override
    public String toString() {
        return prompt;
    }
}

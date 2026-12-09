package edu.persianlearningapp.dto;

import java.util.ArrayList;
import java.util.List;

/**
 * DTO for a translation question (UC-08): the common question data plus the source
 * text, the required model translation and the optional, ordered alternative
 * accepted translations.
 */
public class TranslationQuestionDTO extends QuestionDTO {

    /** Iteration 4 (WP-01): sent between client and server, so the class version is fixed. */
    private static final long serialVersionUID = 1L;

    private String sourceText;
    private String modelTranslation;
    private List<String> alternativeTranslations = new ArrayList<String>();

    public TranslationQuestionDTO() {
        setExerciseType(ExerciseType.TRANSLATION);
    }

    public TranslationQuestionDTO(String id, String chapterId, int displayOrder, String prompt,
                               String sourceText, String modelTranslation,
                               List<String> alternativeTranslations) {
        super(id, chapterId, ExerciseType.TRANSLATION, displayOrder, prompt);
        this.sourceText = sourceText;
        this.modelTranslation = modelTranslation;
        setAlternativeTranslations(alternativeTranslations);
    }

    public String getSourceText() {
        return sourceText;
    }

    public void setSourceText(String sourceText) {
        this.sourceText = sourceText;
    }

    public String getModelTranslation() {
        return modelTranslation;
    }

    public void setModelTranslation(String modelTranslation) {
        this.modelTranslation = modelTranslation;
    }

    public List<String> getAlternativeTranslations() {
        return alternativeTranslations;
    }

    public void setAlternativeTranslations(List<String> alternativeTranslations) {
        this.alternativeTranslations = (alternativeTranslations == null)
                ? new ArrayList<String>() : new ArrayList<String>(alternativeTranslations);
    }

    /** BR-10: every accepted translation, the model translation first. */
    public List<String> getAcceptedAnswers() {
        List<String> all = new ArrayList<String>();
        all.add(modelTranslation);
        all.addAll(alternativeTranslations);
        return all;
    }
}

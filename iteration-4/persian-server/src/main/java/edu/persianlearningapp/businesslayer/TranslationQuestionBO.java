package edu.persianlearningapp.businesslayer;

import edu.persianlearningapp.dataaccesslayer.DALException;
import edu.persianlearningapp.dto.ExerciseType;
import edu.persianlearningapp.dataaccesslayer.IDALFacade;
import edu.persianlearningapp.dto.TranslationQuestionDTO;

import java.util.List;
import java.util.UUID;

/**
 * Business Object for UC-08: Manage translation questions.
 *
 * Rules: nonblank prompt and source text (FR-TR-01); a required model translation
 * (FR-TR-02, BR-08); optional alternatives that are not blank and not duplicated
 * (FR-TR-03, FR-TR-05, BR-09). Only outer spaces are removed - every Persian and Urdu
 * character inside the text is kept exactly (FR-TR-06).
 */
public class TranslationQuestionBO extends QuestionBO implements ITranslationQuestionBO {

    public TranslationQuestionBO(IDALFacade dal) {
        super(dal);
    }

    @Override
    public ExerciseType getExerciseType() {
        return ExerciseType.TRANSLATION;
    }

    @Override
    public List<TranslationQuestionDTO> getTranslationQuestions(String chapterId) throws BusinessException {
        requireChapter(chapterId);
        try {
            return dal.getTranslationQuestionsByChapter(chapterId);
        } catch (DALException e) {
            throw BusinessException.databaseError("loading the translation questions", e);
        }
    }

    @Override
    public TranslationQuestionDTO getTranslationQuestion(String questionId) throws BusinessException {
        requireQuestionId(questionId);
        TranslationQuestionDTO question;
        try {
            question = dal.getTranslationQuestionById(questionId);
        } catch (DALException e) {
            throw BusinessException.databaseError("loading the question", e);
        }
        if (question == null) {
            throw questionNotFound();
        }
        return question;
    }

    @Override
    public TranslationQuestionDTO addTranslationQuestion(String chapterId, String prompt, String sourceText,
                                           String modelTranslation, List<String> alternatives)
            throws BusinessException {
        requireChapter(chapterId);
        requireExerciseTypeSelected(chapterId);
        String cleanPrompt = validatePrompt(prompt);
        String cleanSource = validateSource(sourceText);
        String cleanModel = validateModel(modelTranslation);
        List<String> cleanAlternatives = validateAlternatives(cleanModel, alternatives, "ترجمہ", "translation");

        TranslationQuestionDTO question = new TranslationQuestionDTO(UUID.randomUUID().toString(), chapterId,
                nextDisplayOrder(chapterId), cleanPrompt, cleanSource, cleanModel, cleanAlternatives);
        try {
            dal.addTranslationQuestion(question);
        } catch (DALException e) {
            throw BusinessException.databaseError("saving the question", e);
        }
        return question;
    }

    /** FR-EX-07, FR-TR-04: replaces source text, model translation and alternatives (in list order). */
    @Override
    public TranslationQuestionDTO updateTranslationQuestion(String questionId, String prompt, String sourceText,
                                              String modelTranslation, List<String> alternatives, int expectedVersion)
            throws BusinessException {
        String cleanPrompt = validatePrompt(prompt);
        String cleanSource = validateSource(sourceText);
        String cleanModel = validateModel(modelTranslation);
        List<String> cleanAlternatives = validateAlternatives(cleanModel, alternatives, "ترجمہ", "translation");

        TranslationQuestionDTO question = getTranslationQuestion(questionId);

        OptimisticLock.checkLoadedVersion(question, expectedVersion, "question");   // Iteration 4
        question.setPrompt(cleanPrompt);
        question.setSourceText(cleanSource);
        question.setModelTranslation(cleanModel);
        question.setAlternativeTranslations(cleanAlternatives);
        try {
            OptimisticLock.checkSaved(dal.updateTranslationQuestion(question), "question");   // Iteration 4: WHERE version = ?
        } catch (DALException e) {
            throw BusinessException.databaseError("updating the question", e);
        }
        return question;
    }

    /** @return true if deleted, false if the administrator cancelled (nothing changes) */
    @Override
    public boolean deleteTranslationQuestion(String questionId, boolean confirmed) throws BusinessException {
        if (!confirmed) {
            return false;
        }
        getTranslationQuestion(questionId);
        try {
            return dal.deleteTranslationQuestion(questionId);
        } catch (DALException e) {
            throw BusinessException.databaseError("deleting the question", e);
        }
    }

    private static String validateSource(String sourceText) throws BusinessException {
        return requireText(sourceText, "sourceText", MAX_BODY_LENGTH, "ترجمے کے لیے متن", "Source text");
    }

    private static String validateModel(String modelTranslation) throws BusinessException {
        return requireText(modelTranslation, "modelTranslation", MAX_ANSWER_LENGTH,
                "ماڈل ترجمہ", "Model translation");
    }

    /** FR-EX-11: moves one question a single place up or down, using the shared ordering rules of QuestionBO. */
    @Override
    public void moveTranslationQuestion(String chapterId, String questionId, boolean up) throws BusinessException {
        moveQuestion(chapterId, questionId, up);
    }
}

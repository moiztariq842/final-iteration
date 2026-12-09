package edu.persianlearningapp.businesslayer;

import edu.persianlearningapp.dto.Versioned;
import edu.persianlearningapp.dto.TranslationQuestionDTO;

import java.util.List;

/**
 * Business operations of UC-08: manage translation questions.
 * Small interface (Interface Segregation Principle): implemented by TranslationQuestionBO
 * and, through IBusinessFacade, by BusinessFacade. TranslationUI depends only on this.
 */
public interface ITranslationQuestionBO {

    List<TranslationQuestionDTO> getTranslationQuestions(String chapterId) throws BusinessException;

    TranslationQuestionDTO getTranslationQuestion(String questionId) throws BusinessException;

    TranslationQuestionDTO addTranslationQuestion(String chapterId, String prompt, String sourceText,
                                               String modelTranslation, List<String> alternatives)
            throws BusinessException;

    /** Iteration 4: saves only if the row still has expectedVersion; otherwise a CONFLICT BusinessException. */
    TranslationQuestionDTO updateTranslationQuestion(String questionId, String prompt, String sourceText, String modelTranslation, List<String> alternatives, int expectedVersion) throws BusinessException;

    /** The same change without the Iteration 4 version check (kept for the Iteration 1-3 callers and tests). */
    default TranslationQuestionDTO updateTranslationQuestion(String questionId, String prompt, String sourceText, String modelTranslation, List<String> alternatives) throws BusinessException {
        return updateTranslationQuestion(questionId, prompt, sourceText, modelTranslation, alternatives, Versioned.ANY_VERSION);
    }

    boolean deleteTranslationQuestion(String questionId, boolean confirmed) throws BusinessException;

    void moveTranslationQuestion(String chapterId, String questionId, boolean up) throws BusinessException;
}

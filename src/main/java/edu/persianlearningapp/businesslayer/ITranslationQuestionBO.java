package edu.persianlearningapp.businesslayer;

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

    TranslationQuestionDTO updateTranslationQuestion(String questionId, String prompt, String sourceText,
                                                  String modelTranslation, List<String> alternatives)
            throws BusinessException;

    boolean deleteTranslationQuestion(String questionId, boolean confirmed) throws BusinessException;

    void moveTranslationQuestion(String chapterId, String questionId, boolean up) throws BusinessException;
}

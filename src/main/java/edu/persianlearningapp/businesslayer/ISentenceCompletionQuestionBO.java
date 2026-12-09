package edu.persianlearningapp.businesslayer;

import edu.persianlearningapp.dto.SentenceCompletionQuestionDTO;

import java.util.List;

/**
 * Business operations of UC-07: manage sentence-completion questions.
 * Small interface (Interface Segregation Principle): implemented by SentenceCompletionQuestionBO
 * and, through IBusinessFacade, by BusinessFacade. SentenceCompletionUI depends only on this.
 */
public interface ISentenceCompletionQuestionBO {

    List<SentenceCompletionQuestionDTO> getSentenceCompletionQuestions(String chapterId) throws BusinessException;

    SentenceCompletionQuestionDTO getSentenceCompletionQuestion(String questionId) throws BusinessException;

    SentenceCompletionQuestionDTO addSentenceCompletionQuestion(String chapterId, String prompt, String sentence,
                                                             String modelCompletion, List<String> alternatives)
            throws BusinessException;

    SentenceCompletionQuestionDTO updateSentenceCompletionQuestion(String questionId, String prompt, String sentence,
                                                                String modelCompletion, List<String> alternatives)
            throws BusinessException;

    boolean deleteSentenceCompletionQuestion(String questionId, boolean confirmed) throws BusinessException;

    void moveSentenceCompletionQuestion(String chapterId, String questionId, boolean up) throws BusinessException;
}

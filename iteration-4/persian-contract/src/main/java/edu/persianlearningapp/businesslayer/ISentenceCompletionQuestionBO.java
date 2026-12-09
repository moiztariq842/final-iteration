package edu.persianlearningapp.businesslayer;

import edu.persianlearningapp.dto.Versioned;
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

    /** Iteration 4: saves only if the row still has expectedVersion; otherwise a CONFLICT BusinessException. */
    SentenceCompletionQuestionDTO updateSentenceCompletionQuestion(String questionId, String prompt, String sentence, String modelCompletion, List<String> alternatives, int expectedVersion) throws BusinessException;

    /** The same change without the Iteration 4 version check (kept for the Iteration 1-3 callers and tests). */
    default SentenceCompletionQuestionDTO updateSentenceCompletionQuestion(String questionId, String prompt, String sentence, String modelCompletion, List<String> alternatives) throws BusinessException {
        return updateSentenceCompletionQuestion(questionId, prompt, sentence, modelCompletion, alternatives, Versioned.ANY_VERSION);
    }

    boolean deleteSentenceCompletionQuestion(String questionId, boolean confirmed) throws BusinessException;

    void moveSentenceCompletionQuestion(String chapterId, String questionId, boolean up) throws BusinessException;
}

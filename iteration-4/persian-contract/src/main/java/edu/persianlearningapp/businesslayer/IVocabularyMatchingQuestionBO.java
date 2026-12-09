package edu.persianlearningapp.businesslayer;

import edu.persianlearningapp.dto.Versioned;
import edu.persianlearningapp.dto.MatchingPairDTO;
import edu.persianlearningapp.dto.VocabularyMatchingQuestionDTO;

import java.util.List;

/**
 * Business operations of UC-06: manage vocabulary-matching questions.
 * Small interface (Interface Segregation Principle): implemented by VocabularyMatchingQuestionBO
 * and, through IBusinessFacade, by BusinessFacade. VocabularyMatchingUI depends only on this.
 */
public interface IVocabularyMatchingQuestionBO {

    List<VocabularyMatchingQuestionDTO> getVocabularyMatchingQuestions(String chapterId) throws BusinessException;

    VocabularyMatchingQuestionDTO getVocabularyMatchingQuestion(String questionId) throws BusinessException;

    VocabularyMatchingQuestionDTO addVocabularyMatchingQuestion(String chapterId, String prompt,
                                                             List<MatchingPairDTO> pairs) throws BusinessException;

    /** Iteration 4: saves only if the row still has expectedVersion; otherwise a CONFLICT BusinessException. */
    VocabularyMatchingQuestionDTO updateVocabularyMatchingQuestion(String questionId, String prompt, List<MatchingPairDTO> pairs, int expectedVersion) throws BusinessException;

    /** The same change without the Iteration 4 version check (kept for the Iteration 1-3 callers and tests). */
    default VocabularyMatchingQuestionDTO updateVocabularyMatchingQuestion(String questionId, String prompt, List<MatchingPairDTO> pairs) throws BusinessException {
        return updateVocabularyMatchingQuestion(questionId, prompt, pairs, Versioned.ANY_VERSION);
    }

    boolean deleteVocabularyMatchingQuestion(String questionId, boolean confirmed) throws BusinessException;

    void moveVocabularyMatchingQuestion(String chapterId, String questionId, boolean up) throws BusinessException;

    List<MatchingPairDTO> getGlossaryPairsForMatching(String chapterId) throws BusinessException;
}

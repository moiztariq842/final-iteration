package edu.persianlearningapp.businesslayer;

import edu.persianlearningapp.dto.Versioned;
import edu.persianlearningapp.dto.PersianTypingQuestionDTO;

import java.util.List;

/**
 * Business operations of UC-09: manage Persian-typing questions.
 * Small interface (Interface Segregation Principle): implemented by PersianTypingQuestionBO
 * and, through IBusinessFacade, by BusinessFacade. PersianTypingUI depends only on this.
 */
public interface IPersianTypingQuestionBO {

    List<PersianTypingQuestionDTO> getPersianTypingQuestions(String chapterId) throws BusinessException;

    PersianTypingQuestionDTO getPersianTypingQuestion(String questionId) throws BusinessException;

    PersianTypingQuestionDTO addPersianTypingQuestion(String chapterId, String prompt, String modelAnswer,
                                                      List<String> alternatives) throws BusinessException;

    /** Iteration 4: saves only if the row still has expectedVersion; otherwise a CONFLICT BusinessException. */
    PersianTypingQuestionDTO updatePersianTypingQuestion(String questionId, String prompt, String modelAnswer, List<String> alternatives, int expectedVersion) throws BusinessException;

    /** The same change without the Iteration 4 version check (kept for the Iteration 1-3 callers and tests). */
    default PersianTypingQuestionDTO updatePersianTypingQuestion(String questionId, String prompt, String modelAnswer, List<String> alternatives) throws BusinessException {
        return updatePersianTypingQuestion(questionId, prompt, modelAnswer, alternatives, Versioned.ANY_VERSION);
    }

    boolean deletePersianTypingQuestion(String questionId, boolean confirmed) throws BusinessException;

    void movePersianTypingQuestion(String chapterId, String questionId, boolean up) throws BusinessException;
}

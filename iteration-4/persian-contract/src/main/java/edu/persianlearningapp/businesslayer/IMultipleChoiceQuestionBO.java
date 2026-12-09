package edu.persianlearningapp.businesslayer;

import edu.persianlearningapp.dto.Versioned;
import edu.persianlearningapp.dto.AnswerOptionDTO;
import edu.persianlearningapp.dto.MultipleChoiceQuestionDTO;

import java.util.List;

/**
 * Business operations of UC-05: manage multiple-choice questions.
 * Small interface (Interface Segregation Principle): implemented by MultipleChoiceQuestionBO
 * and, through IBusinessFacade, by BusinessFacade. MultipleChoiceUI depends only on this.
 */
public interface IMultipleChoiceQuestionBO {

    List<MultipleChoiceQuestionDTO> getMultipleChoiceQuestions(String chapterId) throws BusinessException;

    MultipleChoiceQuestionDTO getMultipleChoiceQuestion(String questionId) throws BusinessException;

    MultipleChoiceQuestionDTO addMultipleChoiceQuestion(String chapterId, String prompt, List<AnswerOptionDTO> options)
            throws BusinessException;

    /** Iteration 4: saves only if the row still has expectedVersion; otherwise a CONFLICT BusinessException. */
    MultipleChoiceQuestionDTO updateMultipleChoiceQuestion(String questionId, String prompt, List<AnswerOptionDTO> options, int expectedVersion) throws BusinessException;

    /** The same change without the Iteration 4 version check (kept for the Iteration 1-3 callers and tests). */
    default MultipleChoiceQuestionDTO updateMultipleChoiceQuestion(String questionId, String prompt, List<AnswerOptionDTO> options) throws BusinessException {
        return updateMultipleChoiceQuestion(questionId, prompt, options, Versioned.ANY_VERSION);
    }

    boolean deleteMultipleChoiceQuestion(String questionId, boolean confirmed) throws BusinessException;

    void moveMultipleChoiceQuestion(String chapterId, String questionId, boolean up) throws BusinessException;
}

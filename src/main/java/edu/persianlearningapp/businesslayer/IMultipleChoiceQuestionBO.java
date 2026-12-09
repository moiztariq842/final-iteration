package edu.persianlearningapp.businesslayer;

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

    MultipleChoiceQuestionDTO updateMultipleChoiceQuestion(String questionId, String prompt,
                                                        List<AnswerOptionDTO> options) throws BusinessException;

    boolean deleteMultipleChoiceQuestion(String questionId, boolean confirmed) throws BusinessException;

    void moveMultipleChoiceQuestion(String chapterId, String questionId, boolean up) throws BusinessException;
}

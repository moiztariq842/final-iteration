package edu.persianlearningapp.businesslayer;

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

    PersianTypingQuestionDTO updatePersianTypingQuestion(String questionId, String prompt, String modelAnswer,
                                                         List<String> alternatives) throws BusinessException;

    boolean deletePersianTypingQuestion(String questionId, boolean confirmed) throws BusinessException;

    void movePersianTypingQuestion(String chapterId, String questionId, boolean up) throws BusinessException;
}

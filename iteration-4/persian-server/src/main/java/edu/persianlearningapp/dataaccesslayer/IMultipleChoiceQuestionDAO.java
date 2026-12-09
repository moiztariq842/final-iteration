package edu.persianlearningapp.dataaccesslayer;

import edu.persianlearningapp.dto.MultipleChoiceQuestionDTO;

import java.util.List;

/**
 * DAO interface for multiple-choice questions and their options (UC-05).
 * A question and its options are always saved or deleted together.
 */
public interface IMultipleChoiceQuestionDAO {

    void addMultipleChoiceQuestion(MultipleChoiceQuestionDTO question) throws DALException;

    /** Questions of the chapter in display order, each with its options in order. */
    List<MultipleChoiceQuestionDTO> getMultipleChoiceQuestionsByChapter(String chapterId) throws DALException;

    /** @return the question, or null when no multiple-choice question has this id */
    MultipleChoiceQuestionDTO getMultipleChoiceQuestionById(String questionId) throws DALException;

    /** Replaces the prompt and the whole option list.
     * Iteration 4: only when the row still has question.getVersion() (which then goes up by one). @return true when the question was found */
    boolean updateMultipleChoiceQuestion(MultipleChoiceQuestionDTO question) throws DALException;

    /** Deletes the question and its options (BR-12). @return true when the question was found */
    boolean deleteMultipleChoiceQuestion(String questionId) throws DALException;
}

package edu.persianlearningapp.dataaccesslayer;

import edu.persianlearningapp.dto.PersianTypingQuestionDTO;

import java.util.List;

/**
 * DAO interface for Persian-typing questions and their accepted answers (UC-09).
 * A question and its answers are always saved or deleted together (BR-05, NFR-RL-02).
 */
public interface IPersianTypingQuestionDAO {

    void addPersianTypingQuestion(PersianTypingQuestionDTO question) throws DALException;

    /** Questions of the chapter in display order, each with its accepted answers in order. */
    List<PersianTypingQuestionDTO> getPersianTypingQuestionsByChapter(String chapterId) throws DALException;

    /** @return the question, or null when no Persian-typing question has this id */
    PersianTypingQuestionDTO getPersianTypingQuestionById(String questionId) throws DALException;

    /** Replaces the prompt, model answer and alternatives.
     * Iteration 4: only when the row still has question.getVersion() (which then goes up by one). @return true when the question was found */
    boolean updatePersianTypingQuestion(PersianTypingQuestionDTO question) throws DALException;

    /** Deletes the question and its accepted answers (BR-05). @return true when the question was found */
    boolean deletePersianTypingQuestion(String questionId) throws DALException;
}

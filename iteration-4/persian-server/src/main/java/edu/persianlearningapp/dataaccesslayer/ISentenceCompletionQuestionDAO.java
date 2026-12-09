package edu.persianlearningapp.dataaccesslayer;

import edu.persianlearningapp.dto.SentenceCompletionQuestionDTO;

import java.util.List;

/**
 * DAO interface for sentence-completion questions and their accepted completions (UC-07).
 */
public interface ISentenceCompletionQuestionDAO {

    void addSentenceCompletionQuestion(SentenceCompletionQuestionDTO question) throws DALException;

    /** Questions of the chapter in display order, each with its alternatives in order. */
    List<SentenceCompletionQuestionDTO> getSentenceCompletionQuestionsByChapter(String chapterId) throws DALException;

    /** @return the question, or null when no sentence-completion question has this id */
    SentenceCompletionQuestionDTO getSentenceCompletionQuestionById(String questionId) throws DALException;

    /** Replaces the sentence, the model completion and all alternatives.
     * Iteration 4: only when the row still has question.getVersion() (which then goes up by one). @return true when found */
    boolean updateSentenceCompletionQuestion(SentenceCompletionQuestionDTO question) throws DALException;

    /** Deletes the question and all its accepted completions (BR-12). @return true when found */
    boolean deleteSentenceCompletionQuestion(String questionId) throws DALException;
}

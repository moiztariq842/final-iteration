package edu.persianlearningapp.dataaccesslayer;

import edu.persianlearningapp.dto.TranslationQuestionDTO;

import java.util.List;

/**
 * DAO interface for translation questions and their accepted translations (UC-08).
 */
public interface ITranslationQuestionDAO {

    void addTranslationQuestion(TranslationQuestionDTO question) throws DALException;

    /** Questions of the chapter in display order, each with its alternatives in order. */
    List<TranslationQuestionDTO> getTranslationQuestionsByChapter(String chapterId) throws DALException;

    /** @return the question, or null when no translation question has this id */
    TranslationQuestionDTO getTranslationQuestionById(String questionId) throws DALException;

    /** Replaces the source text, the model translation and all alternatives.
     * Iteration 4: only when the row still has question.getVersion() (which then goes up by one). @return true when found */
    boolean updateTranslationQuestion(TranslationQuestionDTO question) throws DALException;

    /** Deletes the question and all its accepted translations (BR-12). @return true when found */
    boolean deleteTranslationQuestion(String questionId) throws DALException;
}

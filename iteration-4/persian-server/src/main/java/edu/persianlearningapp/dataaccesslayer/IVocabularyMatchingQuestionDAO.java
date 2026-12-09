package edu.persianlearningapp.dataaccesslayer;

import edu.persianlearningapp.dto.VocabularyMatchingQuestionDTO;

import java.util.List;

/**
 * DAO interface for vocabulary-matching questions and their pairs (UC-06).
 */
public interface IVocabularyMatchingQuestionDAO {

    void addVocabularyMatchingQuestion(VocabularyMatchingQuestionDTO question) throws DALException;

    /** Questions of the chapter in display order, each with its pairs in order. */
    List<VocabularyMatchingQuestionDTO> getVocabularyMatchingQuestionsByChapter(String chapterId) throws DALException;

    /** @return the question, or null when no vocabulary-matching question has this id */
    VocabularyMatchingQuestionDTO getVocabularyMatchingQuestionById(String questionId) throws DALException;

    /** Replaces the prompt and the whole pair list.
     * Iteration 4: only when the row still has question.getVersion() (which then goes up by one). @return true when the question was found */
    boolean updateVocabularyMatchingQuestion(VocabularyMatchingQuestionDTO question) throws DALException;

    /** Deletes the question and its pairs (BR-12). @return true when the question was found */
    boolean deleteVocabularyMatchingQuestion(String questionId) throws DALException;
}

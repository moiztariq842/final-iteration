package edu.persianlearningapp.dataaccesslayer;

import edu.persianlearningapp.dto.QuestionDTO;

import java.util.List;

/**
 * DAO interface for the data shared by all questions (SRS 6.2): listing a chapter's
 * question sequence, saving a new order, and removing every question of a chapter.
 * The type-specific data is handled by the four question DAOs.
 */
public interface IQuestionDAO {

    /** Common data of all questions of the chapter (every type), sorted by display order. */
    List<QuestionDTO> getQuestionsByChapter(String chapterId) throws DALException;

    /** Saves the display order of each given question in one step (FR-EX-11, BR-04). */
    void updateQuestionOrders(List<QuestionDTO> questions) throws DALException;

    /** Deletes every question of the chapter together with its options, pairs and answers. */
    void deleteQuestionsByChapter(String chapterId) throws DALException;
}

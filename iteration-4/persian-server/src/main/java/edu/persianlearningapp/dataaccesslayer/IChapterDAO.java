package edu.persianlearningapp.dataaccesslayer;

import edu.persianlearningapp.dto.ChapterDTO;

import java.util.List;

/**
 * DAO interface for chapters (UC-01).
 * Only says WHAT can be stored or loaded; MySQLChapterDAO decides HOW.
 * Method names include the entity name (addChapter, getChapterById, ...) so that
 * IDALFacade can extend all DAO interfaces without name clashes.
 */
public interface IChapterDAO {

    void addChapter(ChapterDTO chapter) throws DALException;

    /** All chapters, oldest first. */
    List<ChapterDTO> getAllChapters() throws DALException;

    /** @return the chapter, or null when no chapter has this id */
    ChapterDTO getChapterById(String chapterId) throws DALException;

    /** Iteration 4: updates only when the row still has chapter.getVersion(), then adds 1 to it.
     * @return true when a chapter was updated; false when it is gone or another client saved it first */
    boolean updateChapter(ChapterDTO chapter) throws DALException;

    /** @return true when a chapter was deleted */
    boolean deleteChapter(String chapterId) throws DALException;
}

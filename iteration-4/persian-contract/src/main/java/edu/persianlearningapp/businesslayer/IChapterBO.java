package edu.persianlearningapp.businesslayer;

import edu.persianlearningapp.dto.Versioned;
import edu.persianlearningapp.dto.ChapterDTO;

import java.util.List;

/**
 * Business operations of UC-01: manage chapters.
 * Small interface (Interface Segregation Principle): implemented by ChapterBO and, through
 * IBusinessFacade, by BusinessFacade - like IChapterDAO / IDALFacade in the data layer.
 */
public interface IChapterBO {

    ChapterDTO createChapter(String title) throws BusinessException;

    List<ChapterDTO> getAllChapters() throws BusinessException;

    ChapterDTO getChapter(String chapterId) throws BusinessException;

    /** Iteration 4: saves only if the row still has expectedVersion; otherwise a CONFLICT BusinessException. */
    ChapterDTO renameChapter(String chapterId, String newTitle, int expectedVersion) throws BusinessException;

    /** The same change without the Iteration 4 version check (kept for the Iteration 1-3 callers and tests). */
    default ChapterDTO renameChapter(String chapterId, String newTitle) throws BusinessException {
        return renameChapter(chapterId, newTitle, Versioned.ANY_VERSION);
    }

    boolean deleteChapter(String chapterId, boolean confirmed) throws BusinessException;
}

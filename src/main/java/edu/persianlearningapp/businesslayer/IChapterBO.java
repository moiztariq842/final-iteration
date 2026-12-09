package edu.persianlearningapp.businesslayer;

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

    ChapterDTO renameChapter(String chapterId, String newTitle) throws BusinessException;

    boolean deleteChapter(String chapterId, boolean confirmed) throws BusinessException;
}

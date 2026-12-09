package edu.persianlearningapp.businesslayer;

import edu.persianlearningapp.dto.ChapterComponentDTO;

import java.util.List;

/**
 * Business operations of UC-03: manage instructional content.
 * Small interface (Interface Segregation Principle): implemented by ContentBO and, through
 * IBusinessFacade, by BusinessFacade.
 */
public interface IContentBO {

    List<ChapterComponentDTO> getComponentsForEditing(String chapterId) throws BusinessException;

    String getComponentContent(String componentId) throws BusinessException;

    void saveComponentContent(String componentId, String text) throws BusinessException;

    void removeComponentContent(String componentId) throws BusinessException;

    List<ChapterComponentDTO> getIncompleteComponents(String chapterId) throws BusinessException;

    boolean isChapterComplete(String chapterId) throws BusinessException;
}

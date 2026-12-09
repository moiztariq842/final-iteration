package edu.persianlearningapp.dataaccesslayer;

import edu.persianlearningapp.dto.ChapterComponentDTO;

import java.util.List;

/**
 * DAO interface for a chapter's structure: which components it uses and in what order (UC-02).
 */
public interface IComponentDAO {

    /** Components of one chapter sorted by position (1, 2, 3 ...). */
    List<ChapterComponentDTO> getComponentsByChapter(String chapterId) throws DALException;

    /** @return the component, or null when no component has this id */
    ChapterComponentDTO getComponentById(String componentId) throws DALException;

    /**
     * Makes the stored structure of the chapter equal to the given list:
     * components not in the list are removed, existing ones get their new position,
     * and new ones are inserted. Components are matched by id, so kept components
     * keep their id (and therefore their content).
     */
    void saveStructure(String chapterId, List<ChapterComponentDTO> components) throws DALException;

    void deleteComponentsByChapter(String chapterId) throws DALException;
}

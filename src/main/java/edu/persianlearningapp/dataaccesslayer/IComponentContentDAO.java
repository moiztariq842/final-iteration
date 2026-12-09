package edu.persianlearningapp.dataaccesslayer;

import edu.persianlearningapp.dto.ComponentContentDTO;

/**
 * DAO interface for the text inside chapter components (UC-03).
 */
public interface IComponentContentDAO {

    /** @return the content, or null when nothing has been written yet */
    ComponentContentDTO getContent(String componentId) throws DALException;

    /** Inserts the content, or replaces it if the component already has content. */
    void saveContent(ComponentContentDTO content) throws DALException;

    void deleteContent(String componentId) throws DALException;
}

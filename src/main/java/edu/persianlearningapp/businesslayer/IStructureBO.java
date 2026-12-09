package edu.persianlearningapp.businesslayer;

import edu.persianlearningapp.dto.ChapterComponentDTO;
import edu.persianlearningapp.dataaccesslayer.ComponentType;

import java.util.List;

/**
 * Business operations of UC-02: configure chapter structure.
 * Small interface (Interface Segregation Principle): implemented by StructureBO and, through
 * IBusinessFacade, by BusinessFacade.
 */
public interface IStructureBO {

    List<ComponentType> getSupportedComponents();

    List<ChapterComponentDTO> getChapterStructure(String chapterId) throws BusinessException;

    List<ChapterComponentDTO> saveChapterStructure(String chapterId, List<ComponentType> orderedTypes)
            throws BusinessException;

    List<ComponentType> moveComponentUp(List<ComponentType> order, ComponentType type);

    List<ComponentType> moveComponentDown(List<ComponentType> order, ComponentType type);
}

package edu.persianlearningapp.businesslayer;

import edu.persianlearningapp.dto.GlossaryEntryDTO;

import java.util.List;

/**
 * Business operations of UC-04: manage the chapter glossary.
 * Small interface (Interface Segregation Principle): implemented by GlossaryBO and, through
 * IBusinessFacade, by BusinessFacade.
 */
public interface IGlossaryBO {

    GlossaryEntryDTO addGlossaryEntry(String chapterId, String persianWord, String urduMeaning)
            throws BusinessException;

    List<GlossaryEntryDTO> getGlossaryEntries(String chapterId) throws BusinessException;

    GlossaryEntryDTO getGlossaryEntry(String entryId) throws BusinessException;

    GlossaryEntryDTO updateGlossaryEntry(String entryId, String persianWord, String urduMeaning)
            throws BusinessException;

    boolean deleteGlossaryEntry(String entryId, boolean confirmed) throws BusinessException;
}

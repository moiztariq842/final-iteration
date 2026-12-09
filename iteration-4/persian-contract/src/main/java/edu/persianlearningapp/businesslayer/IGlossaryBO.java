package edu.persianlearningapp.businesslayer;

import edu.persianlearningapp.dto.Versioned;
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

    /** Iteration 4: saves only if the row still has expectedVersion; otherwise a CONFLICT BusinessException. */
    GlossaryEntryDTO updateGlossaryEntry(String entryId, String persianWord, String urduMeaning, int expectedVersion) throws BusinessException;

    /** The same change without the Iteration 4 version check (kept for the Iteration 1-3 callers and tests). */
    default GlossaryEntryDTO updateGlossaryEntry(String entryId, String persianWord, String urduMeaning) throws BusinessException {
        return updateGlossaryEntry(entryId, persianWord, urduMeaning, Versioned.ANY_VERSION);
    }

    boolean deleteGlossaryEntry(String entryId, boolean confirmed) throws BusinessException;
}

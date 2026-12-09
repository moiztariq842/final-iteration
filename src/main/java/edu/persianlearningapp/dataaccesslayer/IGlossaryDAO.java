package edu.persianlearningapp.dataaccesslayer;

import edu.persianlearningapp.dto.GlossaryEntryDTO;

import java.util.List;

/**
 * DAO interface for glossary entries (UC-04).
 */
public interface IGlossaryDAO {

    void addGlossaryEntry(GlossaryEntryDTO entry) throws DALException;

    /** Entries of one chapter in the order they were added. */
    List<GlossaryEntryDTO> getGlossaryEntriesByChapter(String chapterId) throws DALException;

    /** @return the entry, or null when no entry has this id */
    GlossaryEntryDTO getGlossaryEntryById(String entryId) throws DALException;

    /** @return true when an entry was updated */
    boolean updateGlossaryEntry(GlossaryEntryDTO entry) throws DALException;

    /** @return true when an entry was deleted */
    boolean deleteGlossaryEntry(String entryId) throws DALException;

    void deleteGlossaryEntriesByChapter(String chapterId) throws DALException;
}

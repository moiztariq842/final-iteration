package edu.persianlearningapp.businesslayer;

import edu.persianlearningapp.dto.GlossaryEntryDTO;
import edu.persianlearningapp.dataaccesslayer.DALException;
import edu.persianlearningapp.dataaccesslayer.IDALFacade;

import java.util.List;
import java.util.UUID;

/**
 * Business Object for UC-04: Manage chapter glossary.
 *
 * Rules: both Persian word and Urdu meaning are required (BR-03), every entry belongs
 * to exactly one existing chapter (FR-GL-06), and deletion needs confirmation (BR-04).
 */
public class GlossaryBO implements IGlossaryBO {

    public static final int MAX_PERSIAN_WORD_LENGTH = 255;
    public static final int MAX_URDU_MEANING_LENGTH = 500;

    private final IDALFacade dal;

    public GlossaryBO(IDALFacade dal) {
        if (dal == null) {
            throw new IllegalArgumentException("DAL facade is required.");
        }
        this.dal = dal;
    }

    /** FR-GL-02: adds a Persian word with its Urdu meaning to a chapter. */
    @Override
    public GlossaryEntryDTO addGlossaryEntry(String chapterId, String persianWord, String urduMeaning)
            throws BusinessException {
        requireChapter(chapterId);
        validateWords(persianWord, urduMeaning);
        GlossaryEntryDTO entry = new GlossaryEntryDTO(UUID.randomUUID().toString(), chapterId,
                persianWord.trim(), urduMeaning.trim());
        try {
            dal.addGlossaryEntry(entry);
        } catch (DALException e) {
            throw BusinessException.databaseError("saving the glossary entry", e);
        }
        return entry;
    }

    /** FR-GL-03: all entries of one chapter. */
    @Override
    public List<GlossaryEntryDTO> getGlossaryEntries(String chapterId) throws BusinessException {
        requireChapter(chapterId);
        try {
            return dal.getGlossaryEntriesByChapter(chapterId);
        } catch (DALException e) {
            throw BusinessException.databaseError("loading the glossary", e);
        }
    }

    /** FR-GL-03: one entry. */
    @Override
    public GlossaryEntryDTO getGlossaryEntry(String entryId) throws BusinessException {
        if (entryId == null || entryId.trim().isEmpty()) {
            throw new BusinessException("entry",
                    "براہ کرم ایک اندراج منتخب کریں۔ (Please select a glossary entry.)");
        }
        GlossaryEntryDTO entry;
        try {
            entry = dal.getGlossaryEntryById(entryId);
        } catch (DALException e) {
            throw BusinessException.databaseError("loading the glossary entry", e);
        }
        if (entry == null) {
            throw new BusinessException("entry",
                    "یہ اندراج موجود نہیں ہے۔ ممکن ہے یہ حذف ہو چکا ہو۔\n"
                    + "(This glossary entry does not exist. It may have been deleted.)");
        }
        return entry;
    }

    /**
     * FR-GL-04: edits the word and meaning of an entry.
     * The entry stays in its own chapter (FR-GL-06). Validation runs first (BR-06).
     */
    @Override
    public GlossaryEntryDTO updateGlossaryEntry(String entryId, String persianWord, String urduMeaning, int expectedVersion)
            throws BusinessException {
        validateWords(persianWord, urduMeaning);
        GlossaryEntryDTO entry = getGlossaryEntry(entryId);
        OptimisticLock.checkLoadedVersion(entry, expectedVersion, "glossary entry");   // Iteration 4
        entry.setPersianWord(persianWord.trim());
        entry.setUrduMeaning(urduMeaning.trim());
        try {
            OptimisticLock.checkSaved(dal.updateGlossaryEntry(entry), "glossary entry");   // Iteration 4: WHERE version = ?
        } catch (DALException e) {
            throw BusinessException.databaseError("updating the glossary entry", e);
        }
        return entry;
    }

    /**
     * FR-GL-05, BR-04: deletes an entry only after confirmation.
     *
     * @return true if deleted, false if the administrator cancelled
     */
    @Override
    public boolean deleteGlossaryEntry(String entryId, boolean confirmed) throws BusinessException {
        if (!confirmed) {
            return false;
        }
        getGlossaryEntry(entryId); // throws if it does not exist
        try {
            return dal.deleteGlossaryEntry(entryId);
        } catch (DALException e) {
            throw BusinessException.databaseError("deleting the glossary entry", e);
        }
    }

    /** BR-03 with field-specific messages (NFR-US-06). */
    private void validateWords(String persianWord, String urduMeaning) throws BusinessException {
        if (persianWord == null || persianWord.trim().isEmpty()) {
            throw new BusinessException("persianWord",
                    "فارسی لفظ خالی نہیں ہو سکتا۔ براہ کرم فارسی لفظ درج کریں۔\n"
                    + "(Persian word must not be empty. Please enter the Persian word.)");
        }
        if (urduMeaning == null || urduMeaning.trim().isEmpty()) {
            throw new BusinessException("urduMeaning",
                    "اردو معنی خالی نہیں ہو سکتا۔ براہ کرم اردو معنی درج کریں۔\n"
                    + "(Urdu meaning must not be empty. Please enter the Urdu meaning.)");
        }
        if (persianWord.trim().length() > MAX_PERSIAN_WORD_LENGTH) {
            throw new BusinessException("persianWord",
                    "فارسی لفظ بہت لمبا ہے۔ (Persian word must be at most "
                    + MAX_PERSIAN_WORD_LENGTH + " characters.)");
        }
        if (urduMeaning.trim().length() > MAX_URDU_MEANING_LENGTH) {
            throw new BusinessException("urduMeaning",
                    "اردو معنی بہت لمبا ہے۔ (Urdu meaning must be at most "
                    + MAX_URDU_MEANING_LENGTH + " characters.)");
        }
    }

    private void requireChapter(String chapterId) throws BusinessException {
        if (chapterId == null || chapterId.trim().isEmpty()) {
            throw new BusinessException("chapter",
                    "براہ کرم پہلے ایک باب منتخب کریں۔ (Please select a chapter first.)");
        }
        try {
            if (dal.getChapterById(chapterId) == null) {
                throw new BusinessException("chapter",
                        "یہ باب موجود نہیں ہے۔ براہ کرم درست باب منتخب کریں۔\n"
                        + "(This chapter does not exist. Please select a valid chapter.)");
            }
        } catch (DALException e) {
            throw BusinessException.databaseError("checking the chapter", e);
        }
    }
}

package edu.persianlearningapp.businesslayer;

import edu.persianlearningapp.dto.ChapterDTO;
import edu.persianlearningapp.dto.ChapterComponentDTO;
import edu.persianlearningapp.dataaccesslayer.DALException;
import edu.persianlearningapp.dataaccesslayer.IDALFacade;

import java.util.List;
import java.util.UUID;

/**
 * Business Object for UC-01: Manage chapters and basic details.
 *
 * Holds the business rules (BR-01 title not blank, BR-04/BR-05 confirmed delete,
 * FR-CH-07 delete dependent data) and uses the DAL facade for storage.
 */
public class ChapterBO implements IChapterBO {

    public static final int MAX_TITLE_LENGTH = 200;

    private final IDALFacade dal;

    public ChapterBO(IDALFacade dal) {
        if (dal == null) {
            throw new IllegalArgumentException("DAL facade is required.");
        }
        this.dal = dal;
    }

    /** FR-CH-01, FR-CH-02: creates a chapter with a system-generated id. */
    @Override
    public ChapterDTO createChapter(String title) throws BusinessException {
        String cleanTitle = validateTitle(title);
        ChapterDTO chapter = new ChapterDTO(UUID.randomUUID().toString(), cleanTitle);
        try {
            dal.addChapter(chapter);
        } catch (DALException e) {
            throw BusinessException.databaseError("creating the chapter", e);
        }
        return chapter;
    }

    /** FR-CH-03: all chapters, oldest first. */
    @Override
    public List<ChapterDTO> getAllChapters() throws BusinessException {
        try {
            return dal.getAllChapters();
        } catch (DALException e) {
            throw BusinessException.databaseError("loading chapters", e);
        }
    }

    /** FR-CH-04: opens one chapter. */
    @Override
    public ChapterDTO getChapter(String chapterId) throws BusinessException {
        if (isBlank(chapterId)) {
            throw new BusinessException("chapter",
                    "براہ کرم پہلے ایک باب منتخب کریں۔ (Please select a chapter first.)");
        }
        ChapterDTO chapter;
        try {
            chapter = dal.getChapterById(chapterId);
        } catch (DALException e) {
            throw BusinessException.databaseError("loading the chapter", e);
        }
        if (chapter == null) {
            throw new BusinessException("chapter",
                    "یہ باب موجود نہیں ہے۔ (This chapter does not exist.)");
        }
        return chapter;
    }

    /**
     * FR-CH-05: renames a chapter.
     * The new title is validated BEFORE anything is saved, so a bad title never
     * replaces the old valid one (BR-06).
     */
    @Override
    public ChapterDTO renameChapter(String chapterId, String newTitle, int expectedVersion) throws BusinessException {
        String cleanTitle = validateTitle(newTitle);
        ChapterDTO chapter = getChapter(chapterId);
        OptimisticLock.checkLoadedVersion(chapter, expectedVersion, "chapter");   // Iteration 4
        chapter.setTitle(cleanTitle);
        try {
            OptimisticLock.checkSaved(dal.updateChapter(chapter), "chapter");   // Iteration 4: WHERE version = ?
        } catch (DALException e) {
            throw BusinessException.databaseError("renaming the chapter", e);
        }
        return chapter;
    }

    /**
     * FR-CH-06, FR-CH-07, BR-04: deletes a chapter together with its components,
     * their content, its glossary entries and (Iteration 2) its questions and
     * exercise configuration.
     *
     * @param confirmed the administrator's answer to the confirmation question
     * @return true if deleted, false if the administrator cancelled (nothing changes)
     */
    @Override
    public boolean deleteChapter(String chapterId, boolean confirmed) throws BusinessException {
        if (!confirmed) {
            return false;
        }
        getChapter(chapterId); // throws if the chapter does not exist
        try {
            // delete children first so no orphaned rows are left (NFR-RL-03)
            for (ChapterComponentDTO component : dal.getComponentsByChapter(chapterId)) {
                dal.deleteContent(component.getId());
            }
            dal.deleteComponentsByChapter(chapterId);
            dal.deleteGlossaryEntriesByChapter(chapterId);
            dal.deleteQuestionsByChapter(chapterId);       // Iteration 2: questions + options/pairs/answers
            dal.deleteExerciseTypesByChapter(chapterId);   // Iteration 2: exercise configuration
            dal.deleteChapter(chapterId);
        } catch (DALException e) {
            throw BusinessException.databaseError("deleting the chapter", e);
        }
        return true;
    }

    /** BR-01: title must not be blank (and must fit in the database column). */
    private String validateTitle(String title) throws BusinessException {
        if (isBlank(title)) {
            throw new BusinessException("title",
                    "باب کا عنوان خالی نہیں ہو سکتا۔ براہ کرم عنوان درج کریں۔\n"
                    + "(Chapter title must not be blank. Please enter a title.)");
        }
        String clean = title.trim();
        if (clean.length() > MAX_TITLE_LENGTH) {
            throw new BusinessException("title",
                    "باب کا عنوان " + MAX_TITLE_LENGTH + " حروف سے زیادہ نہیں ہو سکتا۔\n"
                    + "(Chapter title must be at most " + MAX_TITLE_LENGTH + " characters.)");
        }
        return clean;
    }

    private static boolean isBlank(String text) {
        return text == null || text.trim().isEmpty();
    }
}

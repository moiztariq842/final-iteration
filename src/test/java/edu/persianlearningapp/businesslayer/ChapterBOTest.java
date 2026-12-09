package edu.persianlearningapp.businesslayer;

import edu.persianlearningapp.dto.ChapterDTO;
import edu.persianlearningapp.dto.ChapterComponentDTO;
import edu.persianlearningapp.dto.ComponentContentDTO;
import edu.persianlearningapp.dataaccesslayer.ComponentType;
import edu.persianlearningapp.dataaccesslayer.ExerciseType;
import edu.persianlearningapp.dto.GlossaryEntryDTO;
import edu.persianlearningapp.dataaccesslayer.IDALFacade;
import edu.persianlearningapp.dto.QuestionDTO;
import edu.persianlearningapp.dataaccesslayer.StubDAOFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * UC-01 Manage chapters - unit tests (Member 1).
 * Uses stub DAOs through StubDAOFactory, so no database is needed.
 */
class ChapterBOTest {

    private StubDAOFactory stubs;
    private IDALFacade dal;
    private ChapterBO chapterBO;

    @BeforeEach
    void setUp() {
        stubs = new StubDAOFactory();
        dal = stubs.createDALFacade();
        chapterBO = new ChapterBO(dal);
    }

    // ---------- create (FR-CH-01, FR-CH-02) ----------

    @Test
    void createChapter_validTitle_isSavedWithGeneratedId() throws Exception {
        ChapterDTO chapter = chapterBO.createChapter("سلام و احوال‌پرسی");

        assertNotNull(chapter.getId());
        assertEquals("سلام و احوال‌پرسی", stubs.chapterDAO.rows.get(chapter.getId()).getTitle());
    }

    @Test
    void createChapter_twoChapters_getDifferentIds() throws Exception {
        ChapterDTO first = chapterBO.createChapter("Chapter 1");
        ChapterDTO second = chapterBO.createChapter("Chapter 2");

        assertNotEquals(first.getId(), second.getId());
    }

    @Test
    void createChapter_titleWithSpaces_isTrimmed() throws Exception {
        ChapterDTO chapter = chapterBO.createChapter("   خانواده   ");

        assertEquals("خانواده", chapter.getTitle());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "\t", "\n"})
    void createChapter_blankTitle_isRejectedAndNothingSaved(String blankTitle) {
        BusinessException e = assertThrows(BusinessException.class,
                () -> chapterBO.createChapter(blankTitle));

        assertEquals("title", e.getField());
        assertTrue(stubs.chapterDAO.rows.isEmpty());
    }

    @Test
    void createChapter_titleAtMaximumLength_isAccepted() throws Exception {
        String title = repeat('a', ChapterBO.MAX_TITLE_LENGTH);

        assertEquals(title, chapterBO.createChapter(title).getTitle());
    }

    @Test
    void createChapter_titleOneOverMaximum_isRejected() {
        String title = repeat('a', ChapterBO.MAX_TITLE_LENGTH + 1);

        BusinessException e = assertThrows(BusinessException.class, () -> chapterBO.createChapter(title));
        assertEquals("title", e.getField());
    }

    // ---------- list and view (FR-CH-03, FR-CH-04) ----------

    @Test
    void getAllChapters_returnsChaptersInCreationOrder() throws Exception {
        chapterBO.createChapter("اول");
        chapterBO.createChapter("دوم");

        List<ChapterDTO> all = chapterBO.getAllChapters();

        assertEquals(2, all.size());
        assertEquals("اول", all.get(0).getTitle());
        assertEquals("دوم", all.get(1).getTitle());
    }

    @Test
    void getChapter_existingId_returnsChapter() throws Exception {
        ChapterDTO created = chapterBO.createChapter("اعداد");

        assertEquals("اعداد", chapterBO.getChapter(created.getId()).getTitle());
    }

    @Test
    void getChapter_unknownId_isRejected() {
        BusinessException e = assertThrows(BusinessException.class, () -> chapterBO.getChapter("missing"));
        assertEquals("chapter", e.getField());
    }

    // ---------- rename (FR-CH-05, BR-06) ----------

    @Test
    void renameChapter_validTitle_updatesTitle() throws Exception {
        ChapterDTO chapter = chapterBO.createChapter("Old");

        chapterBO.renameChapter(chapter.getId(), "جدید");

        assertEquals("جدید", chapterBO.getChapter(chapter.getId()).getTitle());
    }

    @Test
    void renameChapter_blankTitle_keepsPreviousTitle() throws Exception {
        ChapterDTO chapter = chapterBO.createChapter("Valid title");

        assertThrows(BusinessException.class, () -> chapterBO.renameChapter(chapter.getId(), "  "));

        assertEquals("Valid title", chapterBO.getChapter(chapter.getId()).getTitle());
    }

    @Test
    void renameChapter_unknownChapter_isRejected() {
        assertThrows(BusinessException.class, () -> chapterBO.renameChapter("missing", "Title"));
    }

    // ---------- delete (FR-CH-06, FR-CH-07, BR-04) ----------

    @Test
    void deleteChapter_confirmed_removesChapter() throws Exception {
        ChapterDTO chapter = chapterBO.createChapter("To delete");

        assertTrue(chapterBO.deleteChapter(chapter.getId(), true));

        assertTrue(chapterBO.getAllChapters().isEmpty());
    }

    @Test
    void deleteChapter_cancelled_keepsChapter() throws Exception {
        ChapterDTO chapter = chapterBO.createChapter("Keep me");

        assertFalse(chapterBO.deleteChapter(chapter.getId(), false));

        assertEquals(1, chapterBO.getAllChapters().size());
    }

    @Test
    void deleteChapter_confirmed_alsoDeletesComponentsContentAndGlossary() throws Exception {
        ChapterDTO chapter = chapterBO.createChapter("With data");
        ChapterDTO other = chapterBO.createChapter("Other chapter");
        dal.saveStructure(chapter.getId(), Arrays.asList(
                new ChapterComponentDTO("c1", chapter.getId(), ComponentType.PERSIAN_DIALOGUE, 1)));
        dal.saveContent(new ComponentContentDTO("c1", "سلام"));
        dal.addGlossaryEntry(new GlossaryEntryDTO("g1", chapter.getId(), "سلام", "سلام / ہیلو"));
        dal.addGlossaryEntry(new GlossaryEntryDTO("g2", other.getId(), "کتاب", "کتاب"));

        chapterBO.deleteChapter(chapter.getId(), true);

        assertTrue(stubs.componentDAO.rows.isEmpty());
        assertTrue(stubs.contentDAO.rows.isEmpty());
        assertEquals(1, stubs.glossaryDAO.rows.size());           // only the other chapter's entry is left
        assertNotNull(stubs.glossaryDAO.rows.get("g2"));
    }

    @Test
    void deleteChapter_unknownChapter_isRejected() {
        assertThrows(BusinessException.class, () -> chapterBO.deleteChapter("missing", true));
    }

    @Test
    void deleteChapter_confirmed_alsoDeletesItsQuestionsAndExerciseTypes() throws Exception {
        ChapterDTO chapter = chapterBO.createChapter("With exercises");
        ChapterDTO other = chapterBO.createChapter("Other chapter");
        dal.saveExerciseTypes(chapter.getId(), Arrays.asList(ExerciseType.MULTIPLE_CHOICE));
        dal.saveExerciseTypes(other.getId(), Arrays.asList(ExerciseType.TRANSLATION));
        // questions put straight into the stub store (only the common question data is needed here)
        stubs.questionDAO.rows.put("q1", new QuestionDTO("q1", chapter.getId(), ExerciseType.MULTIPLE_CHOICE, 1, "p"));
        stubs.questionDAO.rows.put("q2", new QuestionDTO("q2", other.getId(), ExerciseType.TRANSLATION, 1, "p"));

        chapterBO.deleteChapter(chapter.getId(), true);

        assertFalse(stubs.questionDAO.rows.containsKey("q1"));
        assertTrue(stubs.questionDAO.rows.containsKey("q2"));                 // other chapter untouched
        assertTrue(dal.getExerciseTypesByChapter(chapter.getId()).isEmpty());
        assertEquals(1, dal.getExerciseTypesByChapter(other.getId()).size());
    }

    // ---------- storage failure ----------

    @Test
    void databaseFailure_isReportedAsBusinessException() {
        stubs.chapterDAO.failing = true;

        BusinessException e = assertThrows(BusinessException.class, () -> chapterBO.createChapter("Title"));
        assertEquals("database", e.getField());
    }

    private static String repeat(char ch, int times) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < times; i++) {
            sb.append(ch);
        }
        return sb.toString();
    }
}

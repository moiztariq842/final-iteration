package edu.persianlearningapp.businesslayer;

import edu.persianlearningapp.dto.ChapterDTO;
import edu.persianlearningapp.dto.GlossaryEntryDTO;
import edu.persianlearningapp.dataaccesslayer.DALFacade;
import edu.persianlearningapp.dataaccesslayer.StubDAOFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * UC-04 Manage chapter glossary - unit tests (Member 4).
 */
class GlossaryBOTest {

    private StubDAOFactory stubs;
    private GlossaryBO glossaryBO;
    private static final String CHAPTER = "ch-1";
    private static final String OTHER_CHAPTER = "ch-2";

    @BeforeEach
    void setUp() throws Exception {
        stubs = new StubDAOFactory();
        DALFacade dal = stubs.createDALFacade();
        glossaryBO = new GlossaryBO(dal);
        dal.addChapter(new ChapterDTO(CHAPTER, "Greetings"));
        dal.addChapter(new ChapterDTO(OTHER_CHAPTER, "Numbers"));
    }

    // ---------- add (FR-GL-02, BR-03) ----------

    @Test
    void addEntry_validWords_isSaved() throws Exception {
        GlossaryEntryDTO entry = glossaryBO.addGlossaryEntry(CHAPTER, "کتاب", "کتاب");

        assertEquals(1, stubs.glossaryDAO.rows.size());
        assertEquals(CHAPTER, stubs.glossaryDAO.rows.get(entry.getId()).getChapterId());
    }

    @Test
    void addEntry_wordsWithSpaces_areTrimmed() throws Exception {
        GlossaryEntryDTO entry = glossaryBO.addGlossaryEntry(CHAPTER, "  خانه ", " گھر  ");

        assertEquals("خانه", entry.getPersianWord());
        assertEquals("گھر", entry.getUrduMeaning());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void addEntry_missingPersianWord_isRejected(String persian) {
        BusinessException e = assertThrows(BusinessException.class,
                () -> glossaryBO.addGlossaryEntry(CHAPTER, persian, "گھر"));

        assertEquals("persianWord", e.getField());
        assertTrue(stubs.glossaryDAO.rows.isEmpty());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void addEntry_missingUrduMeaning_isRejected(String urdu) {
        BusinessException e = assertThrows(BusinessException.class,
                () -> glossaryBO.addGlossaryEntry(CHAPTER, "خانه", urdu));

        assertEquals("urduMeaning", e.getField());
        assertTrue(stubs.glossaryDAO.rows.isEmpty());
    }

    @Test
    void addEntry_persianWordOverMaximumLength_isRejected() {
        StringBuilder longWord = new StringBuilder();
        for (int i = 0; i <= GlossaryBO.MAX_PERSIAN_WORD_LENGTH; i++) {
            longWord.append('ا');
        }
        assertThrows(BusinessException.class, () -> glossaryBO.addGlossaryEntry(CHAPTER, longWord.toString(), "معنی"));
    }

    @Test
    void addEntry_unknownChapter_isRejected() {
        BusinessException e = assertThrows(BusinessException.class,
                () -> glossaryBO.addGlossaryEntry("missing", "خانه", "گھر"));
        assertEquals("chapter", e.getField());
    }

    // ---------- chapter association (FR-GL-01, FR-GL-03, FR-GL-06) ----------

    @Test
    void getEntries_returnsOnlyThatChaptersEntries() throws Exception {
        glossaryBO.addGlossaryEntry(CHAPTER, "سلام", "سلام");
        glossaryBO.addGlossaryEntry(CHAPTER, "خداحافظ", "خدا حافظ");
        glossaryBO.addGlossaryEntry(OTHER_CHAPTER, "یک", "ایک");

        List<GlossaryEntryDTO> entries = glossaryBO.getGlossaryEntries(CHAPTER);

        assertEquals(2, entries.size());
        assertEquals("سلام", entries.get(0).getPersianWord());
        assertEquals("خداحافظ", entries.get(1).getPersianWord());
    }

    // ---------- edit (FR-GL-04, BR-06) ----------

    @Test
    void updateEntry_validWords_areSavedAndChapterUnchanged() throws Exception {
        GlossaryEntryDTO entry = glossaryBO.addGlossaryEntry(CHAPTER, "آب", "پانی");

        glossaryBO.updateGlossaryEntry(entry.getId(), "آب سرد", "ٹھنڈا پانی");

        GlossaryEntryDTO saved = glossaryBO.getGlossaryEntry(entry.getId());
        assertEquals("آب سرد", saved.getPersianWord());
        assertEquals("ٹھنڈا پانی", saved.getUrduMeaning());
        assertEquals(CHAPTER, saved.getChapterId());
    }

    @Test
    void updateEntry_blankMeaning_isRejectedAndOldValuesKept() throws Exception {
        GlossaryEntryDTO entry = glossaryBO.addGlossaryEntry(CHAPTER, "آب", "پانی");

        assertThrows(BusinessException.class, () -> glossaryBO.updateGlossaryEntry(entry.getId(), "آب", " "));

        assertEquals("پانی", glossaryBO.getGlossaryEntry(entry.getId()).getUrduMeaning());
    }

    @Test
    void updateEntry_unknownEntry_isRejected() {
        BusinessException e = assertThrows(BusinessException.class,
                () -> glossaryBO.updateGlossaryEntry("missing", "آب", "پانی"));
        assertEquals("entry", e.getField());
    }

    // ---------- delete with confirmation (FR-GL-05, BR-04) ----------

    @Test
    void deleteEntry_confirmed_removesEntry() throws Exception {
        GlossaryEntryDTO entry = glossaryBO.addGlossaryEntry(CHAPTER, "نان", "روٹی");

        assertTrue(glossaryBO.deleteGlossaryEntry(entry.getId(), true));

        assertTrue(glossaryBO.getGlossaryEntries(CHAPTER).isEmpty());
    }

    @Test
    void deleteEntry_cancelled_keepsEntry() throws Exception {
        GlossaryEntryDTO entry = glossaryBO.addGlossaryEntry(CHAPTER, "نان", "روٹی");

        assertFalse(glossaryBO.deleteGlossaryEntry(entry.getId(), false));

        assertEquals(1, glossaryBO.getGlossaryEntries(CHAPTER).size());
    }

    @Test
    void deleteEntry_unknownEntry_isRejected() {
        assertThrows(BusinessException.class, () -> glossaryBO.deleteGlossaryEntry("missing", true));
    }
}

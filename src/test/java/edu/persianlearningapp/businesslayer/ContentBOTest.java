package edu.persianlearningapp.businesslayer;

import edu.persianlearningapp.dto.ChapterDTO;
import edu.persianlearningapp.dto.ChapterComponentDTO;
import edu.persianlearningapp.dataaccesslayer.ComponentType;
import edu.persianlearningapp.dataaccesslayer.IDALFacade;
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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * UC-03 Manage chapter instructional content - unit tests (Member 3).
 */
class ContentBOTest {

    private IDALFacade dal;
    private ContentBO contentBO;
    private static final String CHAPTER = "ch-1";
    private static final String DIALOGUE = "comp-dialogue";
    private static final String EXPLANATION = "comp-explanation";

    @BeforeEach
    void setUp() throws Exception {
        dal = new StubDAOFactory().createDALFacade();
        contentBO = new ContentBO(dal);
        dal.addChapter(new ChapterDTO(CHAPTER, "Greetings"));
        dal.saveStructure(CHAPTER, Arrays.asList(
                new ChapterComponentDTO(EXPLANATION, CHAPTER, ComponentType.URDU_EXPLANATION, 2),
                new ChapterComponentDTO(DIALOGUE, CHAPTER, ComponentType.PERSIAN_DIALOGUE, 1)));
    }

    @Test
    void getComponentsForEditing_returnsComponentsInConfiguredOrder() throws Exception {
        List<ChapterComponentDTO> components = contentBO.getComponentsForEditing(CHAPTER);

        assertEquals(DIALOGUE, components.get(0).getId());
        assertEquals(EXPLANATION, components.get(1).getId());
    }

    @Test
    void getComponentsForEditing_unknownChapter_isRejected() {
        assertThrows(BusinessException.class, () -> contentBO.getComponentsForEditing("missing"));
    }

    @Test
    void getContent_nothingSavedYet_returnsEmptyText() throws Exception {
        assertEquals("", contentBO.getComponentContent(DIALOGUE));
    }

    // ---------- Persian / Urdu text preservation (FR-CS-07) ----------

    @Test
    void saveContent_persianText_isPreservedExactly() throws Exception {
        // includes a zero-width non-joiner (U+200C), Persian digits and punctuation
        String persian = "می‌خواهم ۳ کتاب بخرم؛ «سلام»!";

        contentBO.saveComponentContent(DIALOGUE, persian);

        assertEquals(persian, contentBO.getComponentContent(DIALOGUE));
    }

    @Test
    void saveContent_mixedUrduWithNumbersAndNewLines_isNotTrimmedOrChanged() throws Exception {
        String urdu = "  یہ سبق 12 الفاظ پر مشتمل ہے۔\nدوسری سطر  ";

        contentBO.saveComponentContent(EXPLANATION, urdu);

        assertEquals(urdu, contentBO.getComponentContent(EXPLANATION));
    }

    // ---------- editing and removing (FR-CS-04) ----------

    @Test
    void saveContent_secondSave_replacesOldText() throws Exception {
        contentBO.saveComponentContent(DIALOGUE, "اول");
        contentBO.saveComponentContent(DIALOGUE, "دوم");

        assertEquals("دوم", contentBO.getComponentContent(DIALOGUE));
    }

    @Test
    void removeContent_clearsTheText() throws Exception {
        contentBO.saveComponentContent(DIALOGUE, "متن");

        contentBO.removeComponentContent(DIALOGUE);

        assertEquals("", contentBO.getComponentContent(DIALOGUE));
    }

    // ---------- validation keeps the last valid content (BR-06) ----------

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "\n\t"})
    void saveContent_emptyContent_isRejectedAndOldContentKept(String empty) throws Exception {
        contentBO.saveComponentContent(DIALOGUE, "متن معتبر");

        BusinessException e = assertThrows(BusinessException.class, () -> contentBO.saveComponentContent(DIALOGUE, empty));

        assertEquals("content", e.getField());
        assertEquals("متن معتبر", contentBO.getComponentContent(DIALOGUE));
    }

    @Test
    void saveContent_hiddenControlCharacter_isRejected() {
        assertThrows(BusinessException.class, () -> contentBO.saveComponentContent(DIALOGUE, "سلام\u0007"));
    }

    @Test
    void saveContent_unknownComponent_isRejected() {
        BusinessException e = assertThrows(BusinessException.class,
                () -> contentBO.saveComponentContent("missing", "text"));
        assertEquals("component", e.getField());
    }

    // ---------- component association ----------

    @Test
    void saveContent_onlyChangesTheSelectedComponent() throws Exception {
        contentBO.saveComponentContent(DIALOGUE, "مکالمه");
        contentBO.saveComponentContent(EXPLANATION, "وضاحت");

        assertEquals("مکالمه", contentBO.getComponentContent(DIALOGUE));
        assertEquals("وضاحت", contentBO.getComponentContent(EXPLANATION));
    }

    // ---------- completeness (BR-02) ----------

    @Test
    void isChapterComplete_someComponentsEmpty_isFalse() throws Exception {
        contentBO.saveComponentContent(DIALOGUE, "مکالمه");

        assertFalse(contentBO.isChapterComplete(CHAPTER));
        assertEquals(EXPLANATION, contentBO.getIncompleteComponents(CHAPTER).get(0).getId());
    }

    @Test
    void isChapterComplete_allComponentsFilled_isTrue() throws Exception {
        contentBO.saveComponentContent(DIALOGUE, "مکالمه");
        contentBO.saveComponentContent(EXPLANATION, "وضاحت");

        assertTrue(contentBO.isChapterComplete(CHAPTER));
    }

    @Test
    void isChapterComplete_noComponents_isFalse() throws Exception {
        dal.addChapter(new ChapterDTO("ch-empty", "Empty"));

        assertFalse(contentBO.isChapterComplete("ch-empty"));
    }
}

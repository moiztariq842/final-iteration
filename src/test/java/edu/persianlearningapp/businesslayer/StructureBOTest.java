package edu.persianlearningapp.businesslayer;

import edu.persianlearningapp.dto.ChapterDTO;
import edu.persianlearningapp.dto.ChapterComponentDTO;
import edu.persianlearningapp.dto.ComponentContentDTO;
import edu.persianlearningapp.dataaccesslayer.ComponentType;
import edu.persianlearningapp.dataaccesslayer.IDALFacade;
import edu.persianlearningapp.dataaccesslayer.StubDAOFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static edu.persianlearningapp.dataaccesslayer.ComponentType.EXAMPLES;
import static edu.persianlearningapp.dataaccesslayer.ComponentType.GLOSSARY;
import static edu.persianlearningapp.dataaccesslayer.ComponentType.GRAMMAR_NOTE;
import static edu.persianlearningapp.dataaccesslayer.ComponentType.LEARNING_OBJECTIVES;
import static edu.persianlearningapp.dataaccesslayer.ComponentType.PERSIAN_DIALOGUE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * UC-02 Configure chapter structure - unit tests (Member 2).
 */
class StructureBOTest {

    private StubDAOFactory stubs;
    private IDALFacade dal;
    private StructureBO structureBO;
    private String chapterId;

    @BeforeEach
    void setUp() throws Exception {
        stubs = new StubDAOFactory();
        dal = stubs.createDALFacade();
        structureBO = new StructureBO(dal);
        chapterId = "ch-1";
        dal.addChapter(new ChapterDTO(chapterId, "Test chapter"));
    }

    @Test
    void getSupportedComponents_returnsAllSevenTypes() {
        assertEquals(7, structureBO.getSupportedComponents().size());
    }

    @Test
    void getStructure_newChapter_isEmpty() throws Exception {
        assertTrue(structureBO.getChapterStructure(chapterId).isEmpty());
    }

    // ---------- selection and order (FR-CS-02, FR-CS-03, FR-CS-06) ----------

    @Test
    void saveStructure_selectedComponents_areSavedInChosenOrder() throws Exception {
        structureBO.saveChapterStructure(chapterId, Arrays.asList(GRAMMAR_NOTE, LEARNING_OBJECTIVES, EXAMPLES));

        List<ChapterComponentDTO> saved = structureBO.getChapterStructure(chapterId);
        assertEquals(Arrays.asList(GRAMMAR_NOTE, LEARNING_OBJECTIVES, EXAMPLES), typesOf(saved));
        assertEquals(1, saved.get(0).getPosition());
        assertEquals(3, saved.get(2).getPosition());
    }

    @Test
    void saveStructure_differentChapters_canHaveDifferentStructures() throws Exception {
        dal.addChapter(new ChapterDTO("ch-2", "Second"));

        structureBO.saveChapterStructure(chapterId, Arrays.asList(PERSIAN_DIALOGUE, GLOSSARY));
        structureBO.saveChapterStructure("ch-2", Arrays.asList(EXAMPLES));

        assertEquals(Arrays.asList(PERSIAN_DIALOGUE, GLOSSARY), typesOf(structureBO.getChapterStructure(chapterId)));
        assertEquals(Arrays.asList(EXAMPLES), typesOf(structureBO.getChapterStructure("ch-2")));
    }

    @Test
    void saveStructure_reorder_keepsComponentIdsAndTheirContent() throws Exception {
        List<ChapterComponentDTO> first = structureBO.saveChapterStructure(chapterId,
                Arrays.asList(PERSIAN_DIALOGUE, GRAMMAR_NOTE));
        String dialogueId = first.get(0).getId();
        dal.saveContent(new ComponentContentDTO(dialogueId, "سلام! حال شما چطور است؟"));

        structureBO.saveChapterStructure(chapterId, Arrays.asList(GRAMMAR_NOTE, PERSIAN_DIALOGUE));

        ChapterComponentDTO movedDialogue = structureBO.getChapterStructure(chapterId).get(1);
        assertEquals(dialogueId, movedDialogue.getId());
        assertEquals(2, movedDialogue.getPosition());
        assertEquals("سلام! حال شما چطور است؟", dal.getContent(dialogueId).getText());
    }

    @Test
    void saveStructure_removeComponent_removesItAndItsContent() throws Exception {
        List<ChapterComponentDTO> first = structureBO.saveChapterStructure(chapterId, Arrays.asList(EXAMPLES, GLOSSARY));
        String examplesId = first.get(0).getId();
        dal.saveContent(new ComponentContentDTO(examplesId, "مثال"));

        structureBO.saveChapterStructure(chapterId, Arrays.asList(GLOSSARY));

        assertEquals(Arrays.asList(GLOSSARY), typesOf(structureBO.getChapterStructure(chapterId)));
        assertNull(dal.getContent(examplesId));
    }

    @Test
    void saveStructure_emptyList_clearsStructure() throws Exception {
        structureBO.saveChapterStructure(chapterId, Arrays.asList(EXAMPLES));

        structureBO.saveChapterStructure(chapterId, Collections.<ComponentType>emptyList());

        assertTrue(structureBO.getChapterStructure(chapterId).isEmpty());
    }

    // ---------- invalid configurations keep the last valid one (BR-06) ----------

    @Test
    void saveStructure_duplicateComponent_isRejectedAndLastValidStructureKept() throws Exception {
        structureBO.saveChapterStructure(chapterId, Arrays.asList(LEARNING_OBJECTIVES, EXAMPLES));

        BusinessException e = assertThrows(BusinessException.class,
                () -> structureBO.saveChapterStructure(chapterId, Arrays.asList(GLOSSARY, GLOSSARY)));

        assertEquals("structure", e.getField());
        assertEquals(Arrays.asList(LEARNING_OBJECTIVES, EXAMPLES), typesOf(structureBO.getChapterStructure(chapterId)));
    }

    @Test
    void saveStructure_nullComponentInList_isRejected() {
        assertThrows(BusinessException.class,
                () -> structureBO.saveChapterStructure(chapterId, Arrays.asList(EXAMPLES, null)));
    }

    @Test
    void saveStructure_nullList_isRejected() {
        assertThrows(BusinessException.class, () -> structureBO.saveChapterStructure(chapterId, null));
    }

    @Test
    void saveStructure_unknownChapter_isRejected() {
        BusinessException e = assertThrows(BusinessException.class,
                () -> structureBO.saveChapterStructure("missing", Arrays.asList(EXAMPLES)));
        assertEquals("chapter", e.getField());
    }

    @Test
    void saveStructure_blankChapterId_isRejected() {
        assertThrows(BusinessException.class, () -> structureBO.saveChapterStructure(" ", Arrays.asList(EXAMPLES)));
    }

    // ---------- ordering helpers (NFR-MT-02) ----------

    @Test
    void moveUp_middleComponent_swapsWithPrevious() {
        List<ComponentType> order = Arrays.asList(EXAMPLES, GLOSSARY, GRAMMAR_NOTE);

        assertEquals(Arrays.asList(GLOSSARY, EXAMPLES, GRAMMAR_NOTE), structureBO.moveComponentUp(order, GLOSSARY));
    }

    @Test
    void moveDown_middleComponent_swapsWithNext() {
        List<ComponentType> order = Arrays.asList(EXAMPLES, GLOSSARY, GRAMMAR_NOTE);

        assertEquals(Arrays.asList(EXAMPLES, GRAMMAR_NOTE, GLOSSARY), structureBO.moveComponentDown(order, GLOSSARY));
    }

    @Test
    void moveUp_firstComponent_staysFirst() {
        List<ComponentType> order = Arrays.asList(EXAMPLES, GLOSSARY);

        assertEquals(order, structureBO.moveComponentUp(order, EXAMPLES));
    }

    @Test
    void moveDown_lastComponent_staysLast() {
        List<ComponentType> order = Arrays.asList(EXAMPLES, GLOSSARY);

        assertEquals(order, structureBO.moveComponentDown(order, GLOSSARY));
    }

    @Test
    void move_doesNotChangeTheOriginalList() {
        List<ComponentType> order = new ArrayList<ComponentType>(Arrays.asList(EXAMPLES, GLOSSARY));

        structureBO.moveComponentDown(order, EXAMPLES);

        assertEquals(Arrays.asList(EXAMPLES, GLOSSARY), order);
    }

    private static List<ComponentType> typesOf(List<ChapterComponentDTO> components) {
        List<ComponentType> types = new ArrayList<ComponentType>();
        for (ChapterComponentDTO c : components) {
            types.add(c.getType());
        }
        return types;
    }
}

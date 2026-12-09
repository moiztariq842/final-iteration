package edu.persianlearningapp.businesslayer;

import edu.persianlearningapp.dataaccesslayer.ComponentType;
import edu.persianlearningapp.dataaccesslayer.ExerciseType;
import edu.persianlearningapp.dataaccesslayer.IDALFacade;
import edu.persianlearningapp.dataaccesslayer.StubDAOFactory;
import edu.persianlearningapp.dto.AnswerOptionDTO;
import edu.persianlearningapp.dto.ChapterComponentDTO;
import edu.persianlearningapp.dto.ChapterDTO;
import edu.persianlearningapp.dto.ChapterReadingDTO;
import edu.persianlearningapp.dto.ComponentContentDTO;
import edu.persianlearningapp.dto.GlossaryEntryDTO;
import edu.persianlearningapp.dto.MultipleChoiceQuestionDTO;
import edu.persianlearningapp.dto.ReadingSectionDTO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * UC-10 Browse, select and read a chapter - unit tests (Haroon Noor, 24F-3084).
 * Covers no chapters, configured component order, Persian and Urdu text preservation, glossary
 * access and chapter-to-exercise navigation data (SRS 14), and that nothing is changed (SRS 7.1).
 */
class LearnerChapterBOTest {

    private static final String CHAPTER = "ch-1";
    private static final String DIALOGUE = "— سلام! — سلام، حال شما چطور است؟";
    private static final String EXPLANATION = "یہ مکالمہ سلام کرنے کا طریقہ سکھاتا ہے۔";

    private StubDAOFactory stubs;
    private IDALFacade dal;
    private LearnerChapterBO learnerBO;

    @BeforeEach
    void setUp() {
        stubs = new StubDAOFactory();
        dal = stubs.createDALFacade();
        learnerBO = new LearnerChapterBO(dal);
    }

    private void addChapterWithContent() throws Exception {
        dal.addChapter(new ChapterDTO(CHAPTER, "سلام و احوال‌پرسی"));
        // the administrator put the explanation FIRST and the dialogue SECOND
        dal.saveStructure(CHAPTER, Arrays.asList(
                new ChapterComponentDTO("c-exp", CHAPTER, ComponentType.URDU_EXPLANATION, 1),
                new ChapterComponentDTO("c-dia", CHAPTER, ComponentType.PERSIAN_DIALOGUE, 2),
                new ChapterComponentDTO("c-glo", CHAPTER, ComponentType.GLOSSARY, 3)));
        dal.saveContent(new ComponentContentDTO("c-exp", EXPLANATION));
        dal.saveContent(new ComponentContentDTO("c-dia", DIALOGUE));
        dal.addGlossaryEntry(new GlossaryEntryDTO("g1", CHAPTER, "سلام", "السلام علیکم"));
        dal.addGlossaryEntry(new GlossaryEntryDTO("g2", CHAPTER, "خوب", "اچھا"));
    }

    @Test
    void noChapters_givesAnEmptyList() throws Exception {
        assertTrue(learnerBO.getAvailableChapters().isEmpty());                                 // FR-LC-07
    }

    @Test
    void availableChapters_areListed() throws Exception {
        dal.addChapter(new ChapterDTO("a", "First"));
        dal.addChapter(new ChapterDTO("b", "Second"));
        assertEquals(2, learnerBO.getAvailableChapters().size());                              // FR-LC-01
    }

    @Test
    void openChapter_showsSectionsInTheConfiguredOrder() throws Exception {
        addChapterWithContent();
        ChapterReadingDTO chapter = learnerBO.openChapter(CHAPTER);

        assertEquals(Arrays.asList(ComponentType.URDU_EXPLANATION, ComponentType.PERSIAN_DIALOGUE,
                ComponentType.GLOSSARY), types(chapter.getSections()));                         // FR-LC-03
    }

    @Test
    void openChapter_keepsPersianAndUrduTextExactly() throws Exception {
        addChapterWithContent();
        ChapterReadingDTO chapter = learnerBO.openChapter(CHAPTER);

        assertEquals("سلام و احوال‌پرسی", chapter.getTitle());
        assertEquals(EXPLANATION, chapter.getSections().get(0).getText());                     // FR-LC-04
        assertEquals(DIALOGUE, chapter.getSections().get(1).getText());
    }

    @Test
    void openChapter_includesTheChapterGlossary() throws Exception {
        addChapterWithContent();
        List<GlossaryEntryDTO> glossary = learnerBO.openChapter(CHAPTER).getGlossary();          // FR-LC-05
        assertEquals(2, glossary.size());
        assertEquals("سلام", glossary.get(0).getPersianWord());
        assertEquals("السلام علیکم", glossary.get(0).getUrduMeaning());
    }

    @Test
    void componentWithoutContent_isNotShownToTheLearner() throws Exception {
        addChapterWithContent();
        dal.saveStructure(CHAPTER, Arrays.asList(
                new ChapterComponentDTO("c-exp", CHAPTER, ComponentType.URDU_EXPLANATION, 1),
                new ChapterComponentDTO("c-new", CHAPTER, ComponentType.EXAMPLES, 2)));      // no content yet

        assertEquals(Collections.singletonList(ComponentType.URDU_EXPLANATION),
                types(learnerBO.openChapter(CHAPTER).getSections()));
    }

    @Test
    void chapterWithConfiguredQuestions_canStartTheExercise() throws Exception {
        addChapterWithContent();
        dal.saveExerciseTypes(CHAPTER, Collections.singletonList(ExerciseType.MULTIPLE_CHOICE));
        dal.addMultipleChoiceQuestion(new MultipleChoiceQuestionDTO("q1", CHAPTER, 1, "prompt",
                Arrays.asList(new AnswerOptionDTO("o1", "a", true), new AnswerOptionDTO("o2", "b", false))));

        ChapterReadingDTO chapter = learnerBO.openChapter(CHAPTER);
        assertTrue(chapter.hasExercise());                                                       // FR-LC-06
        assertEquals(1, chapter.getExerciseQuestionCount());
    }

    @Test
    void chapterWithoutQuestions_cannotStartTheExercise() throws Exception {
        addChapterWithContent();
        assertFalse(learnerBO.openChapter(CHAPTER).hasExercise());                              // BR-06
    }

    @Test
    void openChapter_unknownChapter_isRejected() {
        assertEquals("chapter", assertThrows(BusinessException.class,
                () -> learnerBO.openChapter("no-such")).getField());
    }

    @Test
    void openChapter_noChapterSelected_isRejected() {
        assertEquals("chapter", assertThrows(BusinessException.class, () -> learnerBO.openChapter(" ")).getField());
    }

    @Test
    void readingAChapter_changesNothing() throws Exception {
        addChapterWithContent();
        learnerBO.openChapter(CHAPTER);
        assertEquals(DIALOGUE, dal.getContent("c-dia").getText());                              // SRS 7.1
        assertEquals(2, dal.getGlossaryEntriesByChapter(CHAPTER).size());
        assertEquals(3, dal.getComponentsByChapter(CHAPTER).size());
    }

    private static List<ComponentType> types(List<ReadingSectionDTO> sections) {
        List<ComponentType> types = new ArrayList<ComponentType>();
        for (ReadingSectionDTO section : sections) {
            types.add(section.getType());
        }
        return types;
    }
}

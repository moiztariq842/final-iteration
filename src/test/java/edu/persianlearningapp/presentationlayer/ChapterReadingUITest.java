package edu.persianlearningapp.presentationlayer;

import edu.persianlearningapp.businesslayer.BusinessFacade;
import edu.persianlearningapp.businesslayer.IBusinessFacade;
import edu.persianlearningapp.dataaccesslayer.ComponentType;
import edu.persianlearningapp.dataaccesslayer.ExerciseType;
import edu.persianlearningapp.dataaccesslayer.StubDAOFactory;
import edu.persianlearningapp.dto.AnswerOptionDTO;
import edu.persianlearningapp.dto.ChapterDTO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * UC-10 Browse, select and read a chapter - presentation layer tests (Haroon Noor, 24F-3084).
 * The real ChapterListUI and ChapterReaderUI over the real facade with stub DAOs; a recording
 * navigator shows where each screen sends the learner. No window is opened.
 */
class ChapterReadingUITest {

    private IBusinessFacade facade;
    private RecordingNavigator navigator;
    private ChapterListUI list;
    private ChapterReaderUI reader;

    @BeforeEach
    void setUp() {
        facade = new BusinessFacade(new StubDAOFactory().createDALFacade());
        navigator = new RecordingNavigator();
        list = new ChapterListUI(facade, navigator);
        reader = new ChapterReaderUI(facade, navigator);
    }

    private ChapterDTO chapterWithContent() throws Exception {
        ChapterDTO chapter = facade.createChapter("سلام و احوال‌پرسی");
        facade.saveChapterStructure(chapter.getId(),
                Arrays.asList(ComponentType.PERSIAN_DIALOGUE, ComponentType.URDU_EXPLANATION, ComponentType.GLOSSARY));
        facade.saveComponentContent(facade.getChapterStructure(chapter.getId()).get(0).getId(), "— سلام!");
        facade.saveComponentContent(facade.getChapterStructure(chapter.getId()).get(1).getId(), "سلام کرنے کا طریقہ");
        facade.addGlossaryEntry(chapter.getId(), "سلام", "السلام علیکم");
        return chapter;
    }

    @Test
    void noChapters_showsAnInformativeMessageInsteadOfAnEmptyList() {
        list.refresh();
        assertTrue(list.isShowingMessage());                                                    // FR-LC-07
        assertTrue(list.getMessageText().contains("No chapters are available"));
    }

    @Test
    void chapters_areListedAndOpenGoesToTheReader() throws Exception {
        ChapterDTO chapter = chapterWithContent();
        list.refresh();
        assertEquals(1, list.getShownChapters().size());                                        // FR-LC-01
        list.select(0);
        list.openSelected();                                                                     // FR-LC-02
        assertEquals("chapter", navigator.lastScreen);
        assertEquals(chapter.getId(), navigator.lastChapterId);
    }

    @Test
    void reader_showsTheSectionsInTheConfiguredOrder() throws Exception {
        ChapterDTO chapter = chapterWithContent();
        reader.open(chapter.getId());
        assertEquals(Arrays.asList(ComponentType.PERSIAN_DIALOGUE.getDisplayLabel(),
                ComponentType.URDU_EXPLANATION.getDisplayLabel(), ComponentType.GLOSSARY.getDisplayLabel()),
                reader.getShownSectionHeadings());                                               // FR-LC-03
    }

    @Test
    void reader_showsTheGlossary() throws Exception {
        reader.open(chapterWithContent().getId());
        assertEquals(1, reader.getGlossaryRowCount());                                          // FR-LC-05
    }

    @Test
    void chapterWithoutExercise_startButtonDisabledWithReason() throws Exception {
        reader.open(chapterWithContent().getId());
        assertFalse(reader.isStartExerciseEnabled());                                           // BR-06
        assertTrue(reader.getExerciseHint().contains("no exercise"));
    }

    @Test
    void chapterWithExercise_startGoesToTheExercise() throws Exception {
        ChapterDTO chapter = chapterWithContent();
        facade.saveChapterExerciseTypes(chapter.getId(), Collections.singletonList(ExerciseType.MULTIPLE_CHOICE));
        facade.addMultipleChoiceQuestion(chapter.getId(), "prompt",
                Arrays.asList(new AnswerOptionDTO(null, "a", true), new AnswerOptionDTO(null, "b", false)));

        reader.open(chapter.getId());
        assertTrue(reader.isStartExerciseEnabled());
        reader.startExercise();                                                                  // FR-LC-06
        assertEquals("exercise", navigator.lastScreen);
        assertEquals(chapter.getId(), navigator.lastChapterId);
    }

    @Test
    void deletedChapter_isExplainedInsteadOfABrokenView() {
        reader.open("no-such-chapter");
        assertNull(reader.getCurrentChapter());
        assertFalse(reader.isStartExerciseEnabled());
    }
}

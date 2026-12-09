package edu.persianlearningapp.presentationlayer;

import edu.persianlearningapp.businesslayer.BusinessFacade;
import edu.persianlearningapp.businesslayer.IBusinessFacade;
import edu.persianlearningapp.dto.ChapterDTO;
import edu.persianlearningapp.dataaccesslayer.ExerciseType;
import edu.persianlearningapp.dataaccesslayer.StubDAOFactory;
import edu.persianlearningapp.dto.TranslationQuestionDTO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static edu.persianlearningapp.presentationlayer.SwingTestHelper.labelText;
import static edu.persianlearningapp.presentationlayer.SwingTestHelper.listItems;
import static edu.persianlearningapp.presentationlayer.SwingTestHelper.questionButtonsDisabled;
import static edu.persianlearningapp.presentationlayer.SwingTestHelper.questionButtonsEnabled;
import static edu.persianlearningapp.presentationlayer.SwingTestHelper.useTypeBox;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * UC-08 Translation - presentation layer tests (Muhammad Ahmed, 24F-3080).
 * The real TranslationUI screen is built over the real business facade with stub DAOs.
 * No window or dialog is opened.
 */
class TranslationUITest {

    private IBusinessFacade facade;
    private ChapterDTO chapter;
    private TranslationUI screen;

    @BeforeEach
    void setUp() throws Exception {
        facade = new BusinessFacade(new StubDAOFactory().createDALFacade());
        chapter = facade.createChapter("درس اول");
        screen = new TranslationUI(facade, facade);
        facade.addObserver(screen);          // as MainFrame does
    }

    private void showChapterWithThisType() throws Exception {
        facade.saveChapterExerciseTypes(chapter.getId(), Collections.singletonList(ExerciseType.TRANSLATION));
        screen.loadChapter(chapter.getId(), chapter.getTitle());
    }

    private TranslationQuestionDTO addQuestion(String prompt) throws Exception {
        return facade.addTranslationQuestion(chapter.getId(), prompt, "سلام", "السلام علیکم",
                Arrays.asList("ہیلو"));
    }

    @Test
    void screenIsForTranslation() {
        assertEquals(ExerciseType.TRANSLATION, screen.getExerciseType());
        assertTrue(labelText(screen).contains("UC-08"));
    }

    @Test
    void noChapterSelected_everythingIsDisabled() {
        assertFalse(useTypeBox(screen).isEnabled());
        assertTrue(questionButtonsDisabled(screen));
        assertTrue(listItems(screen).isEmpty());
    }

    @Test
    void chapterNotUsingThisType_boxOffButtonsOffAndHintShown() {
        screen.loadChapter(chapter.getId(), chapter.getTitle());

        assertTrue(useTypeBox(screen).isEnabled());
        assertFalse(useTypeBox(screen).isSelected());
        assertTrue(questionButtonsDisabled(screen));
        assertTrue(labelText(screen).contains("Tick the box"));
        assertTrue(labelText(screen).contains("درس اول"));
    }

    @Test
    void tickingTheBox_savesTheTypeForTheChapter() throws Exception {
        screen.loadChapter(chapter.getId(), chapter.getTitle());

        useTypeBox(screen).doClick();                                 // FR-EX-02

        assertTrue(facade.getChapterExerciseTypes(chapter.getId()).contains(ExerciseType.TRANSLATION));
        assertTrue(questionButtonsEnabled(screen));
    }

    @Test
    void untickingTheBox_withNoQuestions_removesTheType() throws Exception {
        showChapterWithThisType();

        useTypeBox(screen).doClick();

        assertFalse(facade.getChapterExerciseTypes(chapter.getId()).contains(ExerciseType.TRANSLATION));
        assertTrue(questionButtonsDisabled(screen));
    }

    @Test
    void typeSavedSomewhereElse_screenUpdatesItself() throws Exception {
        screen.loadChapter(chapter.getId(), chapter.getTitle());

        facade.saveChapterExerciseTypes(chapter.getId(), Collections.singletonList(ExerciseType.TRANSLATION));

        assertTrue(useTypeBox(screen).isSelected());                  // Observer pattern
        assertTrue(questionButtonsEnabled(screen));
    }

    @Test
    void questionAdded_appearsInTheList() throws Exception {
        showChapterWithThisType();

        addQuestion("اردو میں ترجمہ کریں");

        List<Object> items = listItems(screen);                       // refreshed by update() (Observer)
        assertEquals(1, items.size());
        assertEquals("سلام", ((TranslationQuestionDTO) items.get(0)).getSourceText());
    }

    @Test
    void listShowsOnlyTheSelectedChaptersQuestions() throws Exception {
        showChapterWithThisType();
        addQuestion("in this chapter");
        ChapterDTO other = facade.createChapter("درس دوم");
        facade.saveChapterExerciseTypes(other.getId(), Collections.singletonList(ExerciseType.TRANSLATION));
        facade.addTranslationQuestion(other.getId(), "in the other chapter", "خانه", "گھر", null);

        assertEquals(1, listItems(screen).size());
    }

    @Test
    void movingAQuestion_changesTheListOrder() throws Exception {
        showChapterWithThisType();
        TranslationQuestionDTO first = addQuestion("first");
        TranslationQuestionDTO second = addQuestion("second");

        facade.moveTranslationQuestion(chapter.getId(), second.getId(), true);

        List<Object> items = listItems(screen);
        assertEquals(second.getId(), ((TranslationQuestionDTO) items.get(0)).getId());
        assertEquals(first.getId(), ((TranslationQuestionDTO) items.get(1)).getId());
    }

    @Test
    void questionDeleted_disappearsFromTheList() throws Exception {
        showChapterWithThisType();
        TranslationQuestionDTO question = addQuestion("prompt");

        facade.deleteTranslationQuestion(question.getId(), true);

        assertTrue(listItems(screen).isEmpty());
    }

    @Test
    void listLine_showsSourceTextModelTranslationAndAlternativeCount() throws Exception {
        showChapterWithThisType();
        String line = screen.describe(addQuestion("prompt"));

        assertTrue(line.contains("سلام"));
        assertTrue(line.contains("السلام علیکم"));
        assertTrue(line.contains("1"));
    }

    @Test
    void deleteConfirmation_namesEveryAcceptedTranslation() throws Exception {
        showChapterWithThisType();
        String dependent = screen.dependentData(addQuestion("prompt"));   // BR-13

        assertTrue(dependent.contains("السلام علیکم"));
        assertTrue(dependent.contains("ہیلو"));
    }
}

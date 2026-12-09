package edu.persianlearningapp.presentationlayer;

import edu.persianlearningapp.businesslayer.BusinessFacade;
import edu.persianlearningapp.businesslayer.IBusinessFacade;
import edu.persianlearningapp.dataaccesslayer.ExerciseType;
import edu.persianlearningapp.dataaccesslayer.StubDAOFactory;
import edu.persianlearningapp.dto.ChapterDTO;
import edu.persianlearningapp.dto.PersianTypingQuestionDTO;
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
 * UC-09 Persian typing - presentation layer tests (Muhammad Ahmed, 24F-3080).
 * The real PersianTypingUI screen is built over the real business facade with stub DAOs.
 * No window or dialog is opened.
 */
class PersianTypingUITest {

    private IBusinessFacade facade;
    private ChapterDTO chapter;
    private PersianTypingUI screen;

    @BeforeEach
    void setUp() throws Exception {
        facade = new BusinessFacade(new StubDAOFactory().createDALFacade());
        chapter = facade.createChapter("درس اول");
        screen = new PersianTypingUI(facade, facade);
        facade.addObserver(screen);          // as MainFrame does
    }

    private void showChapterWithThisType() throws Exception {
        facade.saveChapterExerciseTypes(chapter.getId(), Collections.singletonList(ExerciseType.PERSIAN_TYPING));
        screen.loadChapter(chapter.getId(), chapter.getTitle());
    }

    private PersianTypingQuestionDTO addQuestion(String prompt) throws Exception {
        return facade.addPersianTypingQuestion(chapter.getId(), prompt, "کتاب", Arrays.asList("کتاب‌ها"));
    }

    @Test
    void screenIsForPersianTyping() {
        assertEquals(ExerciseType.PERSIAN_TYPING, screen.getExerciseType());
        assertTrue(labelText(screen).contains("UC-09"));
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
    }

    @Test
    void tickingTheBox_savesTheTypeForTheChapter() throws Exception {
        screen.loadChapter(chapter.getId(), chapter.getTitle());
        useTypeBox(screen).doClick();
        assertTrue(facade.getChapterExerciseTypes(chapter.getId()).contains(ExerciseType.PERSIAN_TYPING));
        assertTrue(questionButtonsEnabled(screen));
    }

    @Test
    void untickingTheBox_withNoQuestions_removesTheType() throws Exception {
        showChapterWithThisType();
        useTypeBox(screen).doClick();
        assertFalse(facade.getChapterExerciseTypes(chapter.getId()).contains(ExerciseType.PERSIAN_TYPING));
    }

    @Test
    void typeSavedSomewhereElse_screenUpdatesItself() throws Exception {
        screen.loadChapter(chapter.getId(), chapter.getTitle());
        facade.saveChapterExerciseTypes(chapter.getId(), Collections.singletonList(ExerciseType.PERSIAN_TYPING));
        assertTrue(useTypeBox(screen).isSelected());                  // Observer pattern
    }

    @Test
    void questionAdded_appearsInTheList() throws Exception {
        showChapterWithThisType();
        addQuestion("«کتاب» لکھیں");
        List<Object> items = listItems(screen);
        assertEquals(1, items.size());
        assertEquals("کتاب", ((PersianTypingQuestionDTO) items.get(0)).getModelAnswer());
    }

    @Test
    void listShowsOnlyTheSelectedChaptersQuestions() throws Exception {
        showChapterWithThisType();
        addQuestion("in this chapter");
        ChapterDTO other = facade.createChapter("درس دوم");
        facade.saveChapterExerciseTypes(other.getId(), Collections.singletonList(ExerciseType.PERSIAN_TYPING));
        facade.addPersianTypingQuestion(other.getId(), "in the other chapter", "خانه", null);
        assertEquals(1, listItems(screen).size());
    }

    @Test
    void movingAQuestion_changesTheListOrder() throws Exception {
        showChapterWithThisType();
        PersianTypingQuestionDTO first = addQuestion("first");
        PersianTypingQuestionDTO second = addQuestion("second");
        facade.movePersianTypingQuestion(chapter.getId(), second.getId(), true);
        List<Object> items = listItems(screen);
        assertEquals(second.getId(), ((PersianTypingQuestionDTO) items.get(0)).getId());
        assertEquals(first.getId(), ((PersianTypingQuestionDTO) items.get(1)).getId());
    }

    @Test
    void questionDeleted_disappearsFromTheList() throws Exception {
        showChapterWithThisType();
        PersianTypingQuestionDTO question = addQuestion("prompt");
        facade.deletePersianTypingQuestion(question.getId(), true);
        assertTrue(listItems(screen).isEmpty());
    }

    @Test
    void listLine_showsPromptModelAnswerAndAlternativeCount() throws Exception {
        showChapterWithThisType();
        String line = screen.describe(addQuestion("«کتاب» لکھیں"));
        assertTrue(line.contains("«کتاب» لکھیں"));
        assertTrue(line.contains("کتاب"));
        assertTrue(line.contains("+1"));
    }

    @Test
    void deleteConfirmation_namesEveryAcceptedAnswer() throws Exception {
        showChapterWithThisType();
        String dependent = screen.dependentData(addQuestion("prompt"));    // BR-04
        assertTrue(dependent.contains("کتاب"));
        assertTrue(dependent.contains("کتاب‌ها"));
    }
}

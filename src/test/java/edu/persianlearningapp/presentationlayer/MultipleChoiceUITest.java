package edu.persianlearningapp.presentationlayer;

import edu.persianlearningapp.businesslayer.BusinessFacade;
import edu.persianlearningapp.businesslayer.IBusinessFacade;
import edu.persianlearningapp.dto.AnswerOptionDTO;
import edu.persianlearningapp.dto.ChapterDTO;
import edu.persianlearningapp.dataaccesslayer.ExerciseType;
import edu.persianlearningapp.dto.MultipleChoiceQuestionDTO;
import edu.persianlearningapp.dataaccesslayer.StubDAOFactory;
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
 * UC-05 Multiple choice - presentation layer tests (Moiz Tariq, 24F-3042).
 * The real MultipleChoiceUI screen is built over the real business facade with stub DAOs.
 * No window or dialog is opened.
 */
class MultipleChoiceUITest {

    private IBusinessFacade facade;
    private ChapterDTO chapter;
    private MultipleChoiceUI screen;

    @BeforeEach
    void setUp() throws Exception {
        facade = new BusinessFacade(new StubDAOFactory().createDALFacade());
        chapter = facade.createChapter("درس اول");
        screen = new MultipleChoiceUI(facade, facade);
        facade.addObserver(screen);          // as MainFrame does
    }

    private void showChapterWithThisType() throws Exception {
        facade.saveChapterExerciseTypes(chapter.getId(), Collections.singletonList(ExerciseType.MULTIPLE_CHOICE));
        screen.loadChapter(chapter.getId(), chapter.getTitle());
    }

    private MultipleChoiceQuestionDTO addQuestion(String prompt) throws Exception {
        return facade.addMultipleChoiceQuestion(chapter.getId(), prompt, Arrays.asList(
                new AnswerOptionDTO(null, "Hello", true), new AnswerOptionDTO(null, "Goodbye", false)));
    }

    @Test
    void screenIsForMultipleChoice() {
        assertEquals(ExerciseType.MULTIPLE_CHOICE, screen.getExerciseType());
        assertTrue(labelText(screen).contains("UC-05"));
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
        assertTrue(labelText(screen).contains("درس اول"));         // chapter title in the header
    }

    @Test
    void tickingTheBox_savesTheTypeForTheChapter() throws Exception {
        screen.loadChapter(chapter.getId(), chapter.getTitle());

        useTypeBox(screen).doClick();                                 // FR-EX-02

        assertTrue(facade.getChapterExerciseTypes(chapter.getId()).contains(ExerciseType.MULTIPLE_CHOICE));
        assertTrue(questionButtonsEnabled(screen));
    }

    @Test
    void untickingTheBox_withNoQuestions_removesTheType() throws Exception {
        showChapterWithThisType();

        useTypeBox(screen).doClick();

        assertFalse(facade.getChapterExerciseTypes(chapter.getId()).contains(ExerciseType.MULTIPLE_CHOICE));
        assertTrue(questionButtonsDisabled(screen));
    }

    @Test
    void typeSavedSomewhereElse_screenUpdatesItself() throws Exception {
        screen.loadChapter(chapter.getId(), chapter.getTitle());

        facade.saveChapterExerciseTypes(chapter.getId(), Collections.singletonList(ExerciseType.MULTIPLE_CHOICE));

        assertTrue(useTypeBox(screen).isSelected());                  // Observer pattern
        assertTrue(questionButtonsEnabled(screen));
    }

    @Test
    void questionAdded_appearsInTheList() throws Exception {
        showChapterWithThisType();

        addQuestion("سلام یعنی چه؟");

        List<Object> items = listItems(screen);                       // refreshed by update() (Observer)
        assertEquals(1, items.size());
        assertEquals("سلام یعنی چه؟", ((MultipleChoiceQuestionDTO) items.get(0)).getPrompt());
    }

    @Test
    void listShowsOnlyTheSelectedChaptersQuestions() throws Exception {
        showChapterWithThisType();
        addQuestion("in this chapter");
        ChapterDTO other = facade.createChapter("درس دوم");
        facade.saveChapterExerciseTypes(other.getId(), Collections.singletonList(ExerciseType.MULTIPLE_CHOICE));
        facade.addMultipleChoiceQuestion(other.getId(), "in the other chapter", Arrays.asList(
                new AnswerOptionDTO(null, "a", true), new AnswerOptionDTO(null, "b", false)));

        assertEquals(1, listItems(screen).size());
    }

    @Test
    void movingAQuestion_changesTheListOrder() throws Exception {
        showChapterWithThisType();
        MultipleChoiceQuestionDTO first = addQuestion("first");
        MultipleChoiceQuestionDTO second = addQuestion("second");

        facade.moveMultipleChoiceQuestion(chapter.getId(), second.getId(), true);

        List<Object> items = listItems(screen);
        assertEquals(second.getId(), ((MultipleChoiceQuestionDTO) items.get(0)).getId());
        assertEquals(first.getId(), ((MultipleChoiceQuestionDTO) items.get(1)).getId());
    }

    @Test
    void questionDeleted_disappearsFromTheList() throws Exception {
        showChapterWithThisType();
        MultipleChoiceQuestionDTO question = addQuestion("prompt");

        facade.deleteMultipleChoiceQuestion(question.getId(), true);

        assertTrue(listItems(screen).isEmpty());
    }

    @Test
    void listLine_showsPromptOptionCountAndCorrectAnswer() throws Exception {
        showChapterWithThisType();
        String line = screen.describe(addQuestion("سلام یعنی چه؟"));

        assertTrue(line.contains("سلام یعنی چه؟"));
        assertTrue(line.contains("2"));
        assertTrue(line.contains("Hello"));
    }

    @Test
    void deleteConfirmation_namesEveryOption() throws Exception {
        showChapterWithThisType();
        String dependent = screen.dependentData(addQuestion("prompt"));   // BR-13

        assertTrue(dependent.contains("Hello"));
        assertTrue(dependent.contains("Goodbye"));
    }
}

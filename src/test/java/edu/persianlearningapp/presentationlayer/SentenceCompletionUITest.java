package edu.persianlearningapp.presentationlayer;

import edu.persianlearningapp.businesslayer.BusinessFacade;
import edu.persianlearningapp.businesslayer.IBusinessFacade;
import edu.persianlearningapp.dto.ChapterDTO;
import edu.persianlearningapp.dataaccesslayer.ExerciseType;
import edu.persianlearningapp.dto.SentenceCompletionQuestionDTO;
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
 * UC-07 Sentence completion - presentation layer tests (Haroon Noor, 24F-3084).
 * The real SentenceCompletionUI screen is built over the real business facade with stub DAOs.
 * No window or dialog is opened.
 */
class SentenceCompletionUITest {

    private static final String SENTENCE = "من ___ هستم.";

    private IBusinessFacade facade;
    private ChapterDTO chapter;
    private SentenceCompletionUI screen;

    @BeforeEach
    void setUp() throws Exception {
        facade = new BusinessFacade(new StubDAOFactory().createDALFacade());
        chapter = facade.createChapter("درس اول");
        screen = new SentenceCompletionUI(facade, facade);
        facade.addObserver(screen);          // as MainFrame does
    }

    private void showChapterWithThisType() throws Exception {
        facade.saveChapterExerciseTypes(chapter.getId(),
                Collections.singletonList(ExerciseType.SENTENCE_COMPLETION));
        screen.loadChapter(chapter.getId(), chapter.getTitle());
    }

    private SentenceCompletionQuestionDTO addQuestion(String prompt) throws Exception {
        return facade.addSentenceCompletionQuestion(chapter.getId(), prompt, SENTENCE, "دانشجو",
                Arrays.asList("معلم"));
    }

    @Test
    void screenIsForSentenceCompletion() {
        assertEquals(ExerciseType.SENTENCE_COMPLETION, screen.getExerciseType());
        assertTrue(labelText(screen).contains("UC-07"));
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

        assertTrue(facade.getChapterExerciseTypes(chapter.getId()).contains(ExerciseType.SENTENCE_COMPLETION));
        assertTrue(questionButtonsEnabled(screen));
    }

    @Test
    void untickingTheBox_withNoQuestions_removesTheType() throws Exception {
        showChapterWithThisType();

        useTypeBox(screen).doClick();

        assertFalse(facade.getChapterExerciseTypes(chapter.getId()).contains(ExerciseType.SENTENCE_COMPLETION));
        assertTrue(questionButtonsDisabled(screen));
    }

    @Test
    void typeSavedSomewhereElse_screenUpdatesItself() throws Exception {
        screen.loadChapter(chapter.getId(), chapter.getTitle());

        facade.saveChapterExerciseTypes(chapter.getId(),
                Collections.singletonList(ExerciseType.SENTENCE_COMPLETION));

        assertTrue(useTypeBox(screen).isSelected());                  // Observer pattern
        assertTrue(questionButtonsEnabled(screen));
    }

    @Test
    void questionAdded_appearsInTheList() throws Exception {
        showChapterWithThisType();

        addQuestion("خالی جگہ پُر کریں");

        List<Object> items = listItems(screen);                       // refreshed by update() (Observer)
        assertEquals(1, items.size());
        assertEquals(SENTENCE, ((SentenceCompletionQuestionDTO) items.get(0)).getSentence());
    }

    @Test
    void listShowsOnlyTheSelectedChaptersQuestions() throws Exception {
        showChapterWithThisType();
        addQuestion("in this chapter");
        ChapterDTO other = facade.createChapter("درس دوم");
        facade.saveChapterExerciseTypes(other.getId(), Collections.singletonList(ExerciseType.SENTENCE_COMPLETION));
        facade.addSentenceCompletionQuestion(other.getId(), "in the other chapter", "او ___ است.", "خوب", null);

        assertEquals(1, listItems(screen).size());
    }

    @Test
    void movingAQuestion_changesTheListOrder() throws Exception {
        showChapterWithThisType();
        SentenceCompletionQuestionDTO first = addQuestion("first");
        SentenceCompletionQuestionDTO second = addQuestion("second");

        facade.moveSentenceCompletionQuestion(chapter.getId(), second.getId(), true);

        List<Object> items = listItems(screen);
        assertEquals(second.getId(), ((SentenceCompletionQuestionDTO) items.get(0)).getId());
        assertEquals(first.getId(), ((SentenceCompletionQuestionDTO) items.get(1)).getId());
    }

    @Test
    void questionDeleted_disappearsFromTheList() throws Exception {
        showChapterWithThisType();
        SentenceCompletionQuestionDTO question = addQuestion("prompt");

        facade.deleteSentenceCompletionQuestion(question.getId(), true);

        assertTrue(listItems(screen).isEmpty());
    }

    @Test
    void listLine_showsSentenceModelAnswerAndAlternativeCount() throws Exception {
        showChapterWithThisType();
        String line = screen.describe(addQuestion("prompt"));

        assertTrue(line.contains(SENTENCE));
        assertTrue(line.contains("دانشجو"));
        assertTrue(line.contains("1"));
    }

    @Test
    void deleteConfirmation_namesEveryAcceptedAnswer() throws Exception {
        showChapterWithThisType();
        String dependent = screen.dependentData(addQuestion("prompt"));   // BR-13

        assertTrue(dependent.contains("دانشجو"));
        assertTrue(dependent.contains("معلم"));
    }
}

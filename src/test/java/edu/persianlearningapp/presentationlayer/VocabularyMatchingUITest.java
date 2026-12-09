package edu.persianlearningapp.presentationlayer;

import edu.persianlearningapp.businesslayer.BusinessFacade;
import edu.persianlearningapp.businesslayer.IBusinessFacade;
import edu.persianlearningapp.dto.ChapterDTO;
import edu.persianlearningapp.dataaccesslayer.ExerciseType;
import edu.persianlearningapp.dto.MatchingPairDTO;
import edu.persianlearningapp.dataaccesslayer.StubDAOFactory;
import edu.persianlearningapp.dto.VocabularyMatchingQuestionDTO;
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
 * UC-06 Vocabulary matching - presentation layer tests (Wabil Rehman, 24F-3117).
 * The real VocabularyMatchingUI screen is built over the real business facade with stub DAOs.
 * No window or dialog is opened.
 */
class VocabularyMatchingUITest {

    private IBusinessFacade facade;
    private ChapterDTO chapter;
    private VocabularyMatchingUI screen;

    @BeforeEach
    void setUp() throws Exception {
        facade = new BusinessFacade(new StubDAOFactory().createDALFacade());
        chapter = facade.createChapter("درس اول");
        screen = new VocabularyMatchingUI(facade, facade);
        facade.addObserver(screen);          // as MainFrame does
    }

    private void showChapterWithThisType() throws Exception {
        facade.saveChapterExerciseTypes(chapter.getId(),
                Collections.singletonList(ExerciseType.VOCABULARY_MATCHING));
        screen.loadChapter(chapter.getId(), chapter.getTitle());
    }

    private VocabularyMatchingQuestionDTO addQuestion(String prompt) throws Exception {
        return facade.addVocabularyMatchingQuestion(chapter.getId(), prompt, Arrays.asList(
                new MatchingPairDTO(null, "سلام", "Hello"), new MatchingPairDTO(null, "کتاب", "Book")));
    }

    @Test
    void screenIsForVocabularyMatching() {
        assertEquals(ExerciseType.VOCABULARY_MATCHING, screen.getExerciseType());
        assertTrue(labelText(screen).contains("UC-06"));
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

        assertTrue(facade.getChapterExerciseTypes(chapter.getId()).contains(ExerciseType.VOCABULARY_MATCHING));
        assertTrue(questionButtonsEnabled(screen));
    }

    @Test
    void untickingTheBox_withNoQuestions_removesTheType() throws Exception {
        showChapterWithThisType();

        useTypeBox(screen).doClick();

        assertFalse(facade.getChapterExerciseTypes(chapter.getId()).contains(ExerciseType.VOCABULARY_MATCHING));
        assertTrue(questionButtonsDisabled(screen));
    }

    @Test
    void typeSavedSomewhereElse_screenUpdatesItself() throws Exception {
        screen.loadChapter(chapter.getId(), chapter.getTitle());

        facade.saveChapterExerciseTypes(chapter.getId(),
                Collections.singletonList(ExerciseType.VOCABULARY_MATCHING));

        assertTrue(useTypeBox(screen).isSelected());                  // Observer pattern
        assertTrue(questionButtonsEnabled(screen));
    }

    @Test
    void questionAdded_appearsInTheList() throws Exception {
        showChapterWithThisType();

        addQuestion("جوڑیاں ملائیں");

        List<Object> items = listItems(screen);                       // refreshed by update() (Observer)
        assertEquals(1, items.size());
        assertEquals("جوڑیاں ملائیں", ((VocabularyMatchingQuestionDTO) items.get(0)).getPrompt());
    }

    @Test
    void listShowsOnlyTheSelectedChaptersQuestions() throws Exception {
        showChapterWithThisType();
        addQuestion("in this chapter");
        ChapterDTO other = facade.createChapter("درس دوم");
        facade.saveChapterExerciseTypes(other.getId(), Collections.singletonList(ExerciseType.VOCABULARY_MATCHING));
        facade.addVocabularyMatchingQuestion(other.getId(), "in the other chapter", Arrays.asList(
                new MatchingPairDTO(null, "a", "1"), new MatchingPairDTO(null, "b", "2")));

        assertEquals(1, listItems(screen).size());
    }

    @Test
    void movingAQuestion_changesTheListOrder() throws Exception {
        showChapterWithThisType();
        VocabularyMatchingQuestionDTO first = addQuestion("first");
        VocabularyMatchingQuestionDTO second = addQuestion("second");

        facade.moveVocabularyMatchingQuestion(chapter.getId(), second.getId(), true);

        List<Object> items = listItems(screen);
        assertEquals(second.getId(), ((VocabularyMatchingQuestionDTO) items.get(0)).getId());
        assertEquals(first.getId(), ((VocabularyMatchingQuestionDTO) items.get(1)).getId());
    }

    @Test
    void questionDeleted_disappearsFromTheList() throws Exception {
        showChapterWithThisType();
        VocabularyMatchingQuestionDTO question = addQuestion("prompt");

        facade.deleteVocabularyMatchingQuestion(question.getId(), true);

        assertTrue(listItems(screen).isEmpty());
    }

    @Test
    void listLine_showsPromptAndPairCount() throws Exception {
        showChapterWithThisType();
        String line = screen.describe(addQuestion("جوڑیاں ملائیں"));

        assertTrue(line.contains("جوڑیاں ملائیں"));
        assertTrue(line.contains("2"));
    }

    @Test
    void deleteConfirmation_namesEveryPair() throws Exception {
        showChapterWithThisType();
        String dependent = screen.dependentData(addQuestion("prompt"));   // BR-13

        assertTrue(dependent.contains("سلام"));
        assertTrue(dependent.contains("Hello"));
        assertTrue(dependent.contains("کتاب"));
        assertTrue(dependent.contains("Book"));
    }
}

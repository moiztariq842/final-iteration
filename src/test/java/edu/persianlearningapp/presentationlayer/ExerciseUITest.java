package edu.persianlearningapp.presentationlayer;

import edu.persianlearningapp.businesslayer.AttemptStatus;
import edu.persianlearningapp.businesslayer.BusinessFacade;
import edu.persianlearningapp.businesslayer.IBusinessFacade;
import edu.persianlearningapp.dataaccesslayer.ExerciseType;
import edu.persianlearningapp.dataaccesslayer.StubDAOFactory;
import edu.persianlearningapp.dto.AnswerOptionDTO;
import edu.persianlearningapp.dto.ChapterDTO;
import edu.persianlearningapp.dto.MatchingPairDTO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.awt.Component;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * UC-11 Attempt a chapter exercise - presentation layer tests (Wabil Rehman, 24F-3117).
 * The real ExerciseUI over the real facade with stub DAOs. The confirmation dialogs are replaced by
 * a stub prompt and the navigator by a recording stub, so no window or dialog is opened.
 */
class ExerciseUITest {

    private IBusinessFacade facade;
    private ChapterDTO chapter;
    private RecordingNavigator navigator;
    private StubPrompt prompt;
    private ExerciseUI screen;

    /** Answers the confirmation dialogs automatically and remembers what it was asked. */
    private static final class StubPrompt implements SubmissionPrompt {
        boolean submit;
        boolean leave;
        List<Integer> askedAbout = new ArrayList<Integer>();

        @Override
        public boolean confirmSubmission(Component parent, List<Integer> unansweredNumbers) {
            askedAbout = unansweredNumbers;
            return submit;
        }

        @Override
        public boolean confirmLeave(Component parent) {
            return leave;
        }
    }

    @BeforeEach
    void setUp() throws Exception {
        facade = new BusinessFacade(new StubDAOFactory().createDALFacade());
        chapter = facade.createChapter("سلام و احوال‌پرسی");
        facade.saveChapterExerciseTypes(chapter.getId(), Arrays.asList(ExerciseType.MULTIPLE_CHOICE,
                ExerciseType.VOCABULARY_MATCHING, ExerciseType.SENTENCE_COMPLETION));
        facade.addMultipleChoiceQuestion(chapter.getId(), "«سلام» کا مطلب؟",
                Arrays.asList(new AnswerOptionDTO(null, "خدا حافظ", false), new AnswerOptionDTO(null, "السلام علیکم", true)));
        facade.addVocabularyMatchingQuestion(chapter.getId(), "جوڑیں",
                Arrays.asList(new MatchingPairDTO(null, "کتاب", "book"), new MatchingPairDTO(null, "قلم", "pen")));
        facade.addSentenceCompletionQuestion(chapter.getId(), "مکمل کریں", "من به ___ می‌روم", "مدرسه", null);
        navigator = new RecordingNavigator();
        prompt = new StubPrompt();
        screen = new ExerciseUI(facade, navigator, prompt);
        screen.start(chapter.getId());
    }

    @Test
    void start_showsTheFirstQuestionAndTheProgress() {
        assertEquals(3, screen.getQuestionCount());
        assertEquals(0, screen.getCurrentIndex());
        assertTrue(screen.currentEditor() instanceof ChoiceResponseEditor);                     // FR-EA-03
        assertTrue(screen.getSubtitleText().contains("Question 1 of 3"));                       // NFR-US-05
        assertTrue(screen.getSubtitleText().contains("Answered 0 of 3"));
    }

    @Test
    void eachQuestionType_getsItsOwnAnswerArea() {
        screen.next();
        assertTrue(screen.currentEditor() instanceof MatchingResponseEditor);                   // FR-EA-04
        screen.next();
        assertTrue(screen.currentEditor() instanceof TextResponseEditor);                       // FR-EA-05
    }

    @Test
    void movingAmongQuestions_keepsTheAnswers() throws Exception {
        ((ChoiceResponseEditor) screen.currentEditor()).choose("السلام علیکم");
        screen.next();
        ((MatchingResponseEditor) screen.currentEditor()).match("کتاب", "book");
        screen.next();
        screen.previous();
        screen.previous();                                                                       // back to question 1

        assertEquals(0, screen.getCurrentIndex());
        assertTrue(screen.currentEditor().getResponse().isAnswered());                          // FR-EA-06
        assertTrue(screen.getSubtitleText().contains("Answered 2 of 3"));
    }

    @Test
    void submitWithUnansweredQuestions_namesThem_andReturningKeepsTheAnswers() throws Exception {
        ((ChoiceResponseEditor) screen.currentEditor()).choose("السلام علیکم");
        prompt.submit = false;                                                                   // "Return to exercise"

        screen.submit();

        assertEquals(Arrays.asList(2, 3), prompt.askedAbout);                                    // FR-EA-09
        assertEquals(AttemptStatus.ANSWERING, facade.getAttemptStatus());                       // FR-EA-10
        assertEquals(1, screen.getCurrentIndex());                                               // first unanswered shown
        assertNull(navigator.lastScreen);
    }

    @Test
    void confirmedSubmission_goesToTheResult() throws Exception {
        ((ChoiceResponseEditor) screen.currentEditor()).choose("السلام علیکم");
        screen.next();
        ((MatchingResponseEditor) screen.currentEditor()).match("کتاب", "book");
        ((MatchingResponseEditor) screen.currentEditor()).match("قلم", "pen");
        screen.next();
        ((TextResponseEditor) screen.currentEditor()).type("مدرسه");
        prompt.submit = true;

        screen.submit();

        assertTrue(prompt.askedAbout.isEmpty());
        assertEquals("result", navigator.lastScreen);
        assertEquals(100.0, navigator.lastResult.getOverallScore(), 1e-9);
    }

    @Test
    void leavingTheExercise_afterConfirmation_goesBackToTheChapter() {
        prompt.leave = true;
        screen.leave();
        assertEquals("chapter", navigator.lastScreen);
        assertEquals(chapter.getId(), navigator.lastChapterId);
    }

    @Test
    void chapterWithoutExercise_explainsWhy() throws Exception {
        ChapterDTO empty = facade.createChapter("خالی");
        screen.start(empty.getId());
        assertEquals(0, screen.getQuestionCount());                                              // BR-06
        assertNull(screen.currentEditor());
    }
}

package edu.persianlearningapp.presentationlayer;

import edu.persianlearningapp.businesslayer.BusinessFacade;
import edu.persianlearningapp.dataaccesslayer.ExerciseType;
import edu.persianlearningapp.dataaccesslayer.StubDAOFactory;
import edu.persianlearningapp.dto.ExerciseResultDTO;
import edu.persianlearningapp.dto.QuestionResultDTO;
import edu.persianlearningapp.dto.ResultStatus;
import edu.persianlearningapp.dto.SimilarityType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;

import static edu.persianlearningapp.presentationlayer.SwingTestHelper.labelText;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * UC-12 View results and corrective feedback - presentation layer tests (Moiz Tariq, 24F-3042).
 * The real ResultUI over the real facade; a recording navigator checks the return navigation.
 * No window is opened.
 */
class ResultUITest {

    private RecordingNavigator navigator;
    private ResultUI screen;

    @BeforeEach
    void setUp() {
        navigator = new RecordingNavigator();
        screen = new ResultUI(new BusinessFacade(new StubDAOFactory().createDALFacade()), navigator);
    }

    private static ExerciseResultDTO result() {
        return new ExerciseResultDTO("ch-1", "سلام و احوال‌پرسی", 75.0, Arrays.asList(
                new QuestionResultDTO("q1", ExerciseType.MULTIPLE_CHOICE, 1, "«سلام» کا مطلب؟", "السلام علیکم",
                        "السلام علیکم", 100, ResultStatus.CORRECT, SimilarityType.NONE, null),
                new QuestionResultDTO("q2", ExerciseType.PERSIAN_TYPING, 2, "«کتاب» لکھیں", "کتب", "کتاب", 75,
                        ResultStatus.SIMILARITY, SimilarityType.LEVENSHTEIN, null),
                new QuestionResultDTO("q3", ExerciseType.TRANSLATION, 3, "ترجمہ کریں", null, "سلام", 0,
                        ResultStatus.UNANSWERED, SimilarityType.NONE, null)));
    }

    @Test
    void resultScreen_showsTheOverallScoreAndEveryQuestion() {
        screen.show(result());
        assertEquals("75%", screen.getFeedback().getOverallScoreText());                         // FR-RF-01
        assertEquals(3, screen.getFeedback().getRows().size());                                  // FR-RF-02
        String labels = labelText(screen);
        assertTrue(labels.contains("75%"));
        assertTrue(labels.contains("Similarity-based"));
        assertTrue(labels.contains("Not answered"));                                             // FR-RF-06
    }

    @Test
    void backToChapter_returnsToTheSameChapter() {
        screen.show(result());
        screen.backToChapter();                                                                  // FR-RF-07
        assertEquals("chapter", navigator.lastScreen);
        assertEquals("ch-1", navigator.lastChapterId);
    }

    @Test
    void tryAgain_startsTheSameExerciseAgain() {
        screen.show(result());
        screen.tryAgain();
        assertEquals("exercise", navigator.lastScreen);
        assertEquals("ch-1", navigator.lastChapterId);
    }

    @Test
    void noCompletedResult_isExplained_andBackGoesToTheChapterList() {
        screen.show(new ExerciseResultDTO("ch-1", "T", 0, Collections.<QuestionResultDTO>emptyList()));
        assertNull(screen.getFeedback());                                                        // BR-16
        screen.backToChapter();
        assertEquals("list", navigator.lastScreen);
    }
}

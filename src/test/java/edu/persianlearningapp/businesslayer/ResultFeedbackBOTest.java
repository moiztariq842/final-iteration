package edu.persianlearningapp.businesslayer;

import edu.persianlearningapp.dataaccesslayer.ExerciseType;
import edu.persianlearningapp.dto.ExerciseResultDTO;
import edu.persianlearningapp.dto.FeedbackItemDTO;
import edu.persianlearningapp.dto.FeedbackRowDTO;
import edu.persianlearningapp.dto.QuestionResultDTO;
import edu.persianlearningapp.dto.ResultFeedbackDTO;
import edu.persianlearningapp.dto.ResultStatus;
import edu.persianlearningapp.dto.SimilarityType;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * UC-12 View results and corrective feedback - unit tests (Moiz Tariq, 24F-3042).
 * Covers overall and question scores, learner and model answers, correctness states, similarity
 * labels and display rounding (SRS 14), all without the user interface (NFR-MT-04).
 */
class ResultFeedbackBOTest {

    private final ResultFeedbackBO feedbackBO = new ResultFeedbackBO(new ScoreFormatter());

    private static QuestionResultDTO result(int position, ExerciseType type, String learner, String model,
                                            double score, ResultStatus status, SimilarityType similarity) {
        return new QuestionResultDTO("q" + position, type, position, "prompt " + position, learner, model, score,
                status, similarity, null);
    }

    private ExerciseResultDTO sampleResult() {
        return new ExerciseResultDTO("ch-1", "سلام و احوال‌پرسی", 63.456, Arrays.asList(
                result(1, ExerciseType.MULTIPLE_CHOICE, "السلام علیکم", "السلام علیکم", 100, ResultStatus.CORRECT, SimilarityType.NONE),
                result(2, ExerciseType.MULTIPLE_CHOICE, "خدا حافظ", "السلام علیکم", 0, ResultStatus.INCORRECT, SimilarityType.NONE),
                result(3, ExerciseType.TRANSLATION, "من به مدرسه", "من به مدرسه می روم", 51.34, ResultStatus.SIMILARITY,
                        SimilarityType.BLEU),
                result(4, ExerciseType.PERSIAN_TYPING, null, "کتاب", 0, ResultStatus.UNANSWERED, SimilarityType.NONE)));
    }

    @Test
    void overallScore_isShownWithTheOneDisplayRoundingRule() throws Exception {
        ResultFeedbackDTO feedback = feedbackBO.buildFeedback(sampleResult());
        assertEquals("63.5%", feedback.getOverallScoreText());                                  // FR-RF-01, SRS 6.3
        assertEquals(63.456, feedback.getOverallScore(), 1e-9);                                  // unrounded kept
    }

    @Test
    void everyQuestion_getsItsScoreLearnerAnswerAndModelAnswer() throws Exception {
        ResultFeedbackDTO feedback = feedbackBO.buildFeedback(sampleResult());
        assertEquals(4, feedback.getRows().size());                                              // FR-RF-02
        FeedbackRowDTO wrong = feedback.getRows().get(1);
        assertEquals("0%", wrong.getScoreText());
        assertEquals("خدا حافظ", wrong.getLearnerAnswerText());                                  // FR-RF-03
        assertEquals("السلام علیکم", wrong.getModelAnswerText());
    }

    @Test
    void objectiveQuestions_areMarkedCorrectOrIncorrect() throws Exception {
        ResultFeedbackDTO feedback = feedbackBO.buildFeedback(sampleResult());
        assertEquals(ResultStatus.CORRECT, feedback.getRows().get(0).getStatus());              // FR-RF-04
        assertTrue(feedback.getRows().get(0).getStatusLabel().contains("Correct"));
        assertEquals(ResultStatus.INCORRECT, feedback.getRows().get(1).getStatus());
        assertFalse(feedback.getRows().get(0).isSimilarityBased());
    }

    @Test
    void similarityQuestions_showTheMeasureUsed() throws Exception {
        FeedbackRowDTO translation = feedbackBO.buildFeedback(sampleResult()).getRows().get(2);
        assertTrue(translation.isSimilarityBased());                                             // FR-RF-05, BR-13
        assertTrue(translation.getSimilarityLabel().contains("BLEU"));
        assertEquals("51.3%", translation.getScoreText());
    }

    @Test
    void unansweredQuestions_areNotShownAsWrongAnswers() throws Exception {
        FeedbackRowDTO unanswered = feedbackBO.buildFeedback(sampleResult()).getRows().get(3);
        assertEquals(ResultStatus.UNANSWERED, unanswered.getStatus());                          // FR-RF-06
        assertTrue(unanswered.getLearnerAnswerText().contains("Not answered"));
        assertEquals("کتاب", unanswered.getModelAnswerText());
    }

    @Test
    void summary_countsEveryStatus() throws Exception {
        ResultFeedbackDTO feedback = feedbackBO.buildFeedback(sampleResult());
        assertEquals(1, feedback.getCorrectCount());
        assertEquals(1, feedback.getIncorrectCount());
        assertEquals(1, feedback.getSimilarityCount());
        assertEquals(1, feedback.getUnansweredCount());
        assertEquals(0, feedback.getPartlyCorrectCount());
    }

    @Test
    void detailLines_ofMatchingQuestions_arePassedOn() throws Exception {
        QuestionResultDTO matching = new QuestionResultDTO("vm", ExerciseType.VOCABULARY_MATCHING, 1, "جوڑیں",
                "کتاب → book", "کتاب → book؛ قلم → pen", 50, ResultStatus.PARTLY_CORRECT, SimilarityType.NONE,
                Arrays.asList(new FeedbackItemDTO("کتاب → book", true), new FeedbackItemDTO("قلم → —", false)));
        ResultFeedbackDTO feedback = feedbackBO.buildFeedback(
                new ExerciseResultDTO("ch", "T", 50, Collections.singletonList(matching)));
        assertEquals(2, feedback.getRows().get(0).getDetails().size());
        assertEquals(1, feedback.getPartlyCorrectCount());
    }

    @Test
    void encouragingMessage_dependsOnTheScore() {
        assertTrue(feedbackBO.messageFor(95).contains("Excellent"));
        assertTrue(feedbackBO.messageFor(75).contains("Well done"));
        assertTrue(feedbackBO.messageFor(55).contains("Good effort"));
        assertTrue(feedbackBO.messageFor(10).contains("Keep practising"));
    }

    @Test
    void noResult_isRefused_soNothingPartialIsShown() {
        assertThrows(BusinessException.class, () -> feedbackBO.buildFeedback(null));            // BR-16
        assertThrows(BusinessException.class, () -> feedbackBO.buildFeedback(
                new ExerciseResultDTO("ch", "T", 0, Collections.<QuestionResultDTO>emptyList())));
    }
}

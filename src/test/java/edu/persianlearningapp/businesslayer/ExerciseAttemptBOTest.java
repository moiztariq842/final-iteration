package edu.persianlearningapp.businesslayer;

import edu.persianlearningapp.dataaccesslayer.ExerciseType;
import edu.persianlearningapp.dataaccesslayer.IDALFacade;
import edu.persianlearningapp.dataaccesslayer.StubDAOFactory;
import edu.persianlearningapp.dto.AnswerOptionDTO;
import edu.persianlearningapp.dto.ChapterDTO;
import edu.persianlearningapp.dto.ChoiceResponseDTO;
import edu.persianlearningapp.dto.ExerciseResultDTO;
import edu.persianlearningapp.dto.MatchingPairDTO;
import edu.persianlearningapp.dto.MatchingResponseDTO;
import edu.persianlearningapp.dto.MultipleChoiceQuestionDTO;
import edu.persianlearningapp.dto.QuestionDTO;
import edu.persianlearningapp.dto.QuestionResultDTO;
import edu.persianlearningapp.dto.ResultStatus;
import edu.persianlearningapp.dto.SentenceCompletionQuestionDTO;
import edu.persianlearningapp.dto.TextResponseDTO;
import edu.persianlearningapp.dto.TranslationQuestionDTO;
import edu.persianlearningapp.dto.VocabularyMatchingQuestionDTO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * UC-11 Attempt a chapter exercise - unit tests (Wabil Rehman, 24F-3117).
 * Covers the response forms, question order, moving among questions, response preservation,
 * submission confirmation, cancelled submission, unanswered warnings, confirmed unanswered
 * questions and evaluation failure (SRS 14), plus the attempt states (State pattern).
 */
class ExerciseAttemptBOTest {

    private static final String CHAPTER = "ch-1";

    private IDALFacade dal;
    private ExerciseAttemptBO attemptBO;

    @BeforeEach
    void setUp() throws Exception {
        dal = new StubDAOFactory().createDALFacade();
        attemptBO = new ExerciseAttemptBO(dal, ExerciseEvaluator.withStandardRules(new PersianTextNormalizer()));
        dal.addChapter(new ChapterDTO(CHAPTER, "سلام و احوال‌پرسی"));
        dal.saveExerciseTypes(CHAPTER, Arrays.asList(ExerciseType.MULTIPLE_CHOICE, ExerciseType.VOCABULARY_MATCHING,
                ExerciseType.SENTENCE_COMPLETION, ExerciseType.TRANSLATION));
        // saved order: translation, choice, matching, sentence
        dal.addTranslationQuestion(new TranslationQuestionDTO("tr", CHAPTER, 1, "ترجمہ کریں", "hello", "سلام", null));
        dal.addMultipleChoiceQuestion(new MultipleChoiceQuestionDTO("mc", CHAPTER, 2, "«سلام» کا مطلب؟",
                Arrays.asList(new AnswerOptionDTO("o1", "خدا حافظ", false), new AnswerOptionDTO("o2", "السلام علیکم", true))));
        dal.addVocabularyMatchingQuestion(new VocabularyMatchingQuestionDTO("vm", CHAPTER, 3, "جوڑیں",
                Arrays.asList(new MatchingPairDTO("p1", "کتاب", "book"), new MatchingPairDTO("p2", "قلم", "pen"))));
        dal.addSentenceCompletionQuestion(new SentenceCompletionQuestionDTO("sc", CHAPTER, 4, "مکمل کریں",
                "من به ___ می‌روم", "مدرسه", null));
    }

    private void answerAll() throws Exception {
        attemptBO.saveResponse(new TextResponseDTO("tr", "سلام"));
        attemptBO.saveResponse(new ChoiceResponseDTO("mc", "o2"));
        attemptBO.saveResponse(new MatchingResponseDTO("vm", pairs("کتاب", "book", "قلم", "pen")));
        attemptBO.saveResponse(new TextResponseDTO("sc", "مدرسه"));
    }

    // ---------------- starting ----------------

    @Test
    void start_presentsTheConfiguredQuestionsInTheirSavedOrder() throws Exception {
        List<QuestionDTO> questions = attemptBO.startAttempt(CHAPTER);
        assertEquals(Arrays.asList("tr", "mc", "vm", "sc"), ids(questions));                     // FR-EA-02
        assertEquals(AttemptStatus.ANSWERING, attemptBO.getAttemptStatus());
        assertEquals("سلام و احوال‌پرسی", attemptBO.getAttemptChapterTitle());
    }

    @Test
    void start_onlyIncludesConfiguredTypes() throws Exception {
        dal.saveExerciseTypes(CHAPTER, Collections.singletonList(ExerciseType.MULTIPLE_CHOICE));
        assertEquals(Collections.singletonList("mc"), ids(attemptBO.startAttempt(CHAPTER)));     // FR-EA-01
    }

    @Test
    void start_chapterWithoutQuestions_isRefused() throws Exception {
        dal.addChapter(new ChapterDTO("empty", "Empty"));
        assertEquals("exercise", assertThrows(BusinessException.class,
                () -> attemptBO.startAttempt("empty")).getField());                              // BR-06
    }

    @Test
    void start_unknownChapter_isRefused() {
        assertEquals("chapter", assertThrows(BusinessException.class,
                () -> attemptBO.startAttempt("no-such")).getField());
    }

    @Test
    void actionsWithoutAnAttempt_areRefused() {
        assertThrows(BusinessException.class, () -> attemptBO.saveResponse(new TextResponseDTO("tr", "x")));
    }

    // ---------------- answering and moving ----------------

    @Test
    void allFourResponseForms_areKept() throws Exception {
        attemptBO.startAttempt(CHAPTER);
        answerAll();
        assertEquals("o2", ((ChoiceResponseDTO) attemptBO.getResponse("mc")).getSelectedOptionId());     // FR-EA-03
        assertEquals("pen", ((MatchingResponseDTO) attemptBO.getResponse("vm")).getChosenPairs().get("قلم")); // FR-EA-04
        assertEquals("مدرسه", ((TextResponseDTO) attemptBO.getResponse("sc")).getText());          // FR-EA-05
    }

    @Test
    void movingAmongQuestions_keepsEveryResponse() throws Exception {
        attemptBO.startAttempt(CHAPTER);
        attemptBO.saveResponse(new TextResponseDTO("tr", "سلام"));
        attemptBO.moveToQuestion(3);
        attemptBO.moveToQuestion(0);
        assertEquals(0, attemptBO.getCurrentQuestionIndex());
        assertEquals("سلام", ((TextResponseDTO) attemptBO.getResponse("tr")).getText());          // FR-EA-06
    }

    @Test
    void movingOutsideTheQuestions_isRefused() throws Exception {
        attemptBO.startAttempt(CHAPTER);
        assertThrows(BusinessException.class, () -> attemptBO.moveToQuestion(4));
    }

    @Test
    void responseToAQuestionOfAnotherChapter_isRefused() throws Exception {
        attemptBO.startAttempt(CHAPTER);
        assertEquals("question", assertThrows(BusinessException.class,
                () -> attemptBO.saveResponse(new TextResponseDTO("other-question", "x"))).getField());   // BR-07
    }

    // ---------------- submission ----------------

    @Test
    void requestSubmission_namesTheUnansweredQuestions_andWaitsForConfirmation() throws Exception {
        attemptBO.startAttempt(CHAPTER);
        attemptBO.saveResponse(new TextResponseDTO("tr", "سلام"));
        attemptBO.saveResponse(new TextResponseDTO("sc", "  "));            // blank counts as unanswered

        assertEquals(Arrays.asList("mc", "vm", "sc"), ids(attemptBO.requestSubmission()));       // FR-EA-09
        assertEquals(AttemptStatus.CONFIRMING_SUBMISSION, attemptBO.getAttemptStatus());        // FR-EA-08
    }

    @Test
    void cancelledSubmission_returnsToTheExercise_withAllResponsesKept() throws Exception {
        attemptBO.startAttempt(CHAPTER);
        answerAll();
        attemptBO.requestSubmission();
        attemptBO.cancelSubmission();                                                            // FR-EA-10

        assertEquals(AttemptStatus.ANSWERING, attemptBO.getAttemptStatus());
        assertEquals("o2", ((ChoiceResponseDTO) attemptBO.getResponse("mc")).getSelectedOptionId());  // BR-14
        attemptBO.saveResponse(new ChoiceResponseDTO("mc", "o1"));                               // answering again
    }

    @Test
    void responsesCannotChangeWhileTheSubmissionIsBeingConfirmed() throws Exception {
        attemptBO.startAttempt(CHAPTER);
        attemptBO.requestSubmission();
        assertThrows(BusinessException.class, () -> attemptBO.saveResponse(new ChoiceResponseDTO("mc", "o1")));
    }

    @Test
    void confirmWithoutPressingSubmit_isRefused() throws Exception {
        attemptBO.startAttempt(CHAPTER);
        assertThrows(BusinessException.class, () -> attemptBO.confirmSubmission());               // FR-EA-08
    }

    @Test
    void confirmedSubmission_allCorrect_scores100() throws Exception {
        attemptBO.startAttempt(CHAPTER);
        answerAll();
        attemptBO.requestSubmission();
        ExerciseResultDTO result = attemptBO.confirmSubmission();

        assertEquals(100.0, result.getOverallScore(), 1e-9);
        assertEquals(AttemptStatus.SUBMITTED, attemptBO.getAttemptStatus());
        assertEquals(CHAPTER, result.getChapterId());
    }

    @Test
    void confirmedWithUnansweredQuestions_eachUnansweredScoresZero() throws Exception {
        attemptBO.startAttempt(CHAPTER);
        attemptBO.saveResponse(new ChoiceResponseDTO("mc", "o2"));                               // only one answered
        attemptBO.requestSubmission();
        ExerciseResultDTO result = attemptBO.confirmSubmission();

        assertEquals(25.0, result.getOverallScore(), 1e-9);                                     // (0 + 100 + 0 + 0) / 4
        int unanswered = 0;
        for (QuestionResultDTO question : result.getQuestionResults()) {
            if (question.getStatus() == ResultStatus.UNANSWERED) {
                unanswered++;
                assertEquals(0.0, question.getScore(), 1e-9);                                   // FR-EA-11, BR-09
            }
        }
        assertEquals(3, unanswered);
    }

    @Test
    void afterSubmission_nothingCanChange_andTheSameResultIsKept() throws Exception {
        attemptBO.startAttempt(CHAPTER);
        answerAll();
        attemptBO.requestSubmission();
        ExerciseResultDTO result = attemptBO.confirmSubmission();

        assertThrows(BusinessException.class, () -> attemptBO.saveResponse(new ChoiceResponseDTO("mc", "o1")));  // BR-15
        assertThrows(BusinessException.class, () -> attemptBO.requestSubmission());
        assertSame(result, attemptBO.confirmSubmission());                                       // not evaluated twice
    }

    @Test
    void evaluationFailure_showsNoResult_andKeepsTheResponses() throws Exception {
        ExerciseAttemptBO failing = new ExerciseAttemptBO(dal, new ExerciseEvaluator(
                Collections.<QuestionEvaluator>singletonList(new MultipleChoiceEvaluator()), new OverallScoreCalculator()));
        failing.startAttempt(CHAPTER);
        failing.saveResponse(new TextResponseDTO("tr", "سلام"));
        failing.requestSubmission();

        assertEquals("evaluation", assertThrows(BusinessException.class, () -> failing.confirmSubmission()).getField());
        assertEquals(AttemptStatus.ANSWERING, failing.getAttemptStatus());                      // BR-16
        assertEquals("سلام", ((TextResponseDTO) failing.getResponse("tr")).getText());
    }

    @Test
    void evaluation_doesNotChangeTheStoredQuestions() throws Exception {
        attemptBO.startAttempt(CHAPTER);
        answerAll();
        attemptBO.requestSubmission();
        attemptBO.confirmSubmission();
        assertEquals(4, dal.getQuestionsByChapter(CHAPTER).size());                              // BR-12
        assertEquals("مدرسه", dal.getSentenceCompletionQuestionById("sc").getModelCompletion());
    }

    @Test
    void newAttempt_startsAgainWithNoResponses() throws Exception {
        attemptBO.startAttempt(CHAPTER);
        answerAll();
        attemptBO.requestSubmission();
        attemptBO.confirmSubmission();

        attemptBO.startAttempt(CHAPTER);
        assertEquals(AttemptStatus.ANSWERING, attemptBO.getAttemptStatus());
        assertEquals(4, attemptBO.getUnansweredQuestions().size());
    }

    // ---------------- helpers ----------------

    private static java.util.Map<String, String> pairs(String... leftRight) {
        java.util.Map<String, String> map = new java.util.LinkedHashMap<String, String>();
        for (int i = 0; i < leftRight.length; i += 2) {
            map.put(leftRight[i], leftRight[i + 1]);
        }
        return map;
    }

    private static List<String> ids(List<QuestionDTO> questions) {
        List<String> ids = new ArrayList<String>();
        for (QuestionDTO question : questions) {
            ids.add(question.getId());
        }
        return ids;
    }
}

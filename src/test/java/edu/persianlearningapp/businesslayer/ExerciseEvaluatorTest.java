package edu.persianlearningapp.businesslayer;

import edu.persianlearningapp.dataaccesslayer.ExerciseType;
import edu.persianlearningapp.dto.AnswerOptionDTO;
import edu.persianlearningapp.dto.ChoiceResponseDTO;
import edu.persianlearningapp.dto.ExerciseResultDTO;
import edu.persianlearningapp.dto.MultipleChoiceQuestionDTO;
import edu.persianlearningapp.dto.QuestionDTO;
import edu.persianlearningapp.dto.QuestionResultDTO;
import edu.persianlearningapp.dto.ResponseDTO;
import edu.persianlearningapp.dto.ResultStatus;
import edu.persianlearningapp.dto.TextResponseDTO;
import edu.persianlearningapp.dto.TranslationQuestionDTO;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * UC-11 whole-attempt evaluation and the overall score (SRS 6.3) - unit tests (Wabil Rehman, 24F-3117).
 * Equal weighting, unanswered questions, mixed types, unrounded values, and that a failure never
 * produces a partial result (BR-16).
 */
class ExerciseEvaluatorTest {

    private static final double DELTA = 1e-9;
    private final ExerciseEvaluator evaluator = ExerciseEvaluator.withStandardRules(new PersianTextNormalizer());

    private static MultipleChoiceQuestionDTO choice(String id) {
        return new MultipleChoiceQuestionDTO(id, "ch", 1, "prompt " + id,
                Arrays.asList(new AnswerOptionDTO(id + "-a", "a", true), new AnswerOptionDTO(id + "-b", "b", false)));
    }

    @Test
    void overallScore_isTheMeanOfTheQuestionScores_withEqualWeight() throws Exception {
        List<QuestionDTO> questions = Arrays.<QuestionDTO>asList(choice("q1"), choice("q2"), choice("q3"));
        Map<String, ResponseDTO> responses = new HashMap<String, ResponseDTO>();
        responses.put("q1", new ChoiceResponseDTO("q1", "q1-a"));      // 100
        responses.put("q2", new ChoiceResponseDTO("q2", "q2-b"));      // 0
        responses.put("q3", new ChoiceResponseDTO("q3", "q3-a"));      // 100

        ExerciseResultDTO result = evaluator.evaluate("ch", "Title", questions, responses);

        assertEquals(200.0 / 3, result.getOverallScore(), DELTA);                                // unrounded 66.666...
        assertEquals(3, result.getQuestionResults().size());
    }

    @Test
    void unansweredQuestion_scoresZero_andIsMarkedUnanswered() throws Exception {
        List<QuestionDTO> questions = Arrays.<QuestionDTO>asList(choice("q1"), choice("q2"));
        Map<String, ResponseDTO> responses = new HashMap<String, ResponseDTO>();
        responses.put("q1", new ChoiceResponseDTO("q1", "q1-a"));
        responses.put("q2", new ChoiceResponseDTO("q2", null));        // nothing selected

        ExerciseResultDTO result = evaluator.evaluate("ch", "Title", questions, responses);

        QuestionResultDTO unanswered = result.getQuestionResults().get(1);
        assertEquals(0.0, unanswered.getScore(), DELTA);                                         // BR-09
        assertEquals(ResultStatus.UNANSWERED, unanswered.getStatus());                           // FR-RF-06
        assertNull(unanswered.getLearnerAnswer());
        assertEquals("a", unanswered.getModelAnswer());
        assertEquals(50.0, result.getOverallScore(), DELTA);
    }

    @Test
    void mixedTypes_areEachScoredByTheirOwnRule() throws Exception {
        TranslationQuestionDTO translation = new TranslationQuestionDTO("t1", "ch", 2, "translate", "hello", "سلام", null);
        List<QuestionDTO> questions = Arrays.<QuestionDTO>asList(choice("q1"), translation);
        Map<String, ResponseDTO> responses = new HashMap<String, ResponseDTO>();
        responses.put("q1", new ChoiceResponseDTO("q1", "q1-a"));
        responses.put("t1", new TextResponseDTO("t1", "سلام"));

        ExerciseResultDTO result = evaluator.evaluate("ch", "Title", questions, responses);

        assertEquals(ResultStatus.CORRECT, result.getQuestionResults().get(0).getStatus());
        assertEquals(ResultStatus.SIMILARITY, result.getQuestionResults().get(1).getStatus());   // BR-08
        assertEquals(100.0, result.getOverallScore(), DELTA);
    }

    @Test
    void questionsKeepTheirPresentedPositions() throws Exception {
        ExerciseResultDTO result = evaluator.evaluate("ch", "Title",
                Arrays.<QuestionDTO>asList(choice("q1"), choice("q2")), Collections.<String, ResponseDTO>emptyMap());
        assertEquals(1, result.getQuestionResults().get(0).getPosition());
        assertEquals(2, result.getQuestionResults().get(1).getPosition());
    }

    @Test
    void wrongKindOfResponse_failsTheWholeEvaluation_withoutAPartialResult() {
        Map<String, ResponseDTO> responses = new HashMap<String, ResponseDTO>();
        responses.put("q1", new TextResponseDTO("q1", "text for a multiple-choice question"));
        BusinessException error = assertThrows(BusinessException.class,
                () -> evaluator.evaluate("ch", "Title", Collections.<QuestionDTO>singletonList(choice("q1")), responses));
        assertEquals("evaluation", error.getField());                                           // BR-16
    }

    @Test
    void typeWithoutAScoringRule_failsTheEvaluation() {
        ExerciseEvaluator onlyChoice = new ExerciseEvaluator(
                Collections.<QuestionEvaluator>singletonList(new MultipleChoiceEvaluator()), new OverallScoreCalculator());
        TranslationQuestionDTO translation = new TranslationQuestionDTO("t1", "ch", 1, "p", "s", "m", null);
        assertThrows(BusinessException.class, () -> onlyChoice.evaluate("ch", "Title",
                Collections.<QuestionDTO>singletonList(translation), Collections.<String, ResponseDTO>emptyMap()));
    }

    @Test
    void overallScoreCalculator_handlesEqualWeightsAndEmptyLists() {
        OverallScoreCalculator calculator = new OverallScoreCalculator();
        assertEquals(37.5, calculator.overallScore(Arrays.asList(100.0, 50.0, 0.0, 0.0)), DELTA);
        assertEquals(0.0, calculator.overallScore(Collections.<Double>emptyList()), DELTA);
        assertEquals(87.4321, calculator.overallScore(Collections.singletonList(87.4321)), DELTA);   // never rounded
    }

    @Test
    void repeatingAnEvaluation_givesTheSameScores() throws Exception {
        Map<String, ResponseDTO> responses = Collections.<String, ResponseDTO>singletonMap("q1",
                new ChoiceResponseDTO("q1", "q1-a"));
        List<QuestionDTO> questions = Collections.<QuestionDTO>singletonList(choice("q1"));
        assertEquals(evaluator.evaluate("ch", "T", questions, responses).getOverallScore(),
                evaluator.evaluate("ch", "T", questions, responses).getOverallScore(), 0.0);   // NFR-RL-03
        assertEquals(ExerciseType.MULTIPLE_CHOICE, questions.get(0).getExerciseType());
    }
}

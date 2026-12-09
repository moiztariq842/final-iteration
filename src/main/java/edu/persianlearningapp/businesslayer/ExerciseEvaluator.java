package edu.persianlearningapp.businesslayer;

import edu.persianlearningapp.dataaccesslayer.ExerciseType;
import edu.persianlearningapp.dto.ExerciseResultDTO;
import edu.persianlearningapp.dto.QuestionDTO;
import edu.persianlearningapp.dto.QuestionResultDTO;
import edu.persianlearningapp.dto.ResponseDTO;
import edu.persianlearningapp.dto.ResultStatus;
import edu.persianlearningapp.dto.SimilarityType;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Evaluates a whole attempt (UC-11 steps 7 and 8). It is the CONTEXT of the Strategy pattern:
 * for each question it picks the QuestionEvaluator registered for the question's type (FR-EA-12,
 * BR-08), gives every unanswered question 0 (FR-EA-11, BR-09), checks every score stays within
 * 0..100 (BR-10) and calculates the overall score (FR-EA-13).
 *
 * If ANY question cannot be evaluated, a BusinessException is thrown and no result is returned,
 * so a partial result is never shown as complete (BR-16). It reads the questions only (BR-12).
 */
public class ExerciseEvaluator {

    private final Map<ExerciseType, QuestionEvaluator> rules = new EnumMap<ExerciseType, QuestionEvaluator>(ExerciseType.class);
    private final OverallScoreCalculator overall;

    public ExerciseEvaluator(List<QuestionEvaluator> evaluators, OverallScoreCalculator overall) {
        for (QuestionEvaluator evaluator : evaluators) {
            rules.put(evaluator.getExerciseType(), evaluator);
        }
        this.overall = overall;
    }

    /** The evaluator with the five rules of SRS 6.2. */
    public static ExerciseEvaluator withStandardRules(ITextNormalizer normalizer) {
        return new ExerciseEvaluator(Arrays.<QuestionEvaluator>asList(
                new MultipleChoiceEvaluator(),
                new VocabularyMatchingEvaluator(),
                new SentenceCompletionEvaluator(normalizer),
                new TranslationEvaluator(normalizer, new BleuScorer()),
                new PersianTypingEvaluator(normalizer, new LevenshteinSimilarity())),
                new OverallScoreCalculator());
    }

    /**
     * @param questions the attempt's questions in their presented order
     * @param responses the confirmed responses by question id (a missing one means unanswered)
     */
    public ExerciseResultDTO evaluate(String chapterId, String chapterTitle, List<QuestionDTO> questions,
                                      Map<String, ResponseDTO> responses) throws BusinessException {
        List<QuestionResultDTO> results = new ArrayList<QuestionResultDTO>();
        List<Double> scores = new ArrayList<Double>();
        for (int i = 0; i < questions.size(); i++) {
            QuestionDTO question = questions.get(i);
            QuestionResultDTO result = evaluateOne(question, responses.get(question.getId()), i + 1);
            results.add(result);
            scores.add(result.getScore());
        }
        return new ExerciseResultDTO(chapterId, chapterTitle, overall.overallScore(scores), results);
    }

    private QuestionResultDTO evaluateOne(QuestionDTO question, ResponseDTO response, int position)
            throws BusinessException {
        QuestionEvaluator rule = rules.get(question.getExerciseType());
        if (rule == null) {
            throw failure("no scoring rule exists for " + question.getExerciseType(), null);
        }
        QuestionResultDTO result;
        try {
            if (response == null || !response.isAnswered()) {                          // BR-09
                result = new QuestionResultDTO(question.getId(), question.getExerciseType(), position,
                        question.getPrompt(), null, rule.modelAnswerOf(question), 0.0, ResultStatus.UNANSWERED,
                        SimilarityType.NONE, null);
            } else {
                result = rule.evaluate(question, response, position);
            }
        } catch (RuntimeException e) {
            throw failure("question " + position + " could not be evaluated", e);
        }
        if (Double.isNaN(result.getScore()) || result.getScore() < 0.0 || result.getScore() > 100.0) {
            throw failure("question " + position + " got a score outside 0-100", null);    // BR-10
        }
        return result;
    }

    private static BusinessException failure(String reason, Throwable cause) {
        return new BusinessException("evaluation",
                "جوابات کی جانچ مکمل نہیں ہو سکی، اس لیے کوئی نامکمل نتیجہ نہیں دکھایا گیا۔ آپ کے جوابات محفوظ ہیں۔\n"
                + "(The answers could not be evaluated (" + reason + "), so no partial result is shown."
                + " Your answers are kept.)", cause);
    }
}

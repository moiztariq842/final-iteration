package edu.persianlearningapp.businesslayer;

import edu.persianlearningapp.dto.AnswerOptionDTO;
import edu.persianlearningapp.dto.ChoiceResponseDTO;
import edu.persianlearningapp.dto.MatchingPairDTO;
import edu.persianlearningapp.dto.MatchingResponseDTO;
import edu.persianlearningapp.dto.MultipleChoiceQuestionDTO;
import edu.persianlearningapp.dto.PersianTypingQuestionDTO;
import edu.persianlearningapp.dto.QuestionResultDTO;
import edu.persianlearningapp.dto.ResultStatus;
import edu.persianlearningapp.dto.SentenceCompletionQuestionDTO;
import edu.persianlearningapp.dto.SimilarityType;
import edu.persianlearningapp.dto.TextResponseDTO;
import edu.persianlearningapp.dto.TranslationQuestionDTO;
import edu.persianlearningapp.dto.VocabularyMatchingQuestionDTO;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * UC-11 the five scoring strategies (SRS 5.4 to 5.8, 6.2) - unit tests (Wabil Rehman, 24F-3117).
 * Correct, incorrect and partly correct answers, normalization, multiple accepted answers and the
 * similarity labels. Each strategy is tested on its own (NFR-MT-01).
 */
class QuestionEvaluatorTest {

    private static final double DELTA = 1e-9;
    private final ITextNormalizer normalizer = new PersianTextNormalizer();

    // ================= multiple choice =================

    private final MultipleChoiceQuestionDTO choice = new MultipleChoiceQuestionDTO("mc", "ch", 1, "«کتاب» کا مطلب؟",
            Arrays.asList(new AnswerOptionDTO("o1", "قلم", false), new AnswerOptionDTO("o2", "کتاب", true),
                    new AnswerOptionDTO("o3", "میز", false)));

    @Test
    void multipleChoice_correctOption_scores100() {
        QuestionResultDTO result = new MultipleChoiceEvaluator().evaluate(choice, new ChoiceResponseDTO("mc", "o2"), 1);
        assertEquals(100.0, result.getScore(), DELTA);                                           // FR-ME-02
        assertEquals(ResultStatus.CORRECT, result.getStatus());
        assertEquals("کتاب", result.getLearnerAnswer());
        assertEquals("کتاب", result.getModelAnswer());
    }

    @Test
    void multipleChoice_wrongOption_scoresZero_andShowsBothAnswers() {
        QuestionResultDTO result = new MultipleChoiceEvaluator().evaluate(choice, new ChoiceResponseDTO("mc", "o1"), 1);
        assertEquals(0.0, result.getScore(), DELTA);                                             // FR-ME-03
        assertEquals(ResultStatus.INCORRECT, result.getStatus());
        assertEquals("قلم", result.getLearnerAnswer());
        assertEquals("کتاب", result.getModelAnswer());
    }

    @Test
    void multipleChoice_optionOfAnotherQuestion_isAnEvaluationError() {
        assertThrows(IllegalArgumentException.class,
                () -> new MultipleChoiceEvaluator().evaluate(choice, new ChoiceResponseDTO("mc", "zz"), 1));
    }

    // ================= vocabulary matching =================

    private final VocabularyMatchingQuestionDTO matching = new VocabularyMatchingQuestionDTO("vm", "ch", 2, "جوڑیں",
            Arrays.asList(new MatchingPairDTO("p1", "کتاب", "book"), new MatchingPairDTO("p2", "قلم", "pen"),
                    new MatchingPairDTO("p3", "میز", "table"), new MatchingPairDTO("p4", "در", "door")));

    private QuestionResultDTO match(String... leftRight) {
        Map<String, String> chosen = new LinkedHashMap<String, String>();
        for (int i = 0; i < leftRight.length; i += 2) {
            chosen.put(leftRight[i], leftRight[i + 1]);
        }
        return new VocabularyMatchingEvaluator().evaluate(matching, new MatchingResponseDTO("vm", chosen), 2);
    }

    @Test
    void matching_allPairsCorrect_scores100() {
        QuestionResultDTO result = match("کتاب", "book", "قلم", "pen", "میز", "table", "در", "door");
        assertEquals(100.0, result.getScore(), DELTA);
        assertEquals(ResultStatus.CORRECT, result.getStatus());
    }

    @Test
    void matching_scoreIsCorrectPairsOverConfiguredPairs() {
        QuestionResultDTO result = match("کتاب", "book", "قلم", "pen", "میز", "door", "در", "table");
        assertEquals(50.0, result.getScore(), DELTA);                                            // 2 / 4 x 100, FR-VE-04
        assertEquals(ResultStatus.PARTLY_CORRECT, result.getStatus());
        assertEquals(4, result.getDetails().size());                                             // one line per pair
        assertTrue(result.getDetails().get(0).isCorrect());
        assertTrue(!result.getDetails().get(2).isCorrect());
    }

    @Test
    void matching_missingPairs_countNothing() {
        QuestionResultDTO result = match("کتاب", "book");
        assertEquals(25.0, result.getScore(), DELTA);                                            // FR-VE-03
    }

    @Test
    void matching_duplicatedRightItem_countsNothing() {
        // "book" given to two words: neither counts, otherwise guessing the same meaning everywhere would score
        QuestionResultDTO result = match("کتاب", "book", "قلم", "book", "میز", "table");
        assertEquals(25.0, result.getScore(), DELTA);                                            // only "میز" counts
    }

    @Test
    void matching_allWrong_isIncorrect() {
        QuestionResultDTO result = match("کتاب", "pen", "قلم", "book");
        assertEquals(0.0, result.getScore(), DELTA);
        assertEquals(ResultStatus.INCORRECT, result.getStatus());
    }

    // ================= sentence completion =================

    private final SentenceCompletionQuestionDTO sentence = new SentenceCompletionQuestionDTO("sc", "ch", 3,
            "جملہ مکمل کریں", "من به ___ می‌روم", "مدرسه", Collections.singletonList("دانشگاه"));

    private QuestionResultDTO complete(String answer) {
        return new SentenceCompletionEvaluator(normalizer).evaluate(sentence, new TextResponseDTO("sc", answer), 3);
    }

    @Test
    void sentenceCompletion_modelAnswer_scores100() {
        assertEquals(100.0, complete("مدرسه").getScore(), DELTA);                                // FR-CE-02
    }

    @Test
    void sentenceCompletion_anyAcceptedAlternative_scores100() {
        assertEquals(100.0, complete("دانشگاه").getScore(), DELTA);
    }

    @Test
    void sentenceCompletion_comparesNormalizedText() {
        assertEquals(100.0, complete("  مَدرسه!  ").getScore(), DELTA);                          // FR-CE-01
    }

    @Test
    void sentenceCompletion_otherWord_scoresZero() {
        QuestionResultDTO result = complete("خانه");
        assertEquals(0.0, result.getScore(), DELTA);                                             // FR-CE-03
        assertEquals(ResultStatus.INCORRECT, result.getStatus());
        assertEquals("من به مدرسه می‌روم", result.getDetails().get(0).getText());                // completed sentence
    }

    // ================= translation (BLEU) =================

    private final TranslationQuestionDTO translation = new TranslationQuestionDTO("tr", "ch", 4, "ترجمہ کریں",
            "I go to school", "من به مدرسه می روم", Collections.singletonList("من به مدرسه میروم"));

    private QuestionResultDTO translate(String answer) {
        return new TranslationEvaluator(normalizer, new BleuScorer())
                .evaluate(translation, new TextResponseDTO("tr", answer), 4);
    }

    @Test
    void translation_exactModelTranslation_scores100_andIsLabelledBleu() {
        QuestionResultDTO result = translate("من به مدرسه می‌روم");    // ZWNJ normalizes to a space
        assertEquals(100.0, result.getScore(), DELTA);
        assertEquals(ResultStatus.SIMILARITY, result.getStatus());                               // FR-TE-09
        assertEquals(SimilarityType.BLEU, result.getSimilarityType());
    }

    @Test
    void translation_bestOfTheAcceptedTranslations_isTheScore() {
        BleuScorer bleu = new BleuScorer();
        double againstModel = bleu.score(normalizer.tokenize("من به مدرسه میروم"), normalizer.tokenize("من به مدرسه می روم"));
        QuestionResultDTO result = translate("من به مدرسه میروم");     // equals the alternative exactly
        assertEquals(100.0, result.getScore(), DELTA);                                           // FR-TE-07, BR-11
        assertTrue(againstModel < 1.0);
    }

    @Test
    void translation_partialTranslation_getsAScoreBetweenZeroAnd100() {
        double score = translate("من به مدرسه").getScore();
        assertTrue(score > 0.0 && score < 100.0, "score " + score);
    }

    // ================= Persian typing (Levenshtein) =================

    private final PersianTypingQuestionDTO typing = new PersianTypingQuestionDTO("pt", "ch", 5, "«کتاب» لکھیں",
            "کتاب", Collections.singletonList("کتابها"));

    private QuestionResultDTO type(String answer) {
        return new PersianTypingEvaluator(normalizer, new LevenshteinSimilarity())
                .evaluate(typing, new TextResponseDTO("pt", answer), 5);
    }

    @Test
    void persianTyping_exactNormalizedMatch_scores100_andIsLabelledLevenshtein() {
        QuestionResultDTO result = type("كتاب");                       // Arabic kaf -> Persian kaf
        assertEquals(100.0, result.getScore(), DELTA);                                           // FR-PE-05
        assertEquals(SimilarityType.LEVENSHTEIN, result.getSimilarityType());                    // FR-PE-07
    }

    @Test
    void persianTyping_oneMissingLetter_scoresTheNormalizedSimilarity() {
        assertEquals(75.0, type("کتب").getScore(), DELTA);                                       // 1 - 1/4
    }

    @Test
    void persianTyping_bestOfTheAcceptedAnswers_isTheScore() {
        // "کتابه" is 1 edit from "کتاب" (0.8) and 1 edit from "کتابها" (5/6) -> the higher one counts
        assertEquals(100.0 * 5 / 6, type("کتابه").getScore(), DELTA);                            // FR-PE-04, BR-11
    }

    @Test
    void persianTyping_onlyPunctuation_scoresZero() {
        assertEquals(0.0, type("؟!").getScore(), DELTA);
    }
}

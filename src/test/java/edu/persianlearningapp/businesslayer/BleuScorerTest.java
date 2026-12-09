package edu.persianlearningapp.businesslayer;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * UC-11 smoothed sentence-level BLEU (SRS 5.7) - unit tests (Wabil Rehman, 24F-3117).
 * Covers tokenization, n-gram orders one to four, clipped counts, add-one smoothing, brevity
 * penalty, short responses, empty responses, deterministic scores and numeric boundaries (SRS 14).
 * Expected values are worked out by hand from the SRS formulas.
 */
class BleuScorerTest {

    private static final double DELTA = 1e-9;
    private final BleuScorer bleu = new BleuScorer();

    private static List<String> words(String text) {
        return Arrays.asList(text.split(" "));
    }

    @Test
    void identicalSentence_scoresOne() {
        assertEquals(1.0, bleu.score(words("من به مدرسه می روم"), words("من به مدرسه می روم")), DELTA);
    }

    @Test
    void emptyResponse_scoresZero_withoutDivisionByZero() {
        assertEquals(0.0, bleu.score(Collections.<String>emptyList(), words("سلام")), DELTA);      // FR-TE-08
        assertEquals(0.0, bleu.score(null, words("سلام")), DELTA);
    }

    @Test
    void addOneSmoothing_givesAOneWordMismatchHalf() {
        // N = 1; precision = (0 + 1) / (1 + 1) = 0.5; brevity penalty = exp(1 - 1/1) = 1
        assertEquals(0.5, bleu.score(words("x"), words("y")), DELTA);                             // FR-TE-04
    }

    @Test
    void clippedCounts_doNotRewardRepeatingAWord() {
        // candidate "the the the", reference "the cat": N = 3, candidate longer -> penalty 1
        // p1 = (min(3,1) + 1) / (3 + 1) = 0.5 ; p2 = (0 + 1) / (2 + 1) = 1/3 ; p3 = (0 + 1) / (1 + 1) = 0.5
        double expected = Math.exp((Math.log(0.5) + Math.log(1.0 / 3) + Math.log(0.5)) / 3);
        assertEquals(expected, bleu.score(words("the the the"), words("the cat")), DELTA);
    }

    @Test
    void shortCandidate_isPenalized_byTheBrevityPenalty() {
        // all n-grams match, so every precision is 1; penalty = exp(1 - 5/4)
        assertEquals(Math.exp(1 - 5.0 / 4), bleu.score(words("a b c d"), words("a b c d e")), DELTA);  // FR-TE-05
    }

    @Test
    void longerCandidate_hasNoBrevityPenalty() {
        assertEquals(1.0, bleu.brevityPenalty(6, 5), DELTA);
        assertEquals(1.0, bleu.brevityPenalty(5, 5), DELTA);                                      // exp(1 - 1) = 1
    }

    @Test
    void ngramOrder_isLimitedByTheResponseLength() {
        // 2 words -> only orders 1 and 2 are used (FR-TE-03): p1 = 3/3, p2 = 2/2 -> score 1 x penalty
        double penalty = Math.exp(1 - 3.0 / 2);
        assertEquals(penalty, bleu.score(words("a b"), words("a b c")), DELTA);
    }

    @Test
    void ordersUpToFour_areUsedForLongResponses() {
        // 5 words, reference shares only the first 4 in order: N = 4 (not 5)
        List<String> candidate = words("a b c d x");
        List<String> reference = words("a b c d y");
        double p1 = (4 + 1.0) / (5 + 1);
        double p2 = (3 + 1.0) / (4 + 1);
        double p3 = (2 + 1.0) / (3 + 1);
        double p4 = (1 + 1.0) / (2 + 1);
        double expected = Math.exp((Math.log(p1) + Math.log(p2) + Math.log(p3) + Math.log(p4)) / 4);
        assertEquals(expected, bleu.score(candidate, reference), DELTA);
    }

    @Test
    void wordOrderMatters() {
        assertTrue(bleu.score(words("a b c d"), words("a b c d")) > bleu.score(words("d c b a"), words("a b c d")));
    }

    @Test
    void score_alwaysStaysBetweenZeroAndOne() {
        double score = bleu.score(words("z z z z z z z z"), words("a"));
        assertTrue(score >= 0.0 && score <= 1.0);                                                 // BR-10
    }

    @Test
    void sameInput_alwaysGivesTheSameScore() {
        assertEquals(bleu.score(words("a b x"), words("a b c")), bleu.score(words("a b x"), words("a b c")), 0.0);
    }
}

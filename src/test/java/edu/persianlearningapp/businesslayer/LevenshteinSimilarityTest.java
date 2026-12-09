package edu.persianlearningapp.businesslayer;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * UC-11 Levenshtein distance and normalized similarity (SRS 5.8) - unit tests (Wabil Rehman, 24F-3117).
 * Covers insertions, deletions, substitutions, exact matches, empty texts, deterministic scores and
 * numeric boundaries (SRS 14).
 */
class LevenshteinSimilarityTest {

    private static final double DELTA = 1e-9;
    private final LevenshteinSimilarity levenshtein = new LevenshteinSimilarity();

    @Test
    void identicalTexts_haveDistanceZeroAndSimilarityOne() {
        assertEquals(0, levenshtein.distance("کتاب", "کتاب"));
        assertEquals(1.0, levenshtein.similarity("کتاب", "کتاب"), DELTA);
    }

    @Test
    void oneDeletion_isDistanceOne() {
        assertEquals(1, levenshtein.distance("کتاب", "کتب"));
    }

    @Test
    void oneInsertion_isDistanceOne() {
        assertEquals(1, levenshtein.distance("کتب", "کتاب"));
    }

    @Test
    void oneSubstitution_isDistanceOne() {
        assertEquals(1, levenshtein.distance("خانه", "خامه"));
    }

    @Test
    void classicExample_kittenToSitting_isThree() {
        assertEquals(3, levenshtein.distance("kitten", "sitting"));
    }

    @Test
    void similarity_isOneMinusDistanceOverTheLongerLength() {
        // distance 1, longer length 4 -> 1 - 1/4
        assertEquals(0.75, levenshtein.similarity("کتب", "کتاب"), DELTA);                         // FR-PE-03
    }

    @Test
    void completelyDifferentTexts_haveSimilarityZero() {
        assertEquals(0.0, levenshtein.similarity("abc", "xyz"), DELTA);
    }

    @Test
    void emptyAgainstText_isAllInsertions_andSimilarityZero() {
        assertEquals(3, levenshtein.distance("", "abc"));
        assertEquals(0.0, levenshtein.similarity("", "abc"), DELTA);
        assertEquals(1.0, levenshtein.similarity("", ""), DELTA);
    }

    @Test
    void persianLetters_countAsOneCharacterEach() {
        assertEquals(1, levenshtein.distance("سلام", "سام"));                                // one letter missing
        assertEquals(0.75, levenshtein.similarity("سلام", "سام"), DELTA);
    }

    @Test
    void similarity_neverGoesOutsideZeroToOne_andIsRepeatable() {
        double first = levenshtein.similarity("abcdef", "z");
        assertEquals(0.0, first, DELTA);                                                          // max(0, ...)
        assertEquals(first, levenshtein.similarity("abcdef", "z"), 0.0);                          // NFR-RL-03
    }
}

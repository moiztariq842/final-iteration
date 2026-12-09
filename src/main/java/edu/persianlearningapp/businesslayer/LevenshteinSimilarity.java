package edu.persianlearningapp.businesslayer;

/**
 * Levenshtein edit distance and the normalized similarity of SRS 5.8 (UC-11, Persian typing).
 *
 *   distance   = the fewest single-character insertions, deletions and substitutions that turn
 *                one text into the other (FR-PE-02);
 *   similarity = max(0, 1 - distance / max(length of both texts))                      (FR-PE-03).
 *
 * Characters are counted as Unicode code points, so every Persian letter counts as one.
 * The texts given here are expected to be normalized already (FR-PE-01).
 * Pure and deterministic (NFR-RL-03) and testable on its own (NFR-MT-02).
 */
public class LevenshteinSimilarity {

    /** FR-PE-02: the edit distance between the two texts (null counts as ""). */
    public int distance(String first, String second) {
        int[] a = codePoints(first);
        int[] b = codePoints(second);
        int[] previous = new int[b.length + 1];
        int[] current = new int[b.length + 1];
        for (int j = 0; j <= b.length; j++) {
            previous[j] = j;                                       // j insertions
        }
        for (int i = 1; i <= a.length; i++) {
            current[0] = i;                                        // i deletions
            for (int j = 1; j <= b.length; j++) {
                int substitution = previous[j - 1] + (a[i - 1] == b[j - 1] ? 0 : 1);
                int deletion = previous[j] + 1;
                int insertion = current[j - 1] + 1;
                current[j] = Math.min(substitution, Math.min(deletion, insertion));
            }
            int[] swap = previous;
            previous = current;
            current = swap;
        }
        return previous[b.length];
    }

    /**
     * FR-PE-03: similarity from 0 (nothing in common) to 1 (identical). Two empty texts are
     * identical (1); an empty text against a non-empty one has nothing in common (0).
     */
    public double similarity(String response, String acceptedAnswer) {
        int longest = Math.max(length(response), length(acceptedAnswer));
        if (longest == 0) {
            return 1.0;
        }
        return Math.max(0.0, 1.0 - (double) distance(response, acceptedAnswer) / longest);
    }

    private static int length(String text) {
        return text == null ? 0 : text.codePointCount(0, text.length());
    }

    private static int[] codePoints(String text) {
        return text == null ? new int[0] : text.codePoints().toArray();
    }
}

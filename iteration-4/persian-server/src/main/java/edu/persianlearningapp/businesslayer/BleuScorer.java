package edu.persianlearningapp.businesslayer;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Smoothed sentence-level BLEU of SRS 5.7 (UC-11, translation), for one candidate (the learner's
 * words) against one reference (one accepted translation's words). Both are already normalized
 * and tokenized (FR-TE-01).
 *
 *   N                 = min(4, number of candidate words)                                   FR-TE-03
 *   precision(n)      = (clippedMatchCount + 1) / (candidateNgramCount + 1)   (add-one)     FR-TE-04
 *   brevity penalty   = 1 if candidate is longer than the reference,
 *                       otherwise exp(1 - referenceLength / candidateLength)                FR-TE-05
 *   BLEU              = brevityPenalty * exp((1/N) * sum of log(precision(n)), n = 1..N)    FR-TE-06
 *
 * A clipped match count limits each candidate n-gram to the number of times it appears in the
 * reference, so repeating a correct word does not raise the score. An empty candidate scores 0
 * without any division (FR-TE-08). Pure and deterministic (NFR-RL-03, NFR-MT-02).
 */
public class BleuScorer {

    public static final int MAX_ORDER = 4;

    /** @return the BLEU score from 0 to 1 */
    public double score(List<String> candidate, List<String> reference) {
        if (candidate == null || candidate.isEmpty()) {
            return 0.0;                                                        // FR-TE-08
        }
        List<String> ref = reference == null ? java.util.Collections.<String>emptyList() : reference;
        int maxOrder = Math.min(MAX_ORDER, candidate.size());                  // FR-TE-03
        double logSum = 0.0;
        for (int n = 1; n <= maxOrder; n++) {
            logSum += Math.log(smoothedPrecision(candidate, ref, n));
        }
        double bleu = brevityPenalty(candidate.size(), ref.size()) * Math.exp(logSum / maxOrder);
        return Math.max(0.0, Math.min(1.0, bleu));                             // BR-10
    }

    /** FR-TE-04: (clipped matches + 1) / (candidate n-grams + 1). */
    double smoothedPrecision(List<String> candidate, List<String> reference, int n) {
        Map<String, Integer> candidateCounts = ngramCounts(candidate, n);
        Map<String, Integer> referenceCounts = ngramCounts(reference, n);
        int clipped = 0;
        int total = 0;
        for (Map.Entry<String, Integer> entry : candidateCounts.entrySet()) {
            Integer inReference = referenceCounts.get(entry.getKey());
            clipped += Math.min(entry.getValue(), inReference == null ? 0 : inReference);
            total += entry.getValue();
        }
        return (clipped + 1.0) / (total + 1.0);
    }

    /** FR-TE-05. */
    double brevityPenalty(int candidateLength, int referenceLength) {
        if (candidateLength > referenceLength) {
            return 1.0;
        }
        return Math.exp(1.0 - (double) referenceLength / candidateLength);
    }

    /** How many times each n-gram of n consecutive words occurs. */
    static Map<String, Integer> ngramCounts(List<String> words, int n) {
        Map<String, Integer> counts = new HashMap<String, Integer>();
        for (int i = 0; i + n <= words.size(); i++) {
            String ngram = String.join("\u0001", words.subList(i, i + n));   // separator that never occurs in text
            Integer old = counts.get(ngram);
            counts.put(ngram, old == null ? 1 : old + 1);
        }
        return counts;
    }
}

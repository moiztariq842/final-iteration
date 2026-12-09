package edu.persianlearningapp.businesslayer;

import java.util.List;

/**
 * Turns typed text into comparison text (SRS 6.1). Shared by UC-09 (finding duplicate accepted
 * answers, FR-PT-08) and UC-11 (evaluating typed answers, FR-CE-01, FR-TE-01, FR-PE-01), so both
 * use exactly the same rules. Classes depend on this interface, not on the implementation
 * (Dependency Inversion), so a test can supply its own normalizer.
 */
public interface ITextNormalizer {

    /** The normalized comparison text; never null (null input gives ""). */
    String normalize(String text);

    /** The normalized text split into words (used by BLEU, FR-TE-01). Empty text gives an empty list. */
    List<String> tokenize(String text);
}

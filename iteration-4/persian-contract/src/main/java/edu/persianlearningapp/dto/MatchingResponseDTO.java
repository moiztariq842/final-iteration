package edu.persianlearningapp.dto;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The learner's response to a vocabulary-matching question (FR-EA-04): for each left item,
 * the right item the learner chose. Left items the learner did not match are simply absent.
 */
public class MatchingResponseDTO extends ResponseDTO {

    /** Iteration 4 (WP-01): sent between client and server, so the class version is fixed. */
    private static final long serialVersionUID = 1L;

    private final Map<String, String> chosenPairs;

    public MatchingResponseDTO(String questionId, Map<String, String> chosenPairs) {
        super(questionId);
        Map<String, String> copy = new LinkedHashMap<String, String>();
        if (chosenPairs != null) {
            for (Map.Entry<String, String> pair : chosenPairs.entrySet()) {
                if (pair.getKey() != null && pair.getValue() != null && !pair.getValue().trim().isEmpty()) {
                    copy.put(pair.getKey(), pair.getValue());
                }
            }
        }
        this.chosenPairs = Collections.unmodifiableMap(copy);
    }

    /** Left item -> right item chosen by the learner, in the order the pairs were formed. */
    public Map<String, String> getChosenPairs() {
        return chosenPairs;
    }

    @Override
    public boolean isAnswered() {
        return !chosenPairs.isEmpty();
    }
}

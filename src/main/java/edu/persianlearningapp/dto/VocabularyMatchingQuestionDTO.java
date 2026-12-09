package edu.persianlearningapp.dto;

import edu.persianlearningapp.dataaccesslayer.ExerciseType;

import java.util.ArrayList;
import java.util.List;

/**
 * DTO for a vocabulary-matching question (UC-06): the common question data plus the
 * ordered correct pairs.
 */
public class VocabularyMatchingQuestionDTO extends QuestionDTO {

    private List<MatchingPairDTO> pairs = new ArrayList<MatchingPairDTO>();

    public VocabularyMatchingQuestionDTO() {
        setExerciseType(ExerciseType.VOCABULARY_MATCHING);
    }

    public VocabularyMatchingQuestionDTO(String id, String chapterId, int displayOrder, String prompt,
                                      List<MatchingPairDTO> pairs) {
        super(id, chapterId, ExerciseType.VOCABULARY_MATCHING, displayOrder, prompt);
        setPairs(pairs);
    }

    /** Pairs in their saved order. */
    public List<MatchingPairDTO> getPairs() {
        return pairs;
    }

    public void setPairs(List<MatchingPairDTO> pairs) {
        this.pairs = (pairs == null) ? new ArrayList<MatchingPairDTO>() : new ArrayList<MatchingPairDTO>(pairs);
    }
}

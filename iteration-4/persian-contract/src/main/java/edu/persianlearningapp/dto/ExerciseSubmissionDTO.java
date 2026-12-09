package edu.persianlearningapp.dto;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Iteration 4 (WP-01): one complete submission of a chapter exercise, sent by the client once the learner
 * confirms (FR-EA-11). It holds the question ids in the order they were shown and the learner's
 * responses - and nothing else: no scores and no answer key. The server decides everything.
 */
public class ExerciseSubmissionDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String chapterId;
    private final List<String> questionIds;
    private final List<ResponseDTO> responses;

    public ExerciseSubmissionDTO(String chapterId, List<String> questionIds, List<ResponseDTO> responses) {
        this.chapterId = chapterId;
        this.questionIds = Collections.unmodifiableList(
                questionIds == null ? new ArrayList<String>() : new ArrayList<String>(questionIds));
        this.responses = Collections.unmodifiableList(
                responses == null ? new ArrayList<ResponseDTO>() : new ArrayList<ResponseDTO>(responses));
    }

    public String getChapterId() {
        return chapterId;
    }

    /** The questions that were shown, in their order (each must belong to the chapter). */
    public List<String> getQuestionIds() {
        return questionIds;
    }

    /** At most one response per question; unanswered questions may be left out. */
    public List<ResponseDTO> getResponses() {
        return responses;
    }
}

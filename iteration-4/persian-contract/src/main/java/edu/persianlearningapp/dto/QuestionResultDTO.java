package edu.persianlearningapp.dto;

import java.io.Serializable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The evaluated result of one question (SRS 7.4): which question, the learner's answer,
 * the model answer, the unrounded score from 0 to 100, its status and, for translation and
 * Persian typing, the similarity measure used. Produced by UC-11, shown by UC-12.
 */
public class QuestionResultDTO implements Serializable {

    /** Iteration 4 (WP-01): sent between client and server, so the class version is fixed. */
    private static final long serialVersionUID = 1L;

    private final String questionId;
    private final ExerciseType exerciseType;
    private final int position;          // 1 = first question of the attempt
    private final String prompt;
    private final String learnerAnswer;  // null when unanswered
    private final String modelAnswer;
    private final double score;          // unrounded, 0..100 (BR-10)
    private final ResultStatus status;
    private final SimilarityType similarityType;
    private final List<FeedbackItemDTO> details;

    public QuestionResultDTO(String questionId, ExerciseType exerciseType, int position, String prompt,
                             String learnerAnswer, String modelAnswer, double score, ResultStatus status,
                             SimilarityType similarityType, List<FeedbackItemDTO> details) {
        this.questionId = questionId;
        this.exerciseType = exerciseType;
        this.position = position;
        this.prompt = prompt;
        this.learnerAnswer = learnerAnswer;
        this.modelAnswer = modelAnswer;
        this.score = score;
        this.status = status;
        this.similarityType = similarityType == null ? SimilarityType.NONE : similarityType;
        this.details = Collections.unmodifiableList(
                details == null ? new ArrayList<FeedbackItemDTO>() : new ArrayList<FeedbackItemDTO>(details));
    }

    public String getQuestionId() {
        return questionId;
    }

    public ExerciseType getExerciseType() {
        return exerciseType;
    }

    public int getPosition() {
        return position;
    }

    public String getPrompt() {
        return prompt;
    }

    public String getLearnerAnswer() {
        return learnerAnswer;
    }

    public String getModelAnswer() {
        return modelAnswer;
    }

    public double getScore() {
        return score;
    }

    public ResultStatus getStatus() {
        return status;
    }

    public SimilarityType getSimilarityType() {
        return similarityType;
    }

    public List<FeedbackItemDTO> getDetails() {
        return details;
    }

    public boolean isAnswered() {
        return status != ResultStatus.UNANSWERED;
    }
}

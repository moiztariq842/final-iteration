package edu.persianlearningapp.businesslayer;

import edu.persianlearningapp.dataaccesslayer.ExerciseType;
import edu.persianlearningapp.dto.QuestionDTO;
import edu.persianlearningapp.dto.QuestionResultDTO;
import edu.persianlearningapp.dto.ResponseDTO;

/**
 * STRATEGY PATTERN - one scoring rule per exercise type (SRS 6.2, FR-EA-12, BR-08).
 *
 * The problem it solves: five question types are scored in five completely different ways
 * (exact option, pair counting, normalized exact match, BLEU, Levenshtein). Without a strategy,
 * one class would need a growing if/else on the type. With it, ExerciseEvaluator only looks up
 * the strategy for a question's type, and a sixth type needs only a new class (Open/Closed).
 * Each strategy is testable on its own (NFR-MT-01).
 */
public interface QuestionEvaluator {

    /** The exercise type this rule scores. */
    ExerciseType getExerciseType();

    /** The administrator's model answer as shown in the feedback (FR-RF-03). */
    String modelAnswerOf(QuestionDTO question);

    /**
     * Scores one ANSWERED question (unanswered questions are scored 0 by ExerciseEvaluator, BR-09).
     *
     * @param position 1 for the first question of the attempt
     * @return the result with an unrounded score from 0 to 100
     * @throws IllegalArgumentException when the question or response is not of this rule's kind
     */
    QuestionResultDTO evaluate(QuestionDTO question, ResponseDTO response, int position);
}

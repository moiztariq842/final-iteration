package edu.persianlearningapp.businesslayer;

import edu.persianlearningapp.dto.ExercisePresentationDTO;
import edu.persianlearningapp.dto.ExerciseResultDTO;
import edu.persianlearningapp.dto.ExerciseSubmissionDTO;

/**
 * Iteration 4 (WP-01, Moiz Tariq): the server side of UC-11 "Attempt a chapter exercise", made STATELESS.
 *
 * Iteration 3 kept the whole attempt inside the single BusinessFacade. With four clients on one server
 * that would mix the learners' attempts, so the work is split:
 *   - startExercise  : the server sends the chapter's questions WITHOUT the correct answers;
 *   - the client keeps the attempt (State pattern) and the learner's responses;
 *   - submitExercise : the client sends all responses once; the server checks them, loads the real
 *                      questions again and evaluates them (Strategy pattern). It never trusts a score or
 *                      an answer key from the client, and it stores nothing (BR-12).
 */
public interface IExerciseEvaluationBO {

    /** FR-EA-01, FR-EA-02, BR-06: the chapter's configured questions in order, without correct answers. */
    ExercisePresentationDTO startExercise(String chapterId) throws BusinessException;

    /**
     * FR-EA-11, BR-09, BR-10: evaluates one complete submission. Rejects unknown, duplicate or
     * other-chapter question ids and answers of the wrong kind (nothing is evaluated then, BR-16).
     */
    ExerciseResultDTO submitExercise(ExerciseSubmissionDTO submission) throws BusinessException;
}

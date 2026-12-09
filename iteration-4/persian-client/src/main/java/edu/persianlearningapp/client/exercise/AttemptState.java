package edu.persianlearningapp.client.exercise;

import edu.persianlearningapp.businesslayer.BusinessException;
import edu.persianlearningapp.businesslayer.IExerciseEvaluationBO;

import edu.persianlearningapp.dto.ExerciseResultDTO;
import edu.persianlearningapp.dto.ExerciseQuestionViewDTO;
import edu.persianlearningapp.dto.ResponseDTO;

import java.util.List;

/**
 * STATE PATTERN - one state of an ExerciseAttempt (UC-11).
 *
 * The problem it solves: the same learner action means different things at different moments.
 * Changing an answer is allowed while answering, but not after submission (BR-15); "cancel" only
 * makes sense while the submission is being confirmed (FR-EA-10); evaluation may only run once,
 * after confirmation (FR-EA-08). Instead of if/else checks on a status flag in every method, each
 * state class allows only what is valid in that state and decides the next state itself.
 */
interface AttemptState {

    AttemptStatus status();

    void saveResponse(ExerciseAttempt attempt, ResponseDTO response) throws BusinessException;

    /** @return the questions that are still unanswered, so the learner can be warned (FR-EA-09) */
    List<ExerciseQuestionViewDTO> requestSubmission(ExerciseAttempt attempt) throws BusinessException;

    void cancelSubmission(ExerciseAttempt attempt) throws BusinessException;

    ExerciseResultDTO confirmSubmission(ExerciseAttempt attempt, IExerciseEvaluationBO evaluation) throws BusinessException;
}

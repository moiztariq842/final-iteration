package edu.persianlearningapp.client.exercise;

import edu.persianlearningapp.businesslayer.BusinessException;
import edu.persianlearningapp.businesslayer.IExerciseEvaluationBO;

import edu.persianlearningapp.dto.ExerciseResultDTO;
import edu.persianlearningapp.dto.ExerciseQuestionViewDTO;
import edu.persianlearningapp.dto.ResponseDTO;

import java.util.List;

/**
 * State "answering": responses can be given and changed freely (FR-EA-03 to FR-EA-06).
 * Pressing Submit moves the attempt to ConfirmingSubmissionState (FR-EA-08).
 */
final class AnsweringState implements AttemptState {

    static final AnsweringState INSTANCE = new AnsweringState();

    private AnsweringState() {
    }

    @Override
    public AttemptStatus status() {
        return AttemptStatus.ANSWERING;
    }

    @Override
    public void saveResponse(ExerciseAttempt attempt, ResponseDTO response) throws BusinessException {
        attempt.storeResponse(response);
    }

    @Override
    public List<ExerciseQuestionViewDTO> requestSubmission(ExerciseAttempt attempt) {
        attempt.changeState(ConfirmingSubmissionState.INSTANCE);
        return attempt.getUnansweredQuestions();                                   // FR-EA-09
    }

    @Override
    public void cancelSubmission(ExerciseAttempt attempt) {
        // nothing to cancel - the learner is already answering
    }

    @Override
    public ExerciseResultDTO confirmSubmission(ExerciseAttempt attempt, IExerciseEvaluationBO evaluation)
            throws BusinessException {
        throw new BusinessException("submission",
                "پہلے 'جمع کرائیں' دبائیں۔ (Press Submit first, then confirm the submission.)");
    }
}

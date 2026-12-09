package edu.persianlearningapp.client.exercise;

import edu.persianlearningapp.businesslayer.BusinessException;
import edu.persianlearningapp.businesslayer.IExerciseEvaluationBO;
import edu.persianlearningapp.client.RemoteAccessException;

import edu.persianlearningapp.dto.ExerciseResultDTO;
import edu.persianlearningapp.dto.ExerciseQuestionViewDTO;
import edu.persianlearningapp.dto.ResponseDTO;

import java.util.List;

/**
 * State "confirming submission": the learner has pressed Submit and is asked to confirm
 * (FR-EA-08). Responses are frozen while the question is open, so the result always matches the
 * exact responses that were confirmed (BR-15).
 *   - cancel  -> back to AnsweringState with every response kept (FR-EA-10, BR-14);
 *   - confirm -> every response is evaluated; on success the attempt is SubmittedState, and if
 *                evaluation fails it goes back to answering with all responses kept (BR-16).
 * Iteration 4: "evaluated" now means one call to the server. If the reply is lost the attempt moves to
 * OutcomeUnknownState instead (the responses are kept and are NOT sent again automatically).
 */
final class ConfirmingSubmissionState implements AttemptState {

    static final ConfirmingSubmissionState INSTANCE = new ConfirmingSubmissionState();

    private ConfirmingSubmissionState() {
    }

    @Override
    public AttemptStatus status() {
        return AttemptStatus.CONFIRMING_SUBMISSION;
    }

    @Override
    public void saveResponse(ExerciseAttempt attempt, ResponseDTO response) throws BusinessException {
        throw new BusinessException("submission",
                "جمع کرانے کی تصدیق جاری ہے۔ جواب بدلنے کے لیے پہلے 'واپس جائیں' دبائیں۔\n"
                + "(The submission is being confirmed. Choose 'Return to exercise' to change an answer.)");
    }

    @Override
    public List<ExerciseQuestionViewDTO> requestSubmission(ExerciseAttempt attempt) {
        return attempt.getUnansweredQuestions();                                   // asking again is harmless
    }

    @Override
    public void cancelSubmission(ExerciseAttempt attempt) {
        attempt.changeState(AnsweringState.INSTANCE);                              // FR-EA-10, BR-14
    }

    @Override
    public ExerciseResultDTO confirmSubmission(ExerciseAttempt attempt, IExerciseEvaluationBO evaluation)
            throws BusinessException {
        return send(attempt, evaluation);
    }

    /**
     * Iteration 4: the responses go to the server ONCE, as one ExerciseSubmissionDTO; the server evaluates
     * them. Shared with OutcomeUnknownState, where the learner may choose to send them again.
     */
    static ExerciseResultDTO send(ExerciseAttempt attempt, IExerciseEvaluationBO evaluation) throws BusinessException {
        try {
            ExerciseResultDTO result = evaluation.submitExercise(attempt.toSubmission());
            attempt.changeState(new SubmittedState(result));
            return result;
        } catch (BusinessException e) {
            attempt.changeState(AnsweringState.INSTANCE);                          // BR-16: no partial result
            throw e;
        } catch (RemoteAccessException e) {
            attempt.changeState(OutcomeUnknownState.INSTANCE);                     // Iteration 4: reply lost
            throw e;
        }
    }
}

package edu.persianlearningapp.client.exercise;

import edu.persianlearningapp.businesslayer.BusinessException;
import edu.persianlearningapp.businesslayer.IExerciseEvaluationBO;
import edu.persianlearningapp.dto.ExerciseQuestionViewDTO;
import edu.persianlearningapp.dto.ExerciseResultDTO;
import edu.persianlearningapp.dto.ResponseDTO;

import java.util.List;

/**
 * Iteration 4 (WP-03, Haroon Noor): state "outcome unknown" - the submission was sent, but the connection broke
 * before the result came back. The client cannot know whether the server evaluated it.
 *
 * Nothing is sent again AUTOMATICALLY (no silent resubmit). Every response is kept, and the learner chooses:
 *   - Submit again   -> requestSubmission + confirmSubmission, exactly like a normal submission (evaluation is
 *                       read-only on the server, so sending the same answers twice gives the same result);
 *   - Return to exercise -> cancelSubmission, back to answering.
 * Changing an answer first requires returning to the exercise.
 */
final class OutcomeUnknownState implements AttemptState {

    static final OutcomeUnknownState INSTANCE = new OutcomeUnknownState();

    private OutcomeUnknownState() {
    }

    @Override
    public AttemptStatus status() {
        return AttemptStatus.OUTCOME_UNKNOWN;
    }

    @Override
    public void saveResponse(ExerciseAttempt attempt, ResponseDTO response) throws BusinessException {
        throw new BusinessException("submission",
                "جمع کرانے کا نتیجہ معلوم نہیں۔ جواب بدلنے کے لیے پہلے 'واپس جائیں' دبائیں۔\n"
                + "(The outcome of the last submission is unknown. Choose 'Return to exercise' to change an answer.)");
    }

    @Override
    public List<ExerciseQuestionViewDTO> requestSubmission(ExerciseAttempt attempt) {
        attempt.changeState(ConfirmingSubmissionState.INSTANCE);                  // asks for confirmation again
        return attempt.getUnansweredQuestions();
    }

    @Override
    public void cancelSubmission(ExerciseAttempt attempt) {
        attempt.changeState(AnsweringState.INSTANCE);
    }

    @Override
    public ExerciseResultDTO confirmSubmission(ExerciseAttempt attempt, IExerciseEvaluationBO evaluation)
            throws BusinessException {
        return ConfirmingSubmissionState.send(attempt, evaluation);              // only on the learner's request
    }
}

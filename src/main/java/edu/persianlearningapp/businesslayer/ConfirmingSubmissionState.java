package edu.persianlearningapp.businesslayer;

import edu.persianlearningapp.dto.ExerciseResultDTO;
import edu.persianlearningapp.dto.QuestionDTO;
import edu.persianlearningapp.dto.ResponseDTO;

import java.util.List;

/**
 * State "confirming submission": the learner has pressed Submit and is asked to confirm
 * (FR-EA-08). Responses are frozen while the question is open, so the result always matches the
 * exact responses that were confirmed (BR-15).
 *   - cancel  -> back to AnsweringState with every response kept (FR-EA-10, BR-14);
 *   - confirm -> every response is evaluated; on success the attempt is SubmittedState, and if
 *                evaluation fails it goes back to answering with all responses kept (BR-16).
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
    public List<QuestionDTO> requestSubmission(ExerciseAttempt attempt) {
        return attempt.getUnansweredQuestions();                                   // asking again is harmless
    }

    @Override
    public void cancelSubmission(ExerciseAttempt attempt) {
        attempt.changeState(AnsweringState.INSTANCE);                              // FR-EA-10, BR-14
    }

    @Override
    public ExerciseResultDTO confirmSubmission(ExerciseAttempt attempt, ExerciseEvaluator evaluator)
            throws BusinessException {
        try {
            ExerciseResultDTO result = evaluator.evaluate(attempt.getChapterId(), attempt.getChapterTitle(),
                    attempt.getQuestions(), attempt.getResponses());
            attempt.changeState(new SubmittedState(result));
            return result;
        } catch (BusinessException e) {
            attempt.changeState(AnsweringState.INSTANCE);                          // BR-16: no partial result
            throw e;
        }
    }
}

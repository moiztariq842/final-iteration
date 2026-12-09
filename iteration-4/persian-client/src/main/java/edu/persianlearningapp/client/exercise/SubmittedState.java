package edu.persianlearningapp.client.exercise;

import edu.persianlearningapp.businesslayer.BusinessException;
import edu.persianlearningapp.businesslayer.IExerciseEvaluationBO;

import edu.persianlearningapp.dto.ExerciseResultDTO;
import edu.persianlearningapp.dto.ExerciseQuestionViewDTO;
import edu.persianlearningapp.dto.ResponseDTO;

import java.util.List;

/**
 * State "submitted": the attempt has been evaluated. Nothing can change any more, so the result
 * always belongs to exactly the responses that were confirmed (BR-15). Confirming again simply
 * returns the same result instead of evaluating twice.
 */
final class SubmittedState implements AttemptState {

    private final ExerciseResultDTO result;

    SubmittedState(ExerciseResultDTO result) {
        this.result = result;
    }

    @Override
    public AttemptStatus status() {
        return AttemptStatus.SUBMITTED;
    }

    @Override
    public void saveResponse(ExerciseAttempt attempt, ResponseDTO response) throws BusinessException {
        throw alreadySubmitted();
    }

    @Override
    public List<ExerciseQuestionViewDTO> requestSubmission(ExerciseAttempt attempt) throws BusinessException {
        throw alreadySubmitted();
    }

    @Override
    public void cancelSubmission(ExerciseAttempt attempt) throws BusinessException {
        throw alreadySubmitted();
    }

    @Override
    public ExerciseResultDTO confirmSubmission(ExerciseAttempt attempt, IExerciseEvaluationBO evaluation) {
        return result;
    }

    private static BusinessException alreadySubmitted() {
        return new BusinessException("submission",
                "یہ مشق جمع ہو چکی ہے۔ دوبارہ حل کرنے کے لیے نئی کوشش شروع کریں۔\n"
                + "(This exercise has already been submitted. Start a new attempt to try again.)");
    }
}

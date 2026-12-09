package edu.persianlearningapp.client.exercise;

import edu.persianlearningapp.businesslayer.BusinessException;
import edu.persianlearningapp.businesslayer.IExerciseEvaluationBO;
import edu.persianlearningapp.dto.ExercisePresentationDTO;
import edu.persianlearningapp.dto.ExerciseQuestionViewDTO;
import edu.persianlearningapp.dto.ExerciseResultDTO;
import edu.persianlearningapp.dto.ResponseDTO;

import java.util.List;

/**
 * UC-11: Attempt a chapter exercise - Iteration 4 (WP-03, Haroon Noor): the CLIENT side of the attempt.
 *
 * In Iteration 3 this class lived in the server's business layer and kept the one attempt of the one user.
 * Now every learner window has its own ExerciseAttemptBO, so four learners never share an attempt:
 *   - startAttempt      : one remote call (startExercise) - the questions in order, WITHOUT correct answers;
 *   - moving, answering, confirming : local only, handled by the ExerciseAttempt and its State objects;
 *   - confirmSubmission : one remote call (submitExercise) with all responses; the SERVER evaluates them.
 * The screen (ExerciseUI) talks only to IExerciseAttemptBO, exactly as before.
 */
public class ExerciseAttemptBO implements IExerciseAttemptBO {

    private final IExerciseEvaluationBO evaluation;
    private ExerciseAttempt attempt;

    /** The server's evaluation service is injected (the RMI facade in the program, a stub in tests). */
    public ExerciseAttemptBO(IExerciseEvaluationBO evaluation) {
        if (evaluation == null) {
            throw new IllegalArgumentException("Evaluation service is required.");
        }
        this.evaluation = evaluation;
    }

    @Override
    public List<ExerciseQuestionViewDTO> startAttempt(String chapterId) throws BusinessException {
        if (chapterId == null || chapterId.trim().isEmpty()) {
            throw new BusinessException("chapter", "براہ کرم پہلے ایک باب منتخب کریں۔ (Please select a chapter first.)");
        }
        ExercisePresentationDTO exercise = evaluation.startExercise(chapterId);   // the server checks BR-06
        attempt = new ExerciseAttempt(exercise.getChapterId(), exercise.getChapterTitle(), exercise.getQuestions());
        return attempt.getQuestions();
    }

    @Override
    public String getAttemptChapterTitle() throws BusinessException {
        return active().getChapterTitle();
    }

    @Override
    public AttemptStatus getAttemptStatus() throws BusinessException {
        return active().getStatus();
    }

    @Override
    public int getCurrentQuestionIndex() throws BusinessException {
        return active().getCurrentIndex();
    }

    @Override
    public void moveToQuestion(int index) throws BusinessException {
        active().moveTo(index);
    }

    @Override
    public void saveResponse(ResponseDTO response) throws BusinessException {
        active().saveResponse(response);
    }

    @Override
    public ResponseDTO getResponse(String questionId) throws BusinessException {
        return active().getResponse(questionId);
    }

    @Override
    public List<ExerciseQuestionViewDTO> getUnansweredQuestions() throws BusinessException {
        return active().getUnansweredQuestions();
    }

    @Override
    public List<ExerciseQuestionViewDTO> requestSubmission() throws BusinessException {
        return active().requestSubmission();
    }

    @Override
    public void cancelSubmission() throws BusinessException {
        active().cancelSubmission();
    }

    @Override
    public ExerciseResultDTO confirmSubmission() throws BusinessException {
        return active().confirmSubmission(evaluation);
    }

    private ExerciseAttempt active() throws BusinessException {
        if (attempt == null) {
            throw new BusinessException("exercise",
                    "کوئی مشق جاری نہیں ہے۔ پہلے ایک باب کی مشق شروع کریں۔\n"
                    + "(No exercise is in progress. Start a chapter exercise first.)");
        }
        return attempt;
    }
}

package edu.persianlearningapp.businesslayer;

import edu.persianlearningapp.dataaccesslayer.DALException;
import edu.persianlearningapp.dataaccesslayer.IDALFacade;
import edu.persianlearningapp.dto.ChapterDTO;
import edu.persianlearningapp.dto.ExerciseResultDTO;
import edu.persianlearningapp.dto.QuestionDTO;
import edu.persianlearningapp.dto.ResponseDTO;

import java.util.List;

/**
 * Business Object for UC-11: Attempt a chapter exercise.
 *
 * It starts the attempt with the chapter's configured questions in their saved order (FR-EA-01,
 * FR-EA-02) - only when there is at least one (BR-06) - and then passes every learner action to the
 * active ExerciseAttempt (State pattern). Confirmed responses are scored by the ExerciseEvaluator
 * (Strategy pattern). Evaluation only reads questions; nothing is written to the database (BR-12,
 * NFR-RL-05), and the attempt is not stored (SRS 7.3).
 */
public class ExerciseAttemptBO implements IExerciseAttemptBO {

    private final IDALFacade dal;
    private final ExerciseQuestionLoader exerciseQuestions;
    private final ExerciseEvaluator evaluator;
    private ExerciseAttempt attempt;

    /** The evaluator is injected, so tests can give it their own scoring rules (DIP). */
    public ExerciseAttemptBO(IDALFacade dal, ExerciseEvaluator evaluator) {
        if (dal == null || evaluator == null) {
            throw new IllegalArgumentException("DAL facade and evaluator are required.");
        }
        this.dal = dal;
        this.exerciseQuestions = new ExerciseQuestionLoader(dal);
        this.evaluator = evaluator;
    }

    @Override
    public List<QuestionDTO> startAttempt(String chapterId) throws BusinessException {
        if (chapterId == null || chapterId.trim().isEmpty()) {
            throw new BusinessException("chapter", "براہ کرم پہلے ایک باب منتخب کریں۔ (Please select a chapter first.)");
        }
        try {
            ChapterDTO chapter = dal.getChapterById(chapterId);
            if (chapter == null) {
                throw new BusinessException("chapter",
                        "یہ باب اب موجود نہیں ہے۔ (This chapter no longer exists.)");
            }
            List<QuestionDTO> questions = exerciseQuestions.loadConfiguredQuestions(chapterId);
            if (questions.isEmpty()) {                                                       // BR-06
                throw new BusinessException("exercise",
                        "اس باب میں ابھی کوئی مشق نہیں ہے۔ (This chapter has no exercise questions yet.)");
            }
            attempt = new ExerciseAttempt(chapter.getId(), chapter.getTitle(), questions);
            return attempt.getQuestions();
        } catch (DALException e) {
            throw BusinessException.databaseError("loading the exercise", e);
        }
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
    public List<QuestionDTO> getUnansweredQuestions() throws BusinessException {
        return active().getUnansweredQuestions();
    }

    @Override
    public List<QuestionDTO> requestSubmission() throws BusinessException {
        return active().requestSubmission();
    }

    @Override
    public void cancelSubmission() throws BusinessException {
        active().cancelSubmission();
    }

    @Override
    public ExerciseResultDTO confirmSubmission() throws BusinessException {
        return active().confirmSubmission(evaluator);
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

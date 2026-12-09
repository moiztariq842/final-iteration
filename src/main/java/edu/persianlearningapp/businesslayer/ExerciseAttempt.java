package edu.persianlearningapp.businesslayer;

import edu.persianlearningapp.dto.ExerciseResultDTO;
import edu.persianlearningapp.dto.QuestionDTO;
import edu.persianlearningapp.dto.ResponseDTO;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The learner's active attempt at one chapter exercise (SRS 7.3): the chapter, its questions in
 * order, the current response to each question, the question being shown and the
 * submission-confirmation state. It lives only in memory (it is not stored).
 *
 * It is the CONTEXT of the State pattern: every action is handed to the current AttemptState,
 * which decides whether it is allowed and what the next state is.
 */
public class ExerciseAttempt {

    private final String chapterId;
    private final String chapterTitle;
    private final List<QuestionDTO> questions;
    private final Map<String, ResponseDTO> responses = new LinkedHashMap<String, ResponseDTO>();
    private int currentIndex;
    private AttemptState state = AnsweringState.INSTANCE;

    public ExerciseAttempt(String chapterId, String chapterTitle, List<QuestionDTO> questions) {
        this.chapterId = chapterId;
        this.chapterTitle = chapterTitle;
        this.questions = Collections.unmodifiableList(new ArrayList<QuestionDTO>(questions));
    }

    public String getChapterId() {
        return chapterId;
    }

    public String getChapterTitle() {
        return chapterTitle;
    }

    /** FR-EA-02: the questions in the administrator's saved order. */
    public List<QuestionDTO> getQuestions() {
        return questions;
    }

    public AttemptStatus getStatus() {
        return state.status();
    }

    // ---------------------------------------------------------------- moving among questions

    public int getCurrentIndex() {
        return currentIndex;
    }

    /** FR-EA-06, NFR-RL-04: moving never touches the saved responses. */
    public void moveTo(int index) throws BusinessException {
        if (index < 0 || index >= questions.size()) {
            throw new BusinessException("question", "یہ سوال موجود نہیں۔ (There is no question number " + (index + 1) + ".)");
        }
        currentIndex = index;
    }

    // ---------------------------------------------------------------- responses

    public void saveResponse(ResponseDTO response) throws BusinessException {
        state.saveResponse(this, response);
    }

    /** @return the current response, or null when the question has none yet */
    public ResponseDTO getResponse(String questionId) {
        return responses.get(questionId);
    }

    /** A copy of every current response, by question id. */
    public Map<String, ResponseDTO> getResponses() {
        return new LinkedHashMap<String, ResponseDTO>(responses);
    }

    /** FR-EA-09: the questions without an answer, in their order. */
    public List<QuestionDTO> getUnansweredQuestions() {
        List<QuestionDTO> unanswered = new ArrayList<QuestionDTO>();
        for (QuestionDTO question : questions) {
            ResponseDTO response = responses.get(question.getId());
            if (response == null || !response.isAnswered()) {
                unanswered.add(question);
            }
        }
        return unanswered;
    }

    // ---------------------------------------------------------------- submission (delegated to the state)

    public List<QuestionDTO> requestSubmission() throws BusinessException {
        return state.requestSubmission(this);
    }

    public void cancelSubmission() throws BusinessException {
        state.cancelSubmission(this);
    }

    public ExerciseResultDTO confirmSubmission(ExerciseEvaluator evaluator) throws BusinessException {
        return state.confirmSubmission(this, evaluator);
    }

    // ---------------------------------------------------------------- used only by the state classes

    void changeState(AttemptState next) {
        this.state = next;
    }

    /** BR-07: only a question of this attempt can be answered. */
    void storeResponse(ResponseDTO response) throws BusinessException {
        if (response == null || !belongsToAttempt(response.getQuestionId())) {
            throw new BusinessException("question",
                    "یہ سوال اس مشق کا حصہ نہیں ہے۔ (This question is not part of the current exercise.)");
        }
        responses.put(response.getQuestionId(), response);
    }

    private boolean belongsToAttempt(String questionId) {
        for (QuestionDTO question : questions) {
            if (question.getId().equals(questionId)) {
                return true;
            }
        }
        return false;
    }
}

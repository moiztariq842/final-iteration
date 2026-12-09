package edu.persianlearningapp.client.exercise;

import edu.persianlearningapp.businesslayer.BusinessException;

import edu.persianlearningapp.dto.ExerciseResultDTO;
import edu.persianlearningapp.dto.ExerciseQuestionViewDTO;
import edu.persianlearningapp.dto.ResponseDTO;

import java.util.List;

/**
 * Business operations of UC-11: attempt a chapter exercise (learner).
 * Iteration 4 (WP-03): a CLIENT-side interface now - the attempt is kept in the learner's own client.
 * Small interface (Interface Segregation Principle): the exercise screen depends only on this.
 * One attempt is active at a time; starting a new one replaces it.
 */
public interface IExerciseAttemptBO {

    /** FR-EA-01, FR-EA-02, BR-06, BR-07: starts an attempt and returns its questions in order. */
    List<ExerciseQuestionViewDTO> startAttempt(String chapterId) throws BusinessException;

    String getAttemptChapterTitle() throws BusinessException;

    AttemptStatus getAttemptStatus() throws BusinessException;

    int getCurrentQuestionIndex() throws BusinessException;

    /** FR-EA-06: show another question; responses are kept. */
    void moveToQuestion(int index) throws BusinessException;

    void saveResponse(ResponseDTO response) throws BusinessException;

    /** @return the current response to the question, or null if there is none */
    ResponseDTO getResponse(String questionId) throws BusinessException;

    List<ExerciseQuestionViewDTO> getUnansweredQuestions() throws BusinessException;

    /** FR-EA-08, FR-EA-09: asks for confirmation; returns the unanswered questions to warn about. */
    List<ExerciseQuestionViewDTO> requestSubmission() throws BusinessException;

    /** FR-EA-10: back to the exercise with all responses kept. */
    void cancelSubmission() throws BusinessException;

    /** FR-EA-11 to FR-EA-13: evaluates every response and returns the complete result. */
    ExerciseResultDTO confirmSubmission() throws BusinessException;
}

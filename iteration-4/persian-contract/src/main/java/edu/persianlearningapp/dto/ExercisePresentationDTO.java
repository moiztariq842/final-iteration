package edu.persianlearningapp.dto;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Iteration 4 (WP-01): what the server sends when a learner starts a chapter exercise - the chapter and
 * its questions in the saved order, as ExerciseQuestionViewDTOs (no correct answers). One coarse-grained
 * call instead of one call per question.
 */
public class ExercisePresentationDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String chapterId;
    private final String chapterTitle;
    private final List<ExerciseQuestionViewDTO> questions;

    public ExercisePresentationDTO(String chapterId, String chapterTitle, List<ExerciseQuestionViewDTO> questions) {
        this.chapterId = chapterId;
        this.chapterTitle = chapterTitle;
        this.questions = Collections.unmodifiableList(questions == null
                ? new ArrayList<ExerciseQuestionViewDTO>() : new ArrayList<ExerciseQuestionViewDTO>(questions));
    }

    public String getChapterId() {
        return chapterId;
    }

    public String getChapterTitle() {
        return chapterTitle;
    }

    public List<ExerciseQuestionViewDTO> getQuestions() {
        return questions;
    }
}

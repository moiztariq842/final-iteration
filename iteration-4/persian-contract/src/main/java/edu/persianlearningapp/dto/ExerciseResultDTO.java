package edu.persianlearningapp.dto;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The complete result of one submitted attempt (SRS 7.4): the chapter, the unrounded overall
 * score (the mean of the question scores, FR-EA-13) and every question result in the order
 * the questions were presented. UC-11 creates it; UC-12 displays it. It is not stored
 * (FR-RF-08).
 */
public class ExerciseResultDTO implements Serializable {

    /** Iteration 4 (WP-01): sent between client and server, so the class version is fixed. */
    private static final long serialVersionUID = 1L;

    private final String chapterId;
    private final String chapterTitle;
    private final double overallScore;
    private final List<QuestionResultDTO> questionResults;

    public ExerciseResultDTO(String chapterId, String chapterTitle, double overallScore,
                             List<QuestionResultDTO> questionResults) {
        this.chapterId = chapterId;
        this.chapterTitle = chapterTitle;
        this.overallScore = overallScore;
        this.questionResults = Collections.unmodifiableList(questionResults == null
                ? new ArrayList<QuestionResultDTO>() : new ArrayList<QuestionResultDTO>(questionResults));
    }

    public String getChapterId() {
        return chapterId;
    }

    public String getChapterTitle() {
        return chapterTitle;
    }

    public double getOverallScore() {
        return overallScore;
    }

    public List<QuestionResultDTO> getQuestionResults() {
        return questionResults;
    }
}

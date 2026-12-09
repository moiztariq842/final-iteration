package edu.persianlearningapp.dto;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The whole result screen, ready to display (UC-12): the chapter, the overall score (FR-RF-01),
 * a short encouraging message, how many questions were correct / partly correct / incorrect /
 * similarity-based / unanswered, and one FeedbackRowDTO per question.
 */
public class ResultFeedbackDTO implements Serializable {

    /** Iteration 4 (WP-01): sent between client and server, so the class version is fixed. */
    private static final long serialVersionUID = 1L;

    private final String chapterId;
    private final String chapterTitle;
    private final double overallScore;
    private final String overallScoreText;
    private final String message;
    private final int correctCount;
    private final int partlyCorrectCount;
    private final int incorrectCount;
    private final int similarityCount;
    private final int unansweredCount;
    private final List<FeedbackRowDTO> rows;

    public ResultFeedbackDTO(String chapterId, String chapterTitle, double overallScore, String overallScoreText,
                             String message, int correctCount, int partlyCorrectCount, int incorrectCount,
                             int similarityCount, int unansweredCount, List<FeedbackRowDTO> rows) {
        this.chapterId = chapterId;
        this.chapterTitle = chapterTitle;
        this.overallScore = overallScore;
        this.overallScoreText = overallScoreText;
        this.message = message;
        this.correctCount = correctCount;
        this.partlyCorrectCount = partlyCorrectCount;
        this.incorrectCount = incorrectCount;
        this.similarityCount = similarityCount;
        this.unansweredCount = unansweredCount;
        this.rows = Collections.unmodifiableList(
                rows == null ? new ArrayList<FeedbackRowDTO>() : new ArrayList<FeedbackRowDTO>(rows));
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

    public String getOverallScoreText() {
        return overallScoreText;
    }

    public String getMessage() {
        return message;
    }

    public int getCorrectCount() {
        return correctCount;
    }

    public int getPartlyCorrectCount() {
        return partlyCorrectCount;
    }

    public int getIncorrectCount() {
        return incorrectCount;
    }

    public int getSimilarityCount() {
        return similarityCount;
    }

    public int getUnansweredCount() {
        return unansweredCount;
    }

    public List<FeedbackRowDTO> getRows() {
        return rows;
    }
}

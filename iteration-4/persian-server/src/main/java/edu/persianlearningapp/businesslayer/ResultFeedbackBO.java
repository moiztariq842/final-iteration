package edu.persianlearningapp.businesslayer;

import edu.persianlearningapp.dto.ExerciseResultDTO;
import edu.persianlearningapp.dto.FeedbackRowDTO;
import edu.persianlearningapp.dto.QuestionResultDTO;
import edu.persianlearningapp.dto.ResultFeedbackDTO;
import edu.persianlearningapp.dto.ResultStatus;

import java.util.ArrayList;
import java.util.List;

/**
 * Business Object for UC-12: View results and corrective feedback.
 *
 * It turns the evaluated attempt from UC-11 into display-ready feedback, so the screen has no
 * logic of its own and the presentation data can be tested without the user interface (NFR-MT-04):
 *   - the overall score and every question score, rounded by ONE rule (ScoreFormatter, SRS 6.3);
 *   - the learner's answer and the model answer for every question (FR-RF-03);
 *   - correct / partly correct / incorrect for the objective types (FR-RF-04), "similarity-based"
 *     plus the measure for translation and Persian typing (FR-RF-05, BR-13);
 *   - unanswered questions shown as "Not answered", never as wrong answers (FR-RF-06).
 * It reads the result only and changes nothing (BR-12). Results are not stored (FR-RF-08).
 */
public class ResultFeedbackBO implements IResultFeedbackBO {

    static final String NOT_ANSWERED = "(جواب نہیں دیا گیا) — (Not answered)";

    private final ScoreFormatter formatter;

    public ResultFeedbackBO(ScoreFormatter formatter) {
        if (formatter == null) {
            throw new IllegalArgumentException("Score formatter is required.");
        }
        this.formatter = formatter;
    }

    @Override
    public ResultFeedbackDTO buildFeedback(ExerciseResultDTO result) throws BusinessException {
        if (result == null || result.getQuestionResults().isEmpty()) {
            throw new BusinessException("result",
                    "دکھانے کے لیے کوئی مکمل نتیجہ موجود نہیں۔ (There is no completed result to show.)");  // BR-16
        }
        int correct = 0;
        int partly = 0;
        int incorrect = 0;
        int similarity = 0;
        int unanswered = 0;
        List<FeedbackRowDTO> rows = new ArrayList<FeedbackRowDTO>();
        for (QuestionResultDTO question : result.getQuestionResults()) {
            switch (question.getStatus()) {
                case CORRECT:
                    correct++;
                    break;
                case PARTLY_CORRECT:
                    partly++;
                    break;
                case INCORRECT:
                    incorrect++;
                    break;
                case SIMILARITY:
                    similarity++;
                    break;
                default:
                    unanswered++;
            }
            rows.add(toRow(question));
        }
        return new ResultFeedbackDTO(result.getChapterId(), result.getChapterTitle(), result.getOverallScore(),
                formatter.format(result.getOverallScore()), messageFor(result.getOverallScore()),
                correct, partly, incorrect, similarity, unanswered, rows);
    }

    private FeedbackRowDTO toRow(QuestionResultDTO question) {
        String learnerAnswer = question.getStatus() == ResultStatus.UNANSWERED || question.getLearnerAnswer() == null
                ? NOT_ANSWERED : question.getLearnerAnswer();
        return new FeedbackRowDTO(question.getPosition(), question.getExerciseType().getDisplayLabel(),
                question.getPrompt(), learnerAnswer, question.getModelAnswer(), formatter.format(question.getScore()),
                question.getStatus(), question.getStatus().getDisplayLabel(),
                question.getSimilarityType().getDisplayLabel(), question.getDetails());
    }

    /** A short, encouraging message for the learner (NFR-US-01). */
    String messageFor(double overallScore) {
        if (overallScore >= 90.0) {
            return "شاباش! بہترین کارکردگی۔ — Excellent work!";
        }
        if (overallScore >= 70.0) {
            return "بہت خوب! آپ اچھی طرح سیکھ رہے ہیں۔ — Well done, you are learning well.";
        }
        if (overallScore >= 50.0) {
            return "اچھی کوشش! نیچے دیے گئے ماڈل جوابات دیکھیں۔ — Good effort. Review the model answers below.";
        }
        return "ہمت نہ ہاریں! باب دوبارہ پڑھیں اور پھر کوشش کریں۔ — Keep practising: read the chapter again and retry.";
    }
}

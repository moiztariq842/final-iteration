package edu.persianlearningapp.businesslayer;

import java.util.List;

/**
 * The overall exercise score of SRS 6.3 (UC-11): every question has the same weight, so the
 * overall percentage is the plain average of the unrounded question percentages, including the
 * zero of every unanswered question (FR-EA-13, BR-09). Rounding happens only for display (UC-12).
 */
public class OverallScoreCalculator {

    /** @return sum of question scores / number of configured questions; 0 for an empty list */
    public double overallScore(List<Double> questionScores) {
        if (questionScores == null || questionScores.isEmpty()) {
            return 0.0;
        }
        double sum = 0.0;
        for (Double score : questionScores) {
            sum += score == null ? 0.0 : score;
        }
        return Math.max(0.0, Math.min(100.0, sum / questionScores.size()));   // BR-10
    }
}

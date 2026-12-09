package edu.persianlearningapp.businesslayer;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * The ONE display rounding rule of SRS 6.3 (UC-12): a score is rounded half-up to one decimal place
 * and shown as a percentage, without a useless ".0" (so 100 -> "100%", 66.666 -> "66.7%",
 * 72.25 -> "72.3%"). It is used only for display; every calculation uses the unrounded values.
 */
public class ScoreFormatter {

    public String format(double score) {
        double safe = Double.isNaN(score) ? 0.0 : Math.max(0.0, Math.min(100.0, score));   // BR-10
        BigDecimal rounded = BigDecimal.valueOf(safe).setScale(1, RoundingMode.HALF_UP).stripTrailingZeros();
        return rounded.toPlainString() + "%";
    }
}

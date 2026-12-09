package edu.persianlearningapp.businesslayer;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * UC-12 the one display rounding rule (SRS 6.3) - unit tests (Moiz Tariq, 24F-3042).
 * Half-up to one decimal place, shown as a percentage, no useless ".0", always within 0..100.
 */
class ScoreFormatterTest {

    private final ScoreFormatter formatter = new ScoreFormatter();

    @Test
    void wholeNumbers_haveNoDecimal() {
        assertEquals("100%", formatter.format(100.0));
        assertEquals("0%", formatter.format(0.0));
        assertEquals("50%", formatter.format(50.0));
    }

    @Test
    void scores_areRoundedHalfUpToOneDecimal() {
        assertEquals("66.7%", formatter.format(200.0 / 3));
        assertEquals("33.3%", formatter.format(100.0 / 3));
        assertEquals("72.3%", formatter.format(72.25));
        assertEquals("72.2%", formatter.format(72.24));
    }

    @Test
    void almostWholeNumbers_roundToTheWholeNumber() {
        assertEquals("100%", formatter.format(99.96));
        assertEquals("88%", formatter.format(87.99));
    }

    @Test
    void scoresOutsideTheRange_areShownWithinZeroTo100() {
        assertEquals("100%", formatter.format(100.0000001));                                     // BR-10
        assertEquals("0%", formatter.format(-0.5));
        assertEquals("0%", formatter.format(Double.NaN));
    }
}

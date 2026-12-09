package edu.persianlearningapp.businesslayer;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Iteration 3 common - text normalization of SRS 6.1 (shared by UC-09 and UC-11).
 * Covers Unicode normalization, diacritics, elongation, Arabic/Persian letter forms, whitespace
 * and punctuation (SRS 14), and that nothing else is changed.
 */
class PersianTextNormalizerTest {

    private final PersianTextNormalizer normalizer = new PersianTextNormalizer();

    @Test
    void nullAndBlankText_becomeEmpty() {
        assertEquals("", normalizer.normalize(null));
        assertEquals("", normalizer.normalize("   \t\n "));
        assertTrue(normalizer.tokenize("  ").isEmpty());
    }

    @Test
    void unicodeNormalization_turnsPresentationFormsIntoNormalLetters() {
        // "ﻛﺘﺎﺏ" written with Arabic presentation-form characters is the same word as "کتاب"
        assertEquals(normalizer.normalize("کتاب"), normalizer.normalize("ﻛﺘﺎﺏ"));
    }

    @Test
    void diacritics_areRemoved() {
        assertEquals("کتاب", normalizer.normalize("کِتابْ"));                       // zer and sukun
        assertEquals("سلام", normalizer.normalize("سَلامٌ"));                     // zabar and tanwin
    }

    @Test
    void elongationMark_isRemoved() {
        assertEquals("سلام", normalizer.normalize("ســـلام"));
    }

    @Test
    void arabicYehAndKaf_becomePersianForms() {
        assertEquals("کتابی", normalizer.normalize("كتابي"));                       // Arabic ك and ي
        assertEquals(normalizer.normalize("کتابی"), normalizer.normalize("كتابى"));  // alef maksura
    }

    @Test
    void arabicIndicDigits_becomePersianDigits() {
        assertEquals("۱۲۳", normalizer.normalize("١٢٣"));
    }

    @Test
    void spaces_areTrimmedAndCollapsed_andZeroWidthNonJoinerCountsAsSpace() {
        assertEquals("من به مدرسه می روم", normalizer.normalize("  من   به\tمدرسه\nمی‌روم  "));
    }

    @Test
    void punctuation_isIgnoredOnBothSides() {
        assertEquals("سلام دوست من", normalizer.normalize("«سلام، دوست من!»"));
        assertEquals(normalizer.normalize("خوبی؟"), normalizer.normalize("خوبی"));
        assertEquals("هلو", normalizer.normalize("هلو..."));
    }

    @Test
    void latinLetters_ignoreUpperAndLowerCase() {
        assertEquals("book", normalizer.normalize("Book"));
    }

    @Test
    void normalization_doesNotChangeDifferentWordsOrSpelling() {
        assertTrue(!normalizer.normalize("کتاب").equals(normalizer.normalize("کتب")));   // no spelling correction
        assertTrue(!normalizer.normalize("خانه").equals(normalizer.normalize("منزل")));  // no synonyms
    }

    @Test
    void tokenize_splitsTheNormalizedTextIntoWords() {
        assertEquals(Arrays.asList("من", "کتاب", "دارم"), normalizer.tokenize(" من،  کتاب  دارم. "));
        assertEquals(Collections.emptyList(), normalizer.tokenize("؟!"));
    }

    @Test
    void sameInput_alwaysGivesTheSameOutput() {
        String text = "مَن كتابي دارمـــ!";
        assertEquals(normalizer.normalize(text), normalizer.normalize(text));                // NFR-RL-03
    }
}

package edu.persianlearningapp.businesslayer;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * The text normalization rules of SRS 6.1, applied in the same order to the learner's answer
 * and to every accepted answer, so the comparison is fair and repeatable (NFR-RL-03):
 *
 *   1. Unicode normalization form NFKC (also turns Arabic presentation forms into normal letters);
 *   2. remove optional diacritics (all combining marks, e.g. zabar, zer, pesh, tanwin, shadda)
 *      and the elongation mark (tatweel);
 *   3. canonical Persian letters: Arabic ي and ى become Persian ی, Arabic ك becomes Persian ک,
 *      and Arabic-Indic digits become Persian digits;
 *   4. + 5. every kind of space (also the zero-width non-joiner) becomes one normal space,
 *      repeated spaces become one, and spaces at both ends are removed;
 *   6. punctuation (Persian, Arabic and Latin, e.g. ، ؛ ؟ « » . ! ?) is ignored on both sides.
 * Latin letters are also compared without upper/lower case.
 *
 * It never translates, replaces words with synonyms or corrects spelling.
 */
public class PersianTextNormalizer implements ITextNormalizer {

    private static final char ARABIC_YEH = 'ي';            // ي
    private static final char ALEF_MAKSURA = 'ى';          // ى
    private static final char PERSIAN_YEH = 'ی';           // ی
    private static final char ARABIC_KAF = 'ك';            // ك
    private static final char PERSIAN_KAF = 'ک';           // ک
    private static final char TATWEEL = 'ـ';               // ـ (elongation)
    private static final char ZERO_WIDTH_NON_JOINER = '‌';
    private static final char ZERO_WIDTH_JOINER = '‍';
    private static final char ARABIC_INDIC_ZERO = '٠';
    private static final char PERSIAN_ZERO = '۰';

    @Override
    public String normalize(String text) {
        if (text == null) {
            return "";
        }
        String unicode = Normalizer.normalize(text, Normalizer.Form.NFKC);               // rule 1
        StringBuilder out = new StringBuilder(unicode.length());
        boolean pendingSpace = false;
        for (int i = 0; i < unicode.length(); i++) {
            char c = canonical(unicode.charAt(i));                                         // rule 3
            if (isIgnorable(c)) {                                                          // rule 2
                continue;
            }
            if (isSpace(c) || isPunctuation(c)) {                                          // rules 4, 5, 6
                pendingSpace = out.length() > 0;
                continue;
            }
            if (pendingSpace) {
                out.append(' ');
                pendingSpace = false;
            }
            out.append(c);
        }
        return out.toString().toLowerCase(Locale.ROOT);
    }

    @Override
    public List<String> tokenize(String text) {
        String normalized = normalize(text);
        if (normalized.isEmpty()) {
            return Collections.emptyList();
        }
        return new ArrayList<String>(Arrays.asList(normalized.split(" ")));
    }

    private static char canonical(char c) {
        if (c == ARABIC_YEH || c == ALEF_MAKSURA) {
            return PERSIAN_YEH;
        }
        if (c == ARABIC_KAF) {
            return PERSIAN_KAF;
        }
        if (c >= ARABIC_INDIC_ZERO && c <= ARABIC_INDIC_ZERO + 9) {
            return (char) (PERSIAN_ZERO + (c - ARABIC_INDIC_ZERO));
        }
        return c;
    }

    /** Diacritics, the elongation mark and the zero-width joiner change no base letter. */
    private static boolean isIgnorable(char c) {
        return c == TATWEEL || c == ZERO_WIDTH_JOINER || Character.getType(c) == Character.NON_SPACING_MARK;
    }

    private static boolean isSpace(char c) {
        return c == ZERO_WIDTH_NON_JOINER || Character.isWhitespace(c) || Character.isSpaceChar(c);
    }

    private static boolean isPunctuation(char c) {
        switch (Character.getType(c)) {
            case Character.CONNECTOR_PUNCTUATION:
            case Character.DASH_PUNCTUATION:
            case Character.START_PUNCTUATION:
            case Character.END_PUNCTUATION:
            case Character.INITIAL_QUOTE_PUNCTUATION:
            case Character.FINAL_QUOTE_PUNCTUATION:
            case Character.OTHER_PUNCTUATION:
                return true;
            default:
                return false;
        }
    }
}

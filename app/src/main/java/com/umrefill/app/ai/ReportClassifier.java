package com.umrefill.app.ai;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.umrefill.app.data.entity.PointStatus;

import java.util.Locale;

/**
 * FR6.2: suggests a status from the free-text note of a report.
 * Owner: data/AI lead. Add unit tests in app/src/test as you build it.
 */
public final class ReportClassifier {

    // English and Bahasa Melayu keyword lists ordered by fault specificity.
    // Negated working phrases are checked under BROKEN before positive WORKING keywords.
    private static final String[] EMPTY_KEYWORDS = {
            "no water", "out of water", "ran out", "empty", "dry", "no more water",
            "tiada air", "takde air", "tak ada air", "kosong", "kering", "air habis", "habis"
    };

    private static final String[] DIRTY_KEYWORDS = {
            "dirty", "filthy", "unclean", "rust", "rusty", "smell", "smelly", "stink",
            "cloudy", "murky", "mold", "mould", "algae", "weird taste", "bad taste",
            "kotor", "karat", "berkarat", "bau", "berbau", "busuk", "keruh", "lumut",
            "kulat", "rasa pelik"
    };

    private static final String[] BROKEN_KEYWORDS = {
            "not working", "does not work", "doesn't work", "cannot use", "can't use",
            "broken", "faulty", "leak", "leaking", "leaks", "dripping", "drip",
            "damaged", "jammed", "stuck", "low pressure", "no power", "switched off",
            "out of order", "malfunction",
            "tidak berfungsi", "tak berfungsi", "tak boleh guna", "tidak boleh guna",
            "rosak", "bocor", "menitis", "pecah", "tekanan rendah", "perlahan",
            "tiada elektrik", "tutup", "sumbat", "tersumbat"
    };

    private static final String[] WORKING_KEYWORDS = {
            "working", "works", "available", "fixed", "repaired", "normal", "good",
            "fine", "ok", "okay", "cold water", "refilled",
            "berfungsi", "tersedia", "elok", "baik", "lancar", "sudah baiki", "dah baiki"
    };

    private ReportClassifier() {}

    /** Returns one of PointStatus, or null when no suggestion. */
    @Nullable
    public static String suggestStatus(@Nullable String note) {
        if (note == null) {
            return null;
        }
        String normalized = normalizeText(note);
        if (normalized.isEmpty()) {
            return null;
        }

        if (matchesAny(normalized, DIRTY_KEYWORDS)) {
            return PointStatus.DIRTY;
        }
        if (matchesAny(normalized, EMPTY_KEYWORDS)) {
            return PointStatus.EMPTY;
        }
        if (matchesAny(normalized, BROKEN_KEYWORDS)) {
            return PointStatus.BROKEN;
        }
        if (matchesAny(normalized, WORKING_KEYWORDS)) {
            return PointStatus.WORKING;
        }
        return null;
    }

    /**
     * Lowercases the input and collapses punctuation and whitespace into single spaces
     * so multi-word phrases match reliably regardless of punctuation.
     */
    @NonNull
    private static String normalizeText(@NonNull String raw) {
        String lower = raw.toLowerCase(Locale.ROOT);
        StringBuilder sb = new StringBuilder(lower.length());
        boolean lastWasSpace = true;
        for (int i = 0; i < lower.length(); i++) {
            char c = lower.charAt(i);
            if ((c >= 'a' && c <= 'z') || (c >= '0' && c <= '9') || c == '\'') {
                sb.append(c);
                lastWasSpace = false;
            } else if (!lastWasSpace) {
                sb.append(' ');
                lastWasSpace = true;
            }
        }
        int len = sb.length();
        if (len > 0 && sb.charAt(len - 1) == ' ') {
            sb.setLength(len - 1);
        }
        return sb.toString();
    }

    private static boolean matchesAny(@NonNull String normalized, @NonNull String[] phrases) {
        for (String phrase : phrases) {
            if (containsWholePhrase(normalized, phrase)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Checks that the target phrase appears bounded by string edges or spaces,
     * preventing false matches inside longer words (e.g. "ok" inside "broken").
     */
    private static boolean containsWholePhrase(@NonNull String text, @NonNull String phrase) {
        int start = 0;
        while (start <= text.length() - phrase.length()) {
            int idx = text.indexOf(phrase, start);
            if (idx < 0) {
                return false;
            }
            boolean leftBoundary = (idx == 0) || (text.charAt(idx - 1) == ' ');
            int endIdx = idx + phrase.length();
            boolean rightBoundary = (endIdx == text.length()) || (text.charAt(endIdx) == ' ');
            if (leftBoundary && rightBoundary) {
                return true;
            }
            start = idx + 1;
        }
        return false;
    }
}
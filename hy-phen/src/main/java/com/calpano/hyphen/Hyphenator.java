package com.calpano.hyphen;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/**
 * Says where words of a language may be broken at the end of a line, by the patterns of TeX.
 *
 * <p>There is one for each language, such as {@link German#hyphenator()}. It never changes, so threads can share it.
 *
 * <p>Letters with accents have to be single characters, as is usual: Unicode's form NFC. In other text no accent is
 * separated from its letter, but fewer patterns apply.
 */
public final class Hyphenator {

    /** U+00AD, which is only seen where a line is broken at it. */
    public static final char SOFT_HYPHEN = '\u00ad';

    private static final int[] NONE = {};

    private final Patterns patterns;
    private final int start;
    private final int end;
    private final Map<String, int[]> exceptions;

    Hyphenator(Patterns patterns, int start, int end) {
        this(patterns, start, end, Map.of());
    }

    private Hyphenator(Patterns patterns, int start, int end, Map<String, int[]> exceptions) {
        this.patterns = patterns;
        this.start = start;
        this.end = end;
        this.exceptions = exceptions;
    }

    /**
     * The same, but with at least so many letters before the first and after the last hyphen of a word. Less than what
     * is usual for the language, which is 2 or 3, gives breaks that its patterns are not made for.
     */
    public Hyphenator withMinimum(int start, int end) {
        if (start < 1 || end < 1) {
            throw new IllegalArgumentException("at least one letter has to stay");
        }
        return new Hyphenator(patterns, start, end, exceptions);
    }

    /**
     * The same, but with words that are broken only where they have a hyphen here, such as {@code "Ur-instinkt"}, or not
     * at all, such as {@code "Calpano"}. Upper and lower case are the same. Other forms of a word are other words.
     */
    public Hyphenator withExceptions(String... words) {
        Map<String, int[]> all = new HashMap<>(exceptions);
        for (String word : words) {
            StringBuilder letters = new StringBuilder();
            int[] points = new int[word.length()];
            int count = 0;
            for (int i = 0; i < word.length(); i++) {
                if (word.charAt(i) == '-') {
                    points[count++] = letters.length();
                } else {
                    letters.append(small(word.charAt(i)));
                }
            }
            all.put(letters.toString(), Arrays.copyOf(points, count));
        }
        return new Hyphenator(patterns, start, end, all);
    }

    /**
     * Where a single word may be broken: before the characters with these indices, in ascending order.
     *
     * @param word without punctuation; for text, see {@link #textPoints}
     */
    public int[] points(String word) {
        int length = word.length();
        if (length < start + end) {
            return NONE;
        }
        StringBuilder dotted = new StringBuilder(length + 2).append('.');
        for (int i = 0; i < length; i++) {
            dotted.append(small(word.charAt(i)));
        }
        int[] exception = exceptions.isEmpty() ? null : exceptions.get(dotted.substring(1));
        byte[] numbers = exception == null ? patterns.numbers(dotted.append('.').toString()) : null;
        int first = after(word, 0, start);
        int last = before(word, length, end);
        int[] points = new int[length];
        int count = 0;
        for (int i = first; i <= last; i++) {
            boolean point = exception == null ? (numbers[i + 1] & 1) == 1 : Arrays.binarySearch(exception, i) >= 0;
            if (point && !continues(word.charAt(i))) {
                points[count++] = i;
            }
        }
        return count == 0 ? NONE : Arrays.copyOf(points, count);
    }

    /**
     * Where the words of a text may be broken: before the characters with these indices, in ascending order. A line that
     * is broken there needs a hyphen, so those after a hyphen or space of the text are not among them.
     *
     * <p>These stay whole: words that have soft hyphens already, as their author knew better, and what is no word, such
     * as web and mail addresses, names of files, and identifiers with digits or underscores.
     */
    public int[] textPoints(String text) {
        int[] points = new int[16];
        int count = 0;
        int length = text.length();
        int at = 0;
        while (at < length) {
            if (space(text.charAt(at))) {
                at++;
                continue;
            }
            int to = at;
            while (to < length && !space(text.charAt(to))) {
                to++;
            }
            if (!technical(text, at, to)) {
                while (at < to) {
                    int wordEnd = at;
                    boolean whole = false;
                    while (wordEnd < to && inWord(text, wordEnd, at, to)) {
                        whole |= text.charAt(wordEnd++) == SOFT_HYPHEN;
                    }
                    if (wordEnd == at) {
                        at++;
                        continue;
                    }
                    if (!whole) {
                        int[] found = points(text.substring(at, wordEnd));
                        if (count + found.length > points.length) {
                            points = Arrays.copyOf(points, 2 * (count + found.length));
                        }
                        for (int point : found) {
                            points[count++] = at + point;
                        }
                    }
                    at = wordEnd;
                }
            }
            at = to;
        }
        return Arrays.copyOf(points, count);
    }

    /** The text with a {@link #SOFT_HYPHEN} at each of its {@link #textPoints}, for browsers and others that break lines. */
    public String hyphenate(String text) {
        return insert(text, textPoints(text), String.valueOf(SOFT_HYPHEN));
    }

    /** The text with something else than a soft hyphen at each of its {@link #textPoints}, such as {@code "&shy;"}. */
    public String hyphenate(String text, String hyphen) {
        return insert(text, textPoints(text), hyphen);
    }

    /** The text without soft hyphens, for searching, comparing and copying. */
    public static String withoutSoftHyphens(String text) {
        return text.indexOf(SOFT_HYPHEN) < 0 ? text : text.replace(String.valueOf(SOFT_HYPHEN), "");
    }

    private static String insert(String text, int[] points, String hyphen) {
        if (points.length == 0) {
            return text;
        }
        StringBuilder out = new StringBuilder(text.length() + points.length * hyphen.length());
        int from = 0;
        for (int point : points) {
            out.append(text, from, point).append(hyphen);
            from = point;
        }
        return out.append(text, from, text.length()).toString();
    }

    /** One character for one character, so that indices stay. */
    private static char small(char c) {
        return c == '\u2019' ? '\'' : Character.toLowerCase(c);
    }

    /** Whether these characters, which have no space, are something else than words with punctuation. */
    private static boolean technical(String text, int from, int to) {
        for (int i = from; i < to; i++) {
            char c = text.charAt(i);
            if (c == '@' || c == '_' || c == '\\' || c >= '0' && c <= '9' && beside(text, i, from, to)
                    || (c == '.' || c == ':' || c == '/') && i > from && i + 1 < to && text.charAt(i + 1) == '/'
                    || c == '.' && i > from && i + 1 < to
                            && letter(text.charAt(i - 1)) && letter(text.charAt(i + 1))) {
                return true;
            }
        }
        return false;
    }

    private static boolean beside(String text, int i, int from, int to) {
        return i > from && letter(text.charAt(i - 1)) || i + 1 < to && letter(text.charAt(i + 1));
    }

    private boolean inWord(String text, int i, int from, int to) {
        char c = text.charAt(i);
        if (c == '\'' || c == '\u2019') {
            // French and Italian have patterns for it. Elsewhere it ends a word, and never is it a quotation mark.
            return patterns.hasLetter('\'') && i > from && i + 1 < to && letter(text.charAt(i + 1));
        }
        return letter(c) || c == SOFT_HYPHEN || i > from && accent(c);
    }

    /** Whether it belongs to the character before it: an accent, or the second half of a pair. */
    private static boolean continues(char c) {
        return accent(c) || Character.isLowSurrogate(c);
    }

    private static boolean accent(char c) {
        return c >= '\u0300' && c <= '\u036f';
    }

    /**
     * Whether it is a letter, or may be one of a script that has no patterns here. Not {@code Character.isLetter}, which
     * knows only A to Z in J2CL.
     */
    private static boolean letter(char c) {
        return c >= 'a' && c <= 'z' || c >= 'A' && c <= 'Z'
                || c >= '\u00c0' && c != '\u00d7' && c != '\u00f7' && !accent(c)
                        && !(c >= '\u2000' && c <= '\u2bff') && !(c >= '\u3000' && c <= '\u303f')
                        && !(c >= '\ud800' && c <= '\uf8ff') && c < '\ufe00';
    }

    private static int after(String word, int at, int letters) {
        while (at < word.length() && letters > 0) {
            at++;
            while (at < word.length() && continues(word.charAt(at))) {
                at++;
            }
            letters--;
        }
        return at;
    }

    private static int before(String word, int at, int letters) {
        while (at > 0 && letters > 0) {
            at--;
            while (at > 0 && continues(word.charAt(at))) {
                at--;
            }
            letters--;
        }
        return at;
    }

    private static boolean space(char c) {
        return c <= ' ' || c == '\u00a0' || c >= '\u2000' && c <= '\u200b' || c == '\u2028' || c == '\u2029'
                || c == '\u202f' || c == '\u3000' || c == '\ufffc';
    }
}

package com.calpano.hyphen;

import static com.google.common.truth.Truth.assertThat;
import static com.google.common.truth.Truth.assertWithMessage;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Compares the automata with TeX's files, applied in the simplest way: by looking up each part of a word in a map. */
class PatternsTest {

    @ParameterizedTest
    @CsvSource({"de-1996,de", "en-us,en", "en-gb,en-GB", "fr,fr", "es,es", "it,it", "nl,nl", "pt,pt",
            "bg,bg", "cs,cs", "da,da", "et,et", "el-monoton,el", "ga,ga", "hr,hr", "lt,lt", "pl,pl", "sk,sk", "sl,sl"})
    void givesTheSameAsTexsFiles(String file, String tag) throws IOException {
        String tex;
        try (InputStream in = PatternsTest.class.getResourceAsStream("/patterns/hyph-" + file + ".tex")) {
            tex = new String(in.readAllBytes(), StandardCharsets.UTF_8).replaceAll("%.*", "");
            // Greek has letters in two encodings, and several apostrophes.
            tex = Normalizer.normalize(tex, Normalizer.Form.NFC).replaceAll("[\u2019\u02bc\u1fbd\u1fbf]", "'");
        }
        Map<String, int[]> patterns = new HashMap<>();
        for (String pattern : words(tex, "patterns")) {
            String letters = pattern.replaceAll("[0-9]", "");
            int[] numbers = new int[letters.length() + 1];
            int at = 0;
            for (char c : pattern.toCharArray()) {
                if (Character.isDigit(c)) {
                    numbers[at] = c - '0';
                } else {
                    at++;
                }
            }
            patterns.put(letters, numbers);
        }
        Map<String, int[]> exceptions = new HashMap<>();
        for (String word : words(tex.toLowerCase(Locale.ROOT), "hyphenation")) {
            List<Integer> points = new ArrayList<>();
            for (int i = 0; i < word.length(); i++) {
                if (word.charAt(i) == '-') {
                    points.add(i - points.size());
                }
            }
            exceptions.put(word.replace("-", ""), points.stream().mapToInt(i -> i).toArray());
        }

        // Each pattern as a word, alone and with others around it, and random ones: so every pattern has to be there.
        Random random = new Random(1);
        List<String> letters = patterns.keySet().stream().map(it -> it.replace(".", "")).filter(it -> !it.contains("-"))
                .sorted().toList();
        Set<String> words = new HashSet<>(exceptions.keySet());
        for (String word : letters) {
            words.add(word);
            words.add(word + letters.get(random.nextInt(letters.size())));
            words.add(letters.get(random.nextInt(letters.size())) + word + letters.get(random.nextInt(letters.size())));
        }
        Hyphenator hyphenator = Languages.hyphenator(tag).withMinimum(1, 1);
        for (String word : words) {
            int[] expected = exceptions.containsKey(word) ? exceptions.get(word) : points(word, patterns);
            assertWithMessage(word).that(hyphenator.points(word)).isEqualTo(expected);
        }
        assertThat(words.size()).isAtLeast(2 * letters.size());
    }

    private static int[] points(String word, Map<String, int[]> patterns) {
        String dotted = "." + word + ".";
        int[] highest = new int[dotted.length() + 1];
        for (int from = 0; from < dotted.length(); from++) {
            for (int to = from + 1; to <= dotted.length(); to++) {
                int[] numbers = patterns.get(dotted.substring(from, to));
                for (int i = 0; numbers != null && i < numbers.length; i++) {
                    highest[from + i] = Math.max(highest[from + i], numbers[i]);
                }
            }
        }
        int[] points = new int[word.length()];
        int count = 0;
        for (int i = 1; i < word.length(); i++) {
            if (highest[i + 1] % 2 == 1) {
                points[count++] = i;
            }
        }
        return Arrays.copyOf(points, count);
    }

    private static List<String> words(String tex, String command) {
        List<String> words = new ArrayList<>();
        Matcher matcher = Pattern.compile("\\\\" + command + "\\s*\\{([^}]*)}").matcher(tex);
        while (matcher.find()) {
            words.addAll(Arrays.asList(matcher.group(1).trim().split("\\s+")));
        }
        return words;
    }
}

package com.calpano.hyphen;

/**
 * The hyphenation patterns of a language, as an automaton in strings that is read as it is. So a language needs no
 * time to load and no memory but for its strings.
 *
 * <p>The patterns are those of TeX: letters, with numbers between them, where a dot is the start or the end of a word.
 * A pattern applies wherever its letters occur. Between two letters, the highest number of all patterns counts: when it
 * is odd, the word may be broken there. See Franklin Mark Liang, Word Hy-phen-a-tion by Com-put-er, 1983.
 *
 * <p>The strings are made by tools/gen-patterns.py. Each character is a digit to the base 92, from '#' on; so all are
 * ASCII, which takes one byte on the JVM and in JavaScript, and in a file. A digit after another is less significant.
 *
 * <p>A node, of which the first is at 0, has
 * <ul>
 * <li>its output: 0 for none, up to {@link #SHORT_OUT} the number of an output plus one, or else two digits;
 * <li>its edges: twice the index of the letter in the alphabet, plus one for the last edge, where {@link #RARE} stands for
 * that number plus the next digit; then where it leads to: 0 to the node after this one, up to {@link #LEAF} to a node that has only an output, below {@link #NEAR} the same in two
 * digits, below {@link #FAR} to an address in two digits, else to one in three.
 * </ul>
 * An output has how many letters before the end of the match its numbers start, how many they are, and the numbers.
 */
final class Patterns {

    private static final int BASE = 92;
    private static final char FIRST = '#';
    private static final int SHORT_OUT = 86;
    private static final int RARE = 45;
    private static final int LEAF = 34;
    private static final int NEAR = LEAF + 1 + 5;
    private static final int FAR = BASE - 20;
    /** All parts but the last have 2^15 characters. */
    private static final int PART_BITS = 15;

    private final String alphabet;
    private final String outputs;
    private final String[] parts;

    Patterns(String alphabet, String outputs, String... parts) {
        this.alphabet = alphabet;
        this.outputs = outputs;
        this.parts = parts;
    }

    /** Whether it occurs in the patterns, as a small letter. */
    boolean hasLetter(char c) {
        return alphabet.indexOf(c) >= 0;
    }

    /**
     * The highest number before each character.
     *
     * @param word in small letters, with a dot before and after it
     */
    byte[] numbers(String word) {
        int length = word.length();
        int[] letters = new int[length];
        for (int i = 0; i < length; i++) {
            letters[i] = alphabet.indexOf(word.charAt(i));
        }
        byte[] numbers = new byte[length + 1];
        for (int start = 0; start < length; start++) {
            match(letters, start, numbers);
        }
        return numbers;
    }

    private void match(int[] letters, int start, byte[] numbers) {
        int node = 0;
        for (int i = start; i < letters.length && letters[i] >= 0; i++) {
            int at = node + (digit(node) > SHORT_OUT ? 2 : 1);
            int edge = digit(at++);
            while ((edge >> 1 < RARE ? edge >> 1 : RARE + digit(at++)) != letters[i]) {
                if ((edge & 1) == 1) {
                    return;
                }
                int target = digit(at);
                at += target <= LEAF ? 1 : target < FAR ? 2 : 3;
                edge = digit(at++);
            }
            int target = digit(at++);
            if (target > 0 && target < NEAR) {
                apply(target <= LEAF ? target - 1 : LEAF + (target - LEAF - 1) * BASE + digit(at), i + 1, numbers);
                return;
            }
            node = target == 0 ? at
                    : target < FAR ? (target - NEAR) * BASE + digit(at)
                    : ((target - FAR) * BASE + digit(at)) * BASE + digit(at + 1);
            int output = digit(node);
            if (output > 0) {
                apply(output <= SHORT_OUT ? output - 1 : SHORT_OUT + (output - SHORT_OUT - 1) * BASE + digit(node + 1),
                        i + 1, numbers);
            }
        }
    }

    private void apply(int output, int end, byte[] numbers) {
        int at = value(2 * output) * BASE + value(2 * output + 1);
        int start = end - value(at);
        int count = value(at + 1);
        for (int k = 0; k < count; k++) {
            int number = value(at + 2 + k);
            if (number > numbers[start + k]) {
                numbers[start + k] = (byte) number;
            }
        }
    }

    private int value(int at) {
        return outputs.charAt(at) - FIRST;
    }

    private int digit(int at) {
        return parts[at >> PART_BITS].charAt(at & (1 << PART_BITS) - 1) - FIRST;
    }
}

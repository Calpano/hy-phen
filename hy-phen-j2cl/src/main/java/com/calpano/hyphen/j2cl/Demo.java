package com.calpano.hyphen.j2cl;

import com.calpano.hyphen.Languages;
import jsinterop.annotations.JsType;

/** What the demo page asks for. */
@JsType(namespace = "hyphen")
public final class Demo {

    private Demo() {}

    /**
     * The text with something at each place where a word may be broken.
     *
     * @param tag one of the languages that the page offers
     * @param exceptions words with hyphens where they may be broken, with spaces or commas between them
     */
    public static String hyphenate(String tag, String text, String exceptions, String hyphen) {
        String[] words = exceptions.replace(',', ' ').trim().split("\\s+");
        return Languages.hyphenator(tag).withExceptions(words).hyphenate(text, hyphen);
    }
}

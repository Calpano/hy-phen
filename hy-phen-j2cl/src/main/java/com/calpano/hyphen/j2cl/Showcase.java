package com.calpano.hyphen.j2cl;

import com.calpano.hyphen.Hyphenator;
import com.calpano.hyphen.Languages;
import com.calpano.hyphen.portabletext.HyphenateBlocks;
import com.calpano.portabletext.PortableText;
import jsinterop.annotations.JsType;

/** Hyphenates, for a comparison of JavaScript with the JVM. */
@JsType(namespace = "hyphen")
public final class Showcase {

    private Showcase() {}

    public static String text(String tag, String text) {
        return hyphenator(tag).hyphenate(text, "|");
    }

    public static String portableText(String tag, String json) {
        return PortableText.write(HyphenateBlocks.apply(PortableText.parse(json), hyphenator(tag)));
    }

    private static Hyphenator hyphenator(String tag) {
        return Languages.hyphenator(tag).withExceptions("Aus-nahme");
    }
}

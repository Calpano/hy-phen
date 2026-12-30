package com.calpano.hyphen.j2cl;

import static com.google.common.truth.Truth.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Writes the JVM's output, which {@code showcase.test.js} compares with the JavaScript's. */
class ShowcaseTest {

    /** The patterns themselves are words enough, and have all letters of the language. */
    @ParameterizedTest
    @ValueSource(strings = {"de-1996", "en-us", "en-gb", "fr", "es", "it", "nl", "pt",
            "bg", "cs", "da", "et", "el-monoton", "ga", "hr", "lt", "pl", "sk", "sl"})
    void writesTheJvmOutput(String tag) throws IOException {
        String tex = Files.readString(Path.of("../hy-phen/src/test/resources/patterns/hyph-" + tag + ".tex"));
        String text = tex.replaceAll("%.*", "").replaceAll("[0-9.]", "") + " Ausnahme ÜBERGRÖẞENTRÄGER L’ÉCOLE „Menü“–Menü×Menü \ud83c\udf89Menü menü.de menü2 me\u0301nu\u0308 Straße łódź слово ΕΛΛΗΝΙΚΆ Ελληνικός ŽLUŤOUČKÝ БЪЛГАРСКИ";
        Files.writeString(Path.of("target", tag + "-text.txt"), text);
        String output = Showcase.text(tag, text);
        assertThat(output.length()).isGreaterThan(text.length());
        Files.writeString(Path.of("target", tag + "-jvm.txt"), output);
    }

    @Test
    void writesTheJvmPortableText() throws IOException {
        Files.writeString(Path.of("target", "portable-text-jvm.txt"), Showcase.portableText("de",
                Files.readString(Path.of("src/test/js/portable-text.json"))));
    }
}

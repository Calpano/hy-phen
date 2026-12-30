package com.calpano.hyphen;

import static com.google.common.truth.Truth.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class HyphenatorTest {

    private static final Hyphenator GERMAN = German.hyphenator();

    private static String german(String text) {
        return GERMAN.hyphenate(text, "|");
    }

    @ParameterizedTest
    @CsvSource({
        "de,Silbentrennung,Sil|ben|tren|nung",
        "de,Donaudampfschifffahrt,Do|nau|dampf|schiff|fahrt",
        "de,Zucker,Zu|cker",
        "de,STRASSENBAHN,STRAS|SEN|BAHN",
        "de,Übergrößenträger,Über|grö|ßen|trä|ger",
        "en,hyphenation,hy|phen|ation",
        "en,associate,as|so|ciate",
        "en,project,project",
        "en-GB,university,uni|ver|sity",
        "fr,l’ordinateur,l’or|di|na|teur",
        "es,ordenador,or|de|na|dor",
        "it,dell'università,del|l'u|ni|ver|si|tà",
        "nl,lettergrepen,let|ter|gre|pen",
        "pt,computador,com|pu|ta|dor",
        "bg,библиотека,биб|ли|о|те|ка",
        "cs,počítač,po|čí|tač",
        "da,undervisning,un|der|vis|ning",
        "el,βιβλιοθήκη,βι|βλιο|θή|κη",
        "el,ΕΛΛΗΝΙΚΆ,ΕΛ|ΛΗ|ΝΙ|ΚΆ",
        "et,raamatukogu,raa|ma|tu|kogu",
        "ga,ollscoil,oll|scoil",
        "hr,računalo,ra|ču|na|lo",
        "lt,kompiuteris,kom|piu|te|ris",
        "pl,szczęście,szczę|ście",
        "sk,počítač,po|čí|tač",
        "sl,računalnik,ra|ču|nal|nik",
    })
    void knowsLanguages(String tag, String word, String expected) {
        assertThat(Languages.hyphenator(tag).hyphenate(word, "|")).isEqualTo(expected);
    }

    @Test
    void findsLanguagesByTag() {
        assertThat(Languages.hyphenator("de-AT")).isSameInstanceAs(GERMAN);
        assertThat(Languages.hyphenator("en_US")).isSameInstanceAs(AmericanEnglish.hyphenator());
        assertThat(Languages.hyphenator("en-AU")).isSameInstanceAs(BritishEnglish.hyphenator());
        assertThat(Languages.hyphenator("tlh")).isNull();
        assertThat(Languages.hyphenator("")).isNull();
    }

    @Test
    void hyphenatesTheWordsOfAText() {
        assertThat(german("„Silbentrennung“, (Silbentrennung)!\nDampfschiff-Trennung"))
                .isEqualTo("„Sil|ben|tren|nung“, (Sil|ben|tren|nung)!\nDampf|schiff-Tren|nung");
        assertThat(german("\ud83c\udf89Trennung\ud83c\udf89 …Trennung×Trennung–Menü"))
                .isEqualTo("\ud83c\udf89Tren|nung\ud83c\udf89 …Tren|nung×Tren|nung–Me|nü");
        assertThat(german("")).isEmpty();
        assertThat(german(" . ")).isEqualTo(" . ");
        assertThat(GERMAN.hyphenate("Trennung")).isEqualTo("Tren\u00adnung");
        assertThat(GERMAN.textPoints("am Trennung")).isEqualTo(new int[] {7});
    }

    @Test
    void leavesWhatIsNoWord() {
        for (String text : new String[] {"https://beispiel.de/silbentrennung", "www.silbentrennung.de", "silben@trennung.de",
                "silben_trennung", "silbentrennung.txt", "silbentrennung2", "C:\\silbentrennung"}) {
            assertThat(german(text)).isEqualTo(text);
        }
        assertThat(german("Silbentrennung/Trennung 2")).isEqualTo("Sil|ben|tren|nung/Tren|nung 2");
    }

    @Test
    void leavesWordsThatHaveSoftHyphens() {
        assertThat(german("Silben\u00adtrennung Trennung")).isEqualTo("Silben\u00adtrennung Tren|nung");
        String once = GERMAN.hyphenate("Silbentrennung ist schön");
        assertThat(GERMAN.hyphenate(once)).isEqualTo(once);
        assertThat(Hyphenator.withoutSoftHyphens(once)).isEqualTo("Silbentrennung ist schön");
    }

    @Test
    void exceptionsWin() {
        Hyphenator own = GERMAN.withExceptions("Silben-trennung", "Trennung").withExceptions("hy-phen");
        assertThat(own.hyphenate("SILBENTRENNUNG Trennung Trennungen Hyphen", "|")).isEqualTo("SILBEN|TRENNUNG Trennung Tren|nun|gen Hy|phen");
        assertThat(german("Trennung")).isEqualTo("Tren|nung");
    }

    @Test
    void keepsAMinimumOfLetters() {
        assertThat(GERMAN.withMinimum(4, 5).hyphenate("Silbentrennung", "|")).isEqualTo("Silben|trennung");
        assertThat(GERMAN.withMinimum(20, 20).points("Silbentrennung")).isEmpty();
        assertThrows(IllegalArgumentException.class, () -> GERMAN.withMinimum(0, 2));
    }

    @Test
    void neverSplitsACharacter() {
        String decomposed = "U\u0308bergro\u0308\u00dfentra\u0308ger e\u0301e\u0301e\u0301e\u0301 \ud835\udc00\ud835\udc00\ud835\udc00";
        for (String tag : new String[] {"de", "en", "en-GB", "fr", "es", "it", "nl", "pt",
                "bg", "cs", "da", "et", "el", "ga", "hr", "lt", "pl", "sk", "sl"}) {
            for (int point : Languages.hyphenator(tag).withMinimum(1, 1).textPoints(decomposed)) {
                char c = decomposed.charAt(point);
                assertThat(c >= '\u0300' && c <= '\u036f' || Character.isLowSurrogate(c)).isFalse();
            }
        }
    }
}

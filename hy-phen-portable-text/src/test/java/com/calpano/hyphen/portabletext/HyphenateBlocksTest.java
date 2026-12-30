package com.calpano.hyphen.portabletext;

import static com.google.common.truth.Truth.assertThat;

import com.calpano.hyphen.AmericanEnglish;
import com.calpano.hyphen.German;
import com.calpano.hyphen.Hyphenator;
import com.calpano.portabletext.Block;
import com.calpano.portabletext.Node;
import com.calpano.portabletext.PortableText;
import com.calpano.portabletext.Span;
import java.util.List;
import org.junit.jupiter.api.Test;

class HyphenateBlocksTest {

    private static final Hyphenator GERMAN = German.hyphenator();

    private static String german(String json) {
        return PortableText.write(HyphenateBlocks.apply(PortableText.parse(json), GERMAN)).replace("\u00ad", "|");
    }

    private static String same(String json) {
        return PortableText.write(PortableText.parse(json));
    }

    private static String block(String children) {
        return "[{\"_type\":\"block\",\"_key\":\"k\",\"style\":\"normal\",\"children\":[" + children + "],\"markDefs\":[],\"lang\":\"de\"}]";
    }

    private static String span(String text, String marks) {
        return "{\"_type\":\"span\",\"_key\":\"s\",\"text\":\"" + text + "\",\"marks\":[" + marks + "]}";
    }

    @Test
    void hyphenatesSpansAndKeepsAllElse() {
        assertThat(german(block(span("Die Silbentrennung.", "")))).isEqualTo(same(block(span("Die Sil|ben|tren|nung.", ""))));
    }

    @Test
    void seesWordsAcrossSpans() {
        assertThat(german(block(span("Silben", "\"strong\"") + "," + span("trennung", ""))))
                .isEqualTo(same(block(span("Sil|ben", "\"strong\"") + "," + span("|tren|nung", ""))));
        // on its own, the first span would be Tren|nung
        assertThat(german(block(span("Trennung", "") + "," + span("en", "\"em\""))))
                .isEqualTo(same(block(span("Tren|nun|g", "") + "," + span("en", "\"em\""))));
    }

    @Test
    void leavesCodeAlone() {
        String json = block(span("Silbentrennung", "\"code\"") + "," + span(" Silbentrennung", ""));
        assertThat(german(json)).isEqualTo(same(json.replace(" Silbentrennung", " Sil|ben|tren|nung")));
        String code = "[{\"_type\":\"code\",\"code\":\"Silbentrennung\",\"highlighted\":" + block(span("Silbentrennung", "")) + "}]";
        assertThat(german(code)).isEqualTo(same(code));
    }

    @Test
    void anObjectEndsAWord() {
        String image = "{\"_type\":\"image\",\"alt\":\"Silbentrennung\"}";
        assertThat(german(block(span("Silben", "") + "," + image + "," + span("Trennung", ""))))
                .isEqualTo(same(block(span("Sil|ben", "") + "," + image + "," + span("Tren|nung", ""))));
    }

    @Test
    void findsBlocksWithinObjects() {
        String table = "[{\"_type\":\"table\",\"rows\":[{\"cells\":[" + block(span("Silbentrennung", "")) + "]}]}]";
        assertThat(german(table)).isEqualTo(same(table.replace("Silbentrennung", "Sil|ben|tren|nung")));
    }

    @Test
    void takesTheHyphenatorOfEachBlock() {
        List<Node> nodes = List.of(Block.of("h1", Span.of("Silbentrennung")), Block.of("normal", Span.of("Hyphenation")));
        List<Node> out = HyphenateBlocks.apply(nodes, b -> b.styleOrNormal().equals("h1") ? null : AmericanEnglish.hyphenator());
        assertThat(PortableText.toPlainText(out)).isEqualTo("Silbentrennung\n\nHy\u00adphen\u00adation");
    }

    @Test
    void doingItTwiceChangesNothing() {
        List<Node> once = HyphenateBlocks.apply(PortableText.parse(block(span("Silben", "") + "," + span("trennung", ""))), GERMAN);
        assertThat(HyphenateBlocks.apply(once, GERMAN)).isEqualTo(once);
    }
}

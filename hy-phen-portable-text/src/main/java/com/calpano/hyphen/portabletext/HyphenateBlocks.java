package com.calpano.hyphen.portabletext;

import com.calpano.hyphen.Hyphenator;
import com.calpano.portabletext.Block;
import com.calpano.portabletext.Node;
import com.calpano.portabletext.ObjectNode;
import com.calpano.portabletext.PortableText;
import com.calpano.portabletext.Span;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Puts soft hyphens into the words of Portable Text, for renderers whose output breaks lines at them.
 *
 * <p>A word is seen as a whole, also where only a part of it is marked and so it is in several spans. Source code stays as
 * it is: spans with the mark {@code code}, and all in an object of the type {@code code}.
 */
public final class HyphenateBlocks {

    private static final String CODE = "code";

    private HyphenateBlocks() {}

    /** The same text with soft hyphens, also in the blocks within objects, such as the cells of a table. */
    public static List<Node> apply(List<? extends Node> nodes, Hyphenator hyphenator) {
        return apply(nodes, block -> hyphenator);
    }

    /**
     * The same, where the hyphenator depends on the block, such as on its language.
     *
     * @param hyphenators may answer null for a block that is to stay as it is, such as a heading
     */
    public static List<Node> apply(List<? extends Node> nodes, Function<Block, Hyphenator> hyphenators) {
        List<Node> out = new ArrayList<>(nodes.size());
        for (Node node : nodes) {
            out.add(node(node, hyphenators));
        }
        return out;
    }

    private static Node node(Node node, Function<Block, Hyphenator> hyphenators) {
        if (node instanceof Block block) {
            Hyphenator hyphenator = hyphenators.apply(block);
            List<Node> children = hyphenator == null ? block.children() : spans(block.children(), hyphenator);
            return block.withChildren(apply(children, hyphenators)).withMore(fields(block.more(), hyphenators));
        }
        if (node instanceof ObjectNode object && !object.type().equals(CODE)) {
            return new ObjectNode(object.type(), object.key(), fields(object.fields(), hyphenators));
        }
        return node;
    }

    private static List<Node> spans(List<Node> children, Hyphenator hyphenator) {
        // What is no text to hyphenate becomes a character that ends a word, so that all indices stay.
        StringBuilder text = new StringBuilder();
        for (Node child : children) {
            if (!(child instanceof Span span)) {
                text.append('\ufffc');
            } else if (span.marksOrNone().contains(CODE)) {
                for (int i = 0; i < span.text().length(); i++) {
                    text.append('\ufffc');
                }
            } else {
                text.append(span.text());
            }
        }
        int[] points = hyphenator.textPoints(text.toString());
        List<Node> out = new ArrayList<>(children.size());
        int next = 0;
        int at = 0;
        for (Node child : children) {
            if (!(child instanceof Span span)) {
                out.add(child);
                at++;
                continue;
            }
            StringBuilder changed = new StringBuilder();
            int from = 0;
            int length = span.text().length();
            // One between two spans goes to the start of the second.
            while (next < points.length && points[next] < at + length) {
                int point = points[next++] - at;
                changed.append(span.text(), from, point).append(Hyphenator.SOFT_HYPHEN);
                from = point;
            }
            out.add(changed.length() == 0 ? span : span.withText(changed.append(span.text(), from, length).toString()));
            at += length;
        }
        return out;
    }

    private static Map<String, Object> fields(Map<?, ?> fields, Function<Block, Hyphenator> hyphenators) {
        Map<String, Object> out = new LinkedHashMap<>();
        for (Map.Entry<?, ?> e : fields.entrySet()) {
            out.put((String) e.getKey(), value(e.getValue(), hyphenators));
        }
        return out;
    }

    private static Object value(Object value, Function<Block, Hyphenator> hyphenators) {
        if (value instanceof List<?> list) {
            List<Object> out = new ArrayList<>(list.size());
            for (Object it : list) {
                out.add(value(it, hyphenators));
            }
            return out;
        }
        if (value instanceof Map<?, ?> map) {
            List<Node> nodes = PortableText.nodes(List.of(map));
            return nodes.isEmpty() ? fields(map, hyphenators) : node(nodes.get(0), hyphenators);
        }
        return value instanceof Node node ? node(node, hyphenators) : value;
    }
}

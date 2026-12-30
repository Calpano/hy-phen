package com.calpano.hyphen;

/**
 * Finds the hyphenator for the tag of a language.
 *
 * <p>In JavaScript, using this class puts the patterns of all languages into the script. Who needs only some of them
 * should name their classes instead, such as {@link German}.
 */
public final class Languages {

    private Languages() {}

    /**
     * The hyphenator of a language, or {@code null} when there is none.
     *
     * @param tag as in HTML's {@code lang}: {@code de}, {@code de-AT} or {@code en-GB}. English is American in the United
     *     States and where no region is given, else British.
     */
    public static Hyphenator hyphenator(String tag) {
        String[] parts = tag.trim().toLowerCase().replace('_', '-').split("-");
        return switch (parts[0]) {
            case "bg" -> Bulgarian.hyphenator();
            case "cs" -> Czech.hyphenator();
            case "da" -> Danish.hyphenator();
            case "de" -> German.hyphenator();
            case "el" -> Greek.hyphenator();
            case "en" -> british(parts) ? BritishEnglish.hyphenator() : AmericanEnglish.hyphenator();
            case "es" -> Spanish.hyphenator();
            case "et" -> Estonian.hyphenator();
            case "fr" -> French.hyphenator();
            case "ga" -> Irish.hyphenator();
            case "hr" -> Croatian.hyphenator();
            case "it" -> Italian.hyphenator();
            case "lt" -> Lithuanian.hyphenator();
            case "nl" -> Dutch.hyphenator();
            case "pl" -> Polish.hyphenator();
            case "pt" -> Portuguese.hyphenator();
            case "sk" -> Slovak.hyphenator();
            case "sl" -> Slovenian.hyphenator();
            default -> null;
        };
    }

    private static boolean british(String[] parts) {
        for (int i = 1; i < parts.length; i++) {
            if (parts[i].length() == 2) {
                return !parts[i].equals("us");
            }
        }
        return false;
    }
}

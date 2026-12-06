package ru.vitamins.guide;

import java.util.Collections;
import java.util.Locale;
import java.util.Map;

/** Locale state shared by UI labels, collation and numeric formatting. */
public final class UiText {
    private static String language = "en";
    private static Map<String, String> english = Collections.emptyMap();
    private UiText() {}
    public static void configure(String value, Map<String, String> translations) {
        language = "ru".equals(value) ? "ru" : "en";
        english = translations;
    }
    public static String language() { return language; }
    public static Locale locale() { return "ru".equals(language) ? new Locale("ru") : Locale.ENGLISH; }
    public static String t(String value) { return "ru".equals(language) ? value : english.getOrDefault(value, value); }
    public static String asset(String name) { return "en".equals(language) ? name.replace(".json", ".en.json") : name; }
}

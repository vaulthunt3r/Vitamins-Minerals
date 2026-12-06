package ru.vitamins.guide;

import java.text.Collator;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class CatalogQuery {
    private CatalogQuery() {}

    public static List<Nutrient> select(List<Nutrient> catalog, String group, String query, boolean descending) {
        String needle = normalize(query);
        List<Nutrient> matches = new ArrayList<>();
        for (Nutrient item : catalog) {
            if (!group.equals("all") && !item.group.equals(group)) continue;
            String haystack = normalize(item.name + " " + item.code + " " + item.subtitle
                    + " " + String.join(" ", item.aliases));
            boolean found = true;
            for (String word : needle.split("\\s+")) {
                if (!haystack.contains(word)) { found = false; break; }
            }
            if (found) matches.add(item);
        }
        Collator collator = Collator.getInstance(UiText.locale());
        collator.setStrength(Collator.SECONDARY);
        matches.sort((a, b) -> {
            int result = naturalCompare(a.name, b.name, collator);
            if (result == 0) result = a.id.compareTo(b.id);
            return descending ? -result : result;
        });
        return matches;
    }

    // Treat Cyrillic vitamin abbreviations and Latin symbols alike. Keep words intact.
    private static String normalize(String value) {
        String text = value.toLowerCase(Locale.ROOT).replace('ё', 'е').trim();
        text = text.replaceAll("([bвб])\\s*([0-9]+)", "b$2");
        return text;
    }

    // B2 precedes B12; all ordinary names use the Russian collation rules.
    private static int naturalCompare(String a, String b, Collator collator) {
        String[] left = a.split("(?<=\\D)(?=\\d)|(?<=\\d)(?=\\D)");
        String[] right = b.split("(?<=\\D)(?=\\d)|(?<=\\d)(?=\\D)");
        for (int i = 0; i < Math.min(left.length, right.length); i++) {
            int compared;
            if (left[i].matches("[0-9]+") && right[i].matches("[0-9]+")) {
                compared = Integer.compare(Integer.parseInt(left[i]), Integer.parseInt(right[i]));
            } else compared = collator.compare(left[i], right[i]);
            if (compared != 0) return compared;
        }
        return Integer.compare(left.length, right.length);
    }
}

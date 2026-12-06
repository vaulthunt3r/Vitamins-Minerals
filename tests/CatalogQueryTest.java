package ru.vitamins.guide;

import java.util.Arrays;
import java.util.List;

public final class CatalogQueryTest {
    private static int checks;
    private static Nutrient item(String id, String code, String name, String group, String... aliases) {
        return new Nutrient(id, code, name, "", group, "", Arrays.asList(aliases), "", "");
    }
    public static void main(String[] args) {
        UiText.configure("ru", java.util.Collections.emptyMap());
        List<Nutrient> data = Arrays.asList(
            item("mg", "Mg", "Магний", "macro", "magnesium"),
            item("b12", "B12", "Витамин B12", "vitamin", "кобаламин"),
            item("fe", "Fe", "Железо", "micro"),
            item("b2", "B2", "Витамин B2", "vitamin", "рибофлавин"),
            item("b1", "B1", "Витамин B1", "vitamin", "тиамин"),
            item("vk", "K", "Витамин K", "vitamin"),
            item("k", "K", "Калий", "macro")
        );
        expect(data, "all", "", false, "b1,b2,b12,vk,fe,k,mg");
        expect(data, "all", "", true, "mg,k,fe,vk,b12,b2,b1");
        expect(data, "macro", "", false, "k,mg");
        expect(data, "micro", "", false, "fe");
        expect(data, "vitamin", "", false, "b1,b2,b12,vk");
        expect(data, "all", " Mg ", false, "mg");
        expect(data, "all", "МАГНИЙ", false, "mg");
        expect(data, "all", "кобал", false, "b12");
        expect(data, "all", "В12", false, "b12");
        expect(data, "all", "Б 12", false, "b12");
        expect(data, "all", "витамин в12", false, "b12");
        expect(data, "vitamin", "Mg", false, "");
        expect(data, "all", "несуществующее", false, "");
        expect(data, "all", "   ", false, "b1,b2,b12,vk,fe,k,mg");
        expect(data, "all", "K", false, "vk,k");
        if (!data.get(0).id.equals("mg")) throw new AssertionError("Query mutated source order");
        System.out.println("CatalogQuery: " + checks + " checks passed; source order preserved.");
    }
    private static void expect(List<Nutrient> data, String group, String query, boolean desc, String expected) {
        List<Nutrient> actual = CatalogQuery.select(data, group, query, desc);
        String joined = String.join(",", actual.stream().map(item -> item.id).toArray(String[]::new));
        if (!expected.equals(joined)) throw new AssertionError(query + ": expected " + expected + ", got " + joined);
        checks++;
    }
}

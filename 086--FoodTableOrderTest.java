package ru.vitamins.guide;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public final class FoodTableOrderTest {
    private static int checks;
    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
        checks++;
    }
    private static FoodTableOrder.Entry value(int id, double min, double max) { return new FoodTableOrder.Entry(id, min, max); }
    private static FoodTableOrder.Entry unknown(int id) { return value(id, Double.NaN, Double.NaN); }
    private static String ids(List<FoodTableOrder.Entry> rows) {
        StringBuilder result = new StringBuilder();
        for (FoodTableOrder.Entry row : rows) { if (result.length() > 0) result.append(','); result.append(row.sourceIndex); }
        return result.toString();
    }
    public static void main(String[] args) {
        UiText.configure("ru", java.util.Collections.emptyMap());
        List<FoodTableOrder.Entry> source = Collections.unmodifiableList(Arrays.asList(
                unknown(0), value(1, 5, 5), value(2, 10, 10), unknown(3), value(4, 0, 0), value(5, 5, 20)));
        check(ids(FoodTableOrder.order(source, false)).equals("0,1,2,3,4,5"), "source mode preserves every original row");
        List<FoodTableOrder.Entry> sorted = FoodTableOrder.order(source, true);
        check(ids(sorted).equals("2,1,5,4,0,3"), "known values descend by lower bound, unknown values follow");
        check(ids(source).equals("0,1,2,3,4,5"), "ordering does not mutate the source");
        check(sorted.get(1) == source.get(1) && sorted.get(2) == source.get(5), "equal lower bounds keep source order despite different upper bounds");
        check(sorted.get(3).comparable() && sorted.get(3).min == 0, "zero is a valid value, not missing data");
        check(ids(FoodTableOrder.order(Arrays.asList(value(0, 1, 100), value(1, 20, 20)), true)).equals("1,0"), "range ordering does not invent a midpoint or choose the maximum");
        check(!value(0, -1, 4).comparable(), "negative range excluded");
        check(!value(0, 4, 3).comparable(), "inverted range excluded");
        check(!value(0, Double.NaN, 3).comparable() && !value(0, 3, Double.NaN).comparable(), "either missing bound excludes comparison");
        check(!value(0, 1, Double.POSITIVE_INFINITY).comparable() && !value(0, Double.NEGATIVE_INFINITY, 1).comparable(), "infinite bounds excluded");
        check(ids(FoodTableOrder.order(Arrays.asList(unknown(1), unknown(2)), true)).equals("1,2"), "all unknown rows retain their order");
        check(FoodTableOrder.order(Collections.emptyList(), true).isEmpty(), "empty table supported");
        check(ids(FoodTableOrder.order(Arrays.asList(unknown(0), value(1, 2, 2)), true)).equals("1,0"), "one comparable row is not discarded");
        check(ids(FoodTableOrder.order(Arrays.asList(value(0, 1.001, 1.001), value(1, 1.004, 1.004)), true)).equals("1,0"), "sort uses source precision before display rounding");
        check(ids(FoodTableOrder.order(Arrays.asList(value(0, -0.0, 0), value(1, 0, 0)), true)).equals("0,1"), "signed zero is an equal value");
        check(ids(FoodTableOrder.order(Arrays.asList(value(0, Double.MIN_VALUE, Double.MIN_VALUE), value(1, Double.MAX_VALUE, Double.MAX_VALUE)), true)).equals("1,0"), "large finite numbers compare without subtraction overflow");
        check(!value(0, 4, 4).range() && value(0, 4, 5).range() && !unknown(0).range(), "range note applies only to valid intervals");
        System.out.println("FoodTableOrder: " + checks + " food comparison checks passed.");
    }
}

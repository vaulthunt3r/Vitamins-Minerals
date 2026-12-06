package ru.vitamins.guide;

import java.util.ArrayList;
import java.util.List;

/** Orders already validated per-100-g values without inferring portion weights. */
public final class FoodTableOrder {
    private FoodTableOrder() {}

    public static final class Entry {
        public final int sourceIndex;
        public final double min, max;

        public Entry(int sourceIndex, double min, double max) {
            this.sourceIndex = sourceIndex;
            this.min = min;
            this.max = max;
        }

        public boolean comparable() {
            return Double.isFinite(min) && Double.isFinite(max) && min >= 0 && max >= min;
        }

        public boolean range() { return comparable() && max > min; }
    }

    public static List<Entry> order(List<Entry> entries, boolean per100g) {
        List<Entry> ordered = new ArrayList<>(entries);
        if (per100g) ordered.sort((a, b) -> {
            if (a.comparable() != b.comparable()) return a.comparable() ? -1 : 1;
            if (!a.comparable()) return 0;
            // Lower bounds are explicit source data; do not invent a midpoint of a range.
            // The stable sort retains source order for equal lower bounds and unknown values.
            return a.min == b.min ? 0 : Double.compare(b.min, a.min);
        });
        return ordered;
    }
}

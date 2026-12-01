package com.project_t48.t8.survey;

import androidx.annotation.NonNull;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The measures of the results drawn as bars (HiF INTERFACE-V2-PARTIES.md, part 8; owner, 2026-12-01: « Barres de
 * l'ambiance »), and the rows of the pills of a scale. Pure: tested alone.
 */
public final class ResultBars {

    /** The most pills of a scale on one row: six of 48 dp fit the narrowest phone. */
    static final int MAX_PILLS_PER_ROW = 6;

    private ResultBars() {
    }

    /** A share as a whole percentage, 0 when nobody answered. */
    public static int percent(int count, int total) {
        if (total <= 0 || count <= 0) return 0;
        return (int) Math.min(100, Math.round(count * 100.0 / total));
    }

    /** The options or values chosen the most: none when nobody chose any, all of them on a tie. */
    @NonNull
    public static Set<Integer> leaders(@NonNull List<Integer> counts) {
        int most = 0;
        for (Integer count : counts) if (count != null && count > most) most = count;
        final Set<Integer> leaders = new HashSet<>();
        if (most == 0) return leaders;
        for (int i = 0; i < counts.size(); i++) if (counts.get(i) != null && counts.get(i) == most) leaders.add(i);
        return leaders;
    }

    /** The height of each column of a scale, as a part of the tallest (0 to 1); all 0 when nobody answered. */
    @NonNull
    public static List<Float> columns(@NonNull List<Integer> counts) {
        int most = 0;
        for (Integer count : counts) if (count != null && count > most) most = count;
        final List<Float> heights = new ArrayList<>();
        for (Integer count : counts) heights.add(most == 0 || count == null ? 0f : Math.max(0, count) / (float) most);
        return heights;
    }

    /** The mean value of a scale whose counts start at {@code min}; {@code NaN} when nobody answered. */
    public static double mean(@NonNull List<Integer> counts, int min) {
        long total = 0;
        double sum = 0;
        for (int i = 0; i < counts.size(); i++) {
            final int count = counts.get(i) == null ? 0 : Math.max(0, counts.get(i));
            total += count;
            sum += (double) (min + i) * count;
        }
        return total == 0 ? Double.NaN : sum / total;
    }

    /** Where the mean stands on the graded bar, from 0 (the lower bound) to 1 (the upper one). */
    public static float meanPosition(double mean, int min, int max) {
        if (Double.isNaN(mean) || max <= min) return 0f;
        return (float) Math.max(0, Math.min(1, (mean - min) / (max - min)));
    }

    /** The options of a ranking from the preferred (lowest mean rank) to the least liked; ties keep their order. */
    @NonNull
    public static List<Integer> rankingOrder(@NonNull List<Double> meanRanks) {
        final List<Integer> order = new ArrayList<>();
        for (int i = 0; i < meanRanks.size(); i++) order.add(i);
        order.sort(Comparator.comparingDouble(i -> meanRanks.get(i) == null ? Double.MAX_VALUE : meanRanks.get(i)));
        return order;
    }

    /** The bar of an option of a ranking, 0 to 100: full for a mean rank of 1, empty for the last rank. */
    public static int rankProgress(double meanRank, int options) {
        if (options <= 1 || Double.isNaN(meanRank)) return 100;
        return (int) Math.max(0, Math.min(100, Math.round((options - meanRank) * 100.0 / (options - 1))));
    }

    /** How many pills each row of a scale holds: one row up to six, otherwise two rows as even as can be. */
    @NonNull
    public static List<Integer> scaleRows(int steps) {
        final List<Integer> rows = new ArrayList<>();
        if (steps <= 0) return rows;
        if (steps <= MAX_PILLS_PER_ROW) {
            rows.add(steps);
            return rows;
        }
        int left = steps;
        final int rowCount = (steps + MAX_PILLS_PER_ROW - 1) / MAX_PILLS_PER_ROW;
        for (int row = rowCount; row > 0; row--) {
            final int size = (left + row - 1) / row;
            rows.add(size);
            left -= size;
        }
        return rows;
    }
}

package com.project_t48.t8.adapter;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Predicate;

/**
 * The removals of a displayed list, and what RecyclerView must be told about them.
 *
 * <p>{@code notifyDataSetChanged()} says « everything changed »: each row is bound again, without animation, and the
 * scrolling and the rows in progress (a player, an input) are lost. When the list knows what it removed, it can say
 * so exactly. This class is that knowledge, without Android, so that a test can check it: it removes from the list
 * and returns the removed ranges, <strong>from last to first</strong>. In that order, announcing the ranges one after
 * another is exact: removing a range further on never moves those before it.
 *
 * <p>The list and the announcement go together, on the display thread: announcing positions the list no longer
 * reflects puts RecyclerView out of step (« Inconsistency detected »).
 */
final class ListChanges {

    /** {@code count} consecutive elements removed from {@code position} on. */
    record Range(int position, int count) {
    }

    private ListChanges() {
    }

    /**
     * Removes from the list every element for which {@code doomed} is true.
     *
     * @return the removed ranges, from last to first; empty when nothing is removed
     */
    @NonNull
    static <T> List<Range> removeWhere(@NonNull List<T> list, @NonNull Predicate<? super T> doomed) {
        final int size = list.size();
        final boolean[] gone = new boolean[size];
        for (int i = 0; i < size; i++) gone[i] = doomed.test(list.get(i));

        final List<Range> ranges = new ArrayList<>();
        int i = size - 1;
        while (i >= 0) {
            if (!gone[i]) {
                i--;
                continue;
            }
            final int last = i;
            while (i >= 0 && gone[i]) i--;
            ranges.add(new Range(i + 1, last - i));
        }
        // from the last rank to the first: each removal leaves intact the ranks before it
        for (Range range : ranges) list.subList(range.position(), range.position() + range.count()).clear();
        return ranges;
    }

    /** Removes everything the list contains. @return the removed range, or none if it was empty. */
    @NonNull
    static List<Range> removeEverything(@NonNull List<?> list) {
        if (list.isEmpty()) return Collections.emptyList();
        final Range all = new Range(0, list.size());
        list.clear();
        return List.of(all);
    }

    /**
     * Removes the first occurrence of the element.
     *
     * @return its range (one element), or {@code null} when the list does not contain it
     */
    @Nullable
    static Range removeFirst(@NonNull List<?> list, @Nullable Object item) {
        final int index = list.indexOf(item);
        if (index < 0) return null;
        list.remove(index);
        return new Range(index, 1);
    }

    /**
     * Adds the elements at the end of the list.
     *
     * @return the added range, or {@code null} when there is nothing to add
     */
    @Nullable
    static <T> Range append(@NonNull List<T> list, @NonNull java.util.Collection<? extends T> items) {
        if (items.isEmpty()) return null;
        final int start = list.size();
        list.addAll(items);
        return new Range(start, items.size());
    }

    /** Tells RecyclerView the removed ranges, in the order returned. */
    static void announceRemoved(@NonNull RecyclerView.Adapter<?> adapter, @NonNull List<Range> removed) {
        for (Range range : removed) adapter.notifyItemRangeRemoved(range.position(), range.count());
    }
}

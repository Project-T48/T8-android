package com.project_t48.t8.bubble;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

/**
 * The messages not read, per group of one server of the bubble (UI v2 part 5, HiF BULLE-V2.md C7, owner 2026-11-30 Q2:
 * « les nouveaux messages, saisies et modifications deviennent un compteur de non-lus sur la case du groupe »). It
 * replaces the list of notifications of the bubble and its pastille.
 *
 * <p>A message, or a change of a message, counts unless its group is the one read right now: shown in the chat while
 * the bubble is opened on that server. The count of a group goes back to zero when it is read: shown while the bubble is
 * opened there, or the bubble opened while it is shown.
 *
 * <p>Pure: no Android, one thread (the adapter calls it on the main thread only).
 */
public final class UnreadCounts {

    /** Past this, a counter says « 99+ », as the tab of the alerts. */
    public static final int SHOWN_MAX = 99;

    private final Map<String, Integer> counts = new HashMap<>();
    /** The group the chat of this server shows; {@code null} before the first. */
    @Nullable
    private String shown;
    /** The bubble is opened on this server: its group shown is read. */
    private boolean reading;

    /**
     * A message, or a change of a message, of someone else in {@code idGroup}.
     *
     * @return true when it counted (its group is not the one read right now)
     */
    public boolean message(@Nullable String idGroup) {
        if (idGroup == null || idGroup.isEmpty()) return false;
        if (reading && idGroup.equals(shown)) return false;
        counts.merge(idGroup, 1, Integer::sum);
        return true;
    }

    /**
     * The chat shows {@code idGroup} now.
     *
     * @return true when a count went back to zero (the bubble is opened there)
     */
    public boolean show(@Nullable String idGroup) {
        shown = idGroup;
        return readShown();
    }

    /**
     * The bubble is opened on this server, or no longer is.
     *
     * @return true when the count of the group shown went back to zero
     */
    public boolean reading(boolean on) {
        reading = on;
        return readShown();
    }

    private boolean readShown() {
        return reading && shown != null && counts.remove(shown) != null;
    }

    /** The messages not read in {@code idGroup}. */
    public int count(@Nullable String idGroup) {
        if (idGroup == null) return 0;
        final Integer count = counts.get(idGroup);
        return count == null ? 0 : count;
    }

    /** The messages not read in every group of this server. */
    public int total() {
        int total = 0;
        for (int count : counts.values()) total += count;
        return total;
    }

    /**
     * Only the groups still followed keep a count.
     *
     * @return true when a count went
     */
    public boolean retain(@NonNull Collection<String> followed) {
        return counts.keySet().retainAll(followed);
    }

    /** A copy of the counts, per group: what a bubble built again takes back (its look changed). */
    @NonNull
    public Map<String, Integer> snapshot() {
        return new HashMap<>(counts);
    }

    /**
     * Takes back the counts of a former bubble (its look changed, bug of 2026-12-01), added to those counted meanwhile;
     * a count of zero or less is not kept.
     */
    public void restore(@Nullable Map<String, Integer> former) {
        if (former == null) return;
        for (Map.Entry<String, Integer> entry : former.entrySet()) {
            if (entry.getKey() != null && entry.getValue() != null && entry.getValue() > 0) {
                counts.merge(entry.getKey(), entry.getValue(), Integer::sum);
            }
        }
    }

    /** What a counter shows: the number, « 99+ » past {@link #SHOWN_MAX}; nothing for zero. */
    @NonNull
    public static String label(int count) {
        if (count <= 0) return "";
        return count > SHOWN_MAX ? SHOWN_MAX + "+" : String.valueOf(count);
    }
}

package com.project_t48.t8.chat;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.projectt48.T6.model.modelMessageGroup;
import com.projectt48.T7.chat.MessageChange;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Puts loaded messages in the list of a group at the place of their date (bug of 2026-12-01, HiF BUGS-2026-12-01.md §2:
 * « bulle fermée puis réouverture, le système a écrit avant les anciens items ; cela provoque aussi l'erreur temps
 * inconnu »).
 *
 * <p>Two paths filled the list without reading the dates:
 * <ul>
 *   <li>the history ({@code ChatHistoryLoader}) put every message the list lacked at its top, as if all were older: a
 *       list gone stale (the groups left by the remove target stayed in the session without the messages written
 *       since) got the newer ones above the old ones;</li>
 *   <li>the service ({@code serviceGroup.mergeMessages}) put them at its end, unsorted, without telling the list on
 *       screen: the old messages of the database showed below the recent ones.</li>
 * </ul>
 * The separators of the feed compare each row with the one above it: out of order, they showed the slices of time in
 * the middle of the list, « Temps non spécifié » among them.
 *
 * <p>Each new message now goes before the first row of a later date (after those of the same date), the waiting row of
 * a reload goes, a message already there is not added twice. Pure: tested on the JVM; the caller holds no lock, the
 * list's own is taken here, as everywhere else it is changed.
 */
public final class DatedMerge {

    /** The Logcat tag of the order of the messages: where loaded messages went, the groups the session forgot. */
    public static final String TAG = "T8ChatOrder";

    private DatedMerge() {
    }

    /** Where the new messages went, for the log: above every row, among them, below every row. */
    public record Placed(int top, int middle, int bottom, int unknownDates) {

        public int total() {
            return top + middle + bottom;
        }

        /** « 3 en tête, 0 au milieu, 2 en bas », for the log. */
        @NonNull
        public String describe() {
            return top + " en tête, " + middle + " au milieu, " + bottom + " en bas"
                    + (unknownDates > 0 ? ", " + unknownDates + " sans date" : "");
        }
    }

    /** What a merge changed: the changes to announce to the list on screen, in their order, and where they went. */
    public record Result(@NonNull List<MessageChange> changes, @NonNull Placed placed) {
    }

    /**
     * Adds {@code incoming} to {@code list}, each message at the place of its date.
     *
     * @return the changes, in the order they were made (each position is read in the list as it was then)
     */
    @NonNull
    public static Result merge(@NonNull List<modelMessageGroup> list, @Nullable List<modelMessageGroup> incoming) {
        final List<MessageChange> changes = new ArrayList<>();
        int top = 0, middle = 0, bottom = 0, unknown = 0;
        synchronized (list) {
            // the waiting row of a reload is a null in the list
            for (int i = list.size() - 1; i >= 0; i--) {
                if (list.get(i) == null) {
                    list.remove(i);
                    changes.add(new MessageChange(MessageChange.Kind.WAIT_ROW_REMOVED, i, 1));
                }
            }
            if (incoming == null || incoming.isEmpty()) return new Result(changes, new Placed(0, 0, 0, 0));

            final Set<String> known = new HashSet<>();
            for (modelMessageGroup row : list) {
                if (row.getIdMessage() != null) known.add(row.getIdMessage());
            }
            final List<modelMessageGroup> fresh = new ArrayList<>();
            for (modelMessageGroup message : incoming) {
                if (message == null) continue;
                if (message.getIdMessage() == null || known.add(message.getIdMessage())) fresh.add(message);
            }
            // stable: at the same date, the order received stays
            fresh.sort(Comparator.comparingLong(modelMessageGroup::getDate));

            // where each one goes, read against the rows that were there before
            final boolean empty = list.isEmpty();
            final long firstDate = empty ? 0 : list.get(0).getDate();
            final long lastDate = empty ? 0 : list.get(list.size() - 1).getDate();
            MessageChange run = null;
            for (modelMessageGroup message : fresh) {
                if (message.getDate() <= 0) unknown++;
                if (empty || message.getDate() >= lastDate) bottom++;
                else if (message.getDate() < firstDate) top++;
                else middle++;
                final int at = positionOf(list, message.getDate());
                list.add(at, message);
                // contiguous insertions are announced as one range
                if (run != null && at == run.position() + run.count()) {
                    run = new MessageChange(MessageChange.Kind.INSERTED, run.position(), run.count() + 1);
                    changes.set(changes.size() - 1, run);
                } else {
                    run = new MessageChange(MessageChange.Kind.INSERTED, at, 1);
                    changes.add(run);
                }
            }
        }
        return new Result(changes, new Placed(top, middle, bottom, unknown));
    }

    /** Before the first row of a later date; the end when there is none. */
    static int positionOf(@NonNull List<modelMessageGroup> list, long date) {
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).getDate() > date) return i;
        }
        return list.size();
    }
}

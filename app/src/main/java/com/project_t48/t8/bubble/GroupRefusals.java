package com.project_t48.t8.bubble;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.projectt48.T6.enums.enumRefActionGroupSuivi;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The followed groups HiF did not connect (bug of 2026-12-01, HiF BUGS-2026-12-01.md §2: « le système de bubble
 * n'affiche qu'un seul groupe »).
 *
 * <p>The band of the bubble shows the groups the stream connected, one pill each. A group the device follows but HiF
 * refuses at the registration (banned, deleted, unknown, another law level, full, a request still waiting) never
 * enters it: its state only rewrote the text of the permanent notification, where the last one alone could be read
 * (HiF BULLE-V2.md C8). With several groups refused, the bubble showed one group and nothing said why.
 *
 * <p>This class says which refusals of an answer are new, so that each is told once in a short message (and again
 * only if the state changes, or after the group was connected meanwhile). Pure: tested on the JVM; its callers keep
 * one instance per bubble service.
 */
public final class GroupRefusals {

    /** The Logcat tag of the groups of the bubble: followed, registered, refused, shown in the band. */
    public static final String TAG = "T8BubbleGroups";

    /** The state last told per group. */
    private final Map<String, enumRefActionGroupSuivi> told = new HashMap<>();

    /** True for a state that keeps a followed group out of the stream (everything but « suivi »). */
    public static boolean refused(@Nullable enumRefActionGroupSuivi status) {
        return status != null && status != enumRefActionGroupSuivi.suivi;
    }

    /**
     * The groups of one answer whose refusal was not told yet, in the order of the answer. A group connected
     * (« suivi ») forgets its refusal: refused again later, it is told again.
     *
     * @param statuses the state HiF gave each group of the answer, by id ({@code null} states are skipped)
     */
    @NonNull
    public synchronized List<String> fresh(@NonNull Map<String, enumRefActionGroupSuivi> statuses) {
        final List<String> fresh = new ArrayList<>();
        for (Map.Entry<String, enumRefActionGroupSuivi> entry : statuses.entrySet()) {
            final String idGroup = entry.getKey();
            final enumRefActionGroupSuivi status = entry.getValue();
            if (idGroup == null || status == null) continue;
            if (!refused(status)) {
                told.remove(idGroup);
                continue;
            }
            if (told.put(idGroup, status) != status) fresh.add(idGroup);
        }
        return fresh;
    }
}

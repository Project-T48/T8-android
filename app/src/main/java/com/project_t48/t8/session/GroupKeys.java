package com.project_t48.t8.session;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.projectt48.T6.model.modelKeyGroupUser;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The keys of the groups of the main server kept on the phone, without anything of Android.
 *
 * <p>Defect D13 (tests of 2026-11-24): HiF answers each registration with the keys of the groups of that registration
 * only, read from its database (nothing is renewed). The phone replaced its whole list with them: registering one more
 * group (a follow accepted, a group created, a request accepted) erased the key of every other group, and nothing could
 * be sent to them any more. The keys received now join those kept: a key replaces the one of the same group, the
 * others stay. A group the account leaves loses its key through {@link GroupForgetting#withoutKey}.
 */
public final class GroupKeys {

    private GroupKeys() {
    }

    /**
     * The list to keep, and what the merge did, for the log.
     *
     * @param keys     the keys kept and received, one per group: the kept order, then the new groups in received order
     * @param received the keys received that name a group
     * @param replaced those that replaced the key of a group already kept
     * @param added    those of a group not kept before
     */
    public record Merge(@NonNull ArrayList<modelKeyGroupUser> keys, int received, int replaced, int added) {
    }

    /**
     * The keys received joined to those kept. A key without a group is dropped on both sides: the lookup by group
     * cannot find it and would fail on it. Two keys of the same group in the answer: the last one wins.
     */
    @NonNull
    public static Merge merged(@Nullable List<modelKeyGroupUser> kept, @Nullable List<modelKeyGroupUser> received) {
        final Map<String, modelKeyGroupUser> byGroup = new LinkedHashMap<>();
        if (kept != null) {
            for (modelKeyGroupUser key : kept) {
                if (key != null && key.getIdGroup() != null) byGroup.put(key.getIdGroup(), key);
            }
        }
        final Map<String, modelKeyGroupUser> answer = new LinkedHashMap<>();
        if (received != null) {
            for (modelKeyGroupUser key : received) {
                if (key != null && key.getIdGroup() != null) answer.put(key.getIdGroup(), key);
            }
        }
        int replaced = 0;
        for (Map.Entry<String, modelKeyGroupUser> entry : answer.entrySet()) {
            if (byGroup.put(entry.getKey(), entry.getValue()) != null) replaced++;
        }
        return new Merge(new ArrayList<>(byGroup.values()), answer.size(), replaced, answer.size() - replaced);
    }
}

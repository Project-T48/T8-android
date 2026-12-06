package com.project_t48.t8.mesh;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * The people the creator of an ephemeral group may invite from the sheet « Inviter »: the accounts the application met
 * on the server the group lives on, never one already a member, never the phone's own account (owner, 2026-12-06: « le
 * compte Alex De Jong apparaît […] cela récupère l'identité du possesseur du téléphone » — the directory of the
 * session holds the account's own profile too). Pure: tested on the JVM.
 */
final class MeshInvitees {

    /** Logcat tag of the sheet « Inviter ». */
    static final String TAG = "T8MeshInvite";

    private MeshInvitees() {
    }

    /**
     * @param known   the identifiers the session's directory knows, in its order
     * @param members the members of the group, its creator included
     * @param mine    the phone's own identifiers (the Vigil's and the account's), any of them null or empty
     */
    @NonNull
    static List<String> of(@NonNull Collection<String> known, @NonNull Collection<String> members,
                           @NonNull Collection<String> mine) {
        final Set<String> out = new LinkedHashSet<>();
        for (String id : known) {
            if (id == null || id.isBlank()) continue;
            if (members.contains(id) || mine.contains(id)) continue;
            out.add(id);
        }
        return new ArrayList<>(out);
    }

    /** The phone's own identifiers, without the absent ones. */
    @NonNull
    static List<String> mine(@Nullable String... ids) {
        final List<String> out = new ArrayList<>();
        if (ids == null) return out;
        for (String id : ids) if (id != null && !id.isBlank()) out.add(id);
        return out;
    }
}

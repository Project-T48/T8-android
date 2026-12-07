package com.project_t48.t8.mesh;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * How a person of an ephemeral group is written (owner, 2026-12-07: « comment gérer 2 comptes qui possèdent le même nom
 * public » — the start of the identifier next to every name, everywhere in the ephemeral groups, with the photo). Pure:
 * tested on the JVM.
 */
final class MeshPeople {

    private MeshPeople() {
    }

    /** The start of an identifier: enough to tell two accounts of the same name apart. */
    @NonNull
    static String shortId(@Nullable String id) {
        if (id == null || id.isEmpty()) return "?";
        return id.length() > MeshInvitees.SHORT_ID ? id.substring(0, MeshInvitees.SHORT_ID) + "…" : id;
    }

    /** « Name · start of the id »; the start of the id alone when the name is not known (the name is the id). */
    @NonNull
    static String label(@Nullable String name, @Nullable String id) {
        final String start = shortId(id);
        if (name == null || name.isBlank() || name.equals(id)) return start;
        return name + " · " + start;
    }

    /** The whole hours left until {@code until}, rounded up; 0 when it is past or unknown. */
    static int hoursLeft(long now, long until) {
        if (until <= 0 || until <= now) return 0;
        final long hour = 3_600_000L;
        return (int) ((until - now + hour - 1) / hour);
    }
}

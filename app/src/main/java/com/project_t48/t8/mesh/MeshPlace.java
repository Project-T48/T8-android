package com.project_t48.t8.mesh;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.instances.InstanceKey;

/**
 * Where the account's ephemeral group goes (owner, 2026-11-22: one for the whole account, whatever server launches
 * it). Pure: {@link MeshHost} gives what it knows.
 */
final class MeshPlace {

    private MeshPlace() {
    }

    /** Where the group goes when the account asks for it on {@code target}, living on {@code current}. */
    @NonNull
    static MeshHost.Place place(@NonNull String current, boolean held, @NonNull String target) {
        if (sameServer(current, target)) return MeshHost.Place.HERE;
        return held ? MeshHost.Place.ELSEWHERE : MeshHost.Place.MOVED;
    }

    /** Two addresses of the same server ({@code ""} or {@code null} is the main server). */
    static boolean sameServer(@Nullable String one, @Nullable String other) {
        final String left = one == null || one.isEmpty() ? "" : InstanceKey.server(one);
        final String right = other == null || other.isEmpty() ? "" : InstanceKey.server(other);
        return left.equals(right);
    }
}

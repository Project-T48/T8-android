package com.project_t48.t8.instances;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.projectt48.T7.api.origin;

/**
 * The id of a server and the key of what comes from it (HiF APRES-TESTS.md §20, owner, 2026-11-17: the public address
 * is the id of a server). Two instances may give the same id to two groups: everything T8 keeps about another instance
 * is keyed by (address, id).
 *
 * <p>The stores of the main server (drafts, outbox, alerts) keep the id alone: they hold only what comes from it, and
 * they are erased when the account signs out, which it always does before calling another main server.
 */
public final class InstanceKey {

    /** Between the address and the id; never in an address written the canonical way. */
    static final char SEPARATOR = '|';

    private InstanceKey() {
    }

    /** The id of a server: its public address written the canonical way (case, final slash, port 443 do not count). */
    @NonNull
    public static String server(@NonNull String address) {
        return origin.canonical(address);
    }

    /** The key of {@code id} from the server {@code address}; {@code null} or blank for the main server. */
    @NonNull
    public static String of(@Nullable String address, @NonNull String id) {
        if (address == null || address.isBlank()) return id;
        return server(address) + SEPARATOR + id;
    }
}

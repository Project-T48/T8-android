package com.project_t48.t8.identity;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * An instance the account visited (owner, 2026-11-16): the same identity everywhere, but each instance keeps its own
 * points, groups and rules. What the last visit read is kept here, to show the points the account holds there.
 *
 * <p>Stored as JSON by Gson (account data, erased at logout): plain fields, never changed once made.
 */
public final class KnownInstance {

    private String server;
    private String fingerprint;
    private Double points;
    private String circle;
    private long seenAt;

    /** For Gson. */
    @SuppressWarnings("unused")
    private KnownInstance() {
    }

    public KnownInstance(@NonNull String server, @NonNull String fingerprint, @Nullable Double points,
                         @Nullable String circle, long seenAt) {
        this.server = server;
        this.fingerprint = fingerprint;
        this.points = points;
        this.circle = circle;
        this.seenAt = seenAt;
    }

    /** What a visit just read. */
    @NonNull
    public static KnownInstance of(@NonNull EntryFlow.Visit visit, long now) {
        return new KnownInstance(visit.server(), visit.fingerprint(), visit.points(), visit.entry().circle(), now);
    }

    /** Its public address, as it gives it itself. */
    public String server() {
        return server;
    }

    public String fingerprint() {
        return fingerprint == null ? "" : fingerprint;
    }

    /** The account's points there at the last visit; {@code null} when they could not be read. */
    @Nullable
    public Double points() {
        return points;
    }

    @Nullable
    public String circle() {
        return circle;
    }

    public long seenAt() {
        return seenAt;
    }

    /** A file written by another version may lack the address: such an entry is left out. */
    boolean complete() {
        return server != null && !server.isEmpty();
    }
}

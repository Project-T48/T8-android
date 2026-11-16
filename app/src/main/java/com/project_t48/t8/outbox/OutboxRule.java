package com.project_t48.t8.outbox;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Set;

/**
 * What an answer of HiF to a pending text means for the outbox: recorded, wait and send it again later, or refused
 * for good.
 *
 * <p>Only a failure that can pass is waited out: the network, the server (its base, its maintenance, a proxy), the
 * session (renewed by T7, or the account logs out and the outbox goes with it), an obsolete T8 (an update sends it).
 * A refusal of the message itself (group left, text forbidden, invalid request) or an unknown reason is final:
 * sending it again would be refused again, and an unknown reason must not keep a text forever.
 */
public final class OutboxRule {

    public enum Outcome {
        /** Recorded (now, or by an earlier attempt whose answer was lost). */
        SENT,
        /** Kept: sent again at the next occasion, after nothing newer of the same group. */
        WAIT,
        /** Dropped and said: HiF will not record it. */
        REFUSED
    }

    /** T7 and HiF reasons of a failure that can pass (T7 {@code serverResponse}, {@code transport}, the filters). */
    private static final Set<String> PASSING = Set.of(
            "network", "session", "renewalRefused", "maintenance", "obsolete",
            "connexion", "sql", "unreadable", "undecryptable", "malformed", "exception");

    private OutboxRule() {
    }

    @NonNull
    public static Outcome of(boolean recorded, @Nullable String reason) {
        if (recorded) return Outcome.SENT;
        return passes(reason) ? Outcome.WAIT : Outcome.REFUSED;
    }

    /**
     * @param reason {@code null} when T7 gave none: nothing says the message was refused, so it waits (sending it
     *               again is harmless, HiF records it once)
     */
    static boolean passes(@Nullable String reason) {
        if (reason == null || PASSING.contains(reason)) return true;
        // T7 names an HTTP failure "http-" and its code: a server error, a timeout or "too many requests" pass,
        // another client error (403: the session does not act for this account) does not
        if (reason.startsWith("http-")) {
            return reason.startsWith("http-5") || reason.equals("http-408") || reason.equals("http-429");
        }
        return false;
    }
}

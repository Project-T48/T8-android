package com.project_t48.t8.bubble;

import androidx.annotation.NonNull;

import com.project_t48.t8.shell.ServiceUiState;

/**
 * What the head of the bubble says of the connection (UI v2 part 5, HiF BULLE-V2.md C6 and G6 of the tests of
 * 2026-11-25): the notices « Bienvenue » and « Connecté » are gone (§4), the head shows it instead.
 *
 * <p>The bubble opens only once its groups are joined; while they are not, the stream says whether something is on its
 * way (the service starts, T7 retries a loss, the groups join) or nothing is (a failure, a stop, the keys refused). The
 * stream state is the one of the state pill of part 3 ({@link ServiceUiState}), read the same way.
 *
 * <p>Pure: no Android.
 */
public enum HeadState {

    /** The stream opens, or T7 retries it, or the groups join: the ring of the ambiance turns, a tap does nothing. */
    CONNECTING,

    /** The groups are joined: the ring of the ambiance, still; a tap opens the bubble. */
    CONNECTED,

    /** Nothing brings the stream back by itself: the ring of the error colour, dashed; a tap says « Flux coupé ». */
    CUT;

    /**
     * @param blocked true while the bubble cannot open (its groups are not joined)
     * @param stream  the state of the stream, as the state pill reads it
     */
    @NonNull
    public static HeadState of(boolean blocked, @NonNull ServiceUiState stream) {
        if (!blocked) return CONNECTED;
        return switch (stream) {
            case CONNECTED, CONNECTING, RECONNECTING -> CONNECTING;
            // a connection stalled on a weak network is no longer awaited: the pill offers to try again
            case KEYS_UNAVAILABLE, STALLED, FAILED, STOPPED -> CUT;
        };
    }
}

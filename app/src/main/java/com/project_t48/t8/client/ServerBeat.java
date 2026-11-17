package com.project_t48.t8.client;

/**
 * The beat of HiF heard on one stream (HiF APRES-TESTS.md §20, owner, 2026-11-17: the streams of the favourite
 * instances follow the beat of HiF). HiF pings every thirty seconds; T8 sends no ping of its own on these streams, it
 * only answers (OkHttp does it). A stream that heard nothing — no ping, no message — for {@link #SILENCE_MS} is half
 * dead (network changed without a clean closing): it is cut, and its reconnection policy takes over. Pure.
 */
final class ServerBeat {

    /** Two beats and a half of HiF: one lost ping is not a death. */
    static final long SILENCE_MS = 75_000;

    private long lastCount = -1;
    private long lastHeard;

    /**
     * @param heard what the stream heard so far (pings received plus messages), only ever growing
     * @param now   the time of the check, in milliseconds
     * @return true when the stream heard nothing for too long
     */
    synchronized boolean silent(long heard, long now) {
        if (heard != lastCount) {
            lastCount = heard;
            lastHeard = now;
            return false;
        }
        return now - lastHeard >= SILENCE_MS;
    }
}

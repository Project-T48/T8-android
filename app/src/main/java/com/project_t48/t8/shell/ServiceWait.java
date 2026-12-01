package com.project_t48.t8.shell;

/**
 * How long the stream has been awaited (owner, 2026-12-01: on a very weak connection T8 stayed « Connexion… » for
 * ever, with no time limit and no way to try again). The state pill and the bubble read the same wait: it starts at the
 * first reading that finds the stream awaited (connecting, or T7 retrying), and ends as soon as a reading finds it
 * open, stopped or failed, or when the user tries again.
 */
public final class ServiceWait {

    /** When the wait started, in the clock given to {@link #read}; 0 when nothing is awaited. */
    private static long since = 0L;

    private ServiceWait() {
    }

    /**
     * The time the stream has been awaited, in ms.
     *
     * @param waiting true while the stream is awaited
     * @param now     the time of this reading ({@code SystemClock.elapsedRealtime()})
     */
    public static synchronized long read(boolean waiting, long now) {
        if (!waiting) {
            since = 0L;
            return 0L;
        }
        if (since == 0L) since = Math.max(1L, now);
        return Math.max(0L, now - since);
    }

    /** The user tries again: the wait starts over. */
    public static synchronized void restart() {
        since = 0L;
    }
}

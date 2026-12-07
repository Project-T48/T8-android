package com.project_t48.t8.bubble;

/**
 * What the bubble does when the stream is established (bug of 2026-12-07, « lorsque la connexion revient le système ne
 * déverrouille pas automatiquement »). The bubble is blocked at every end of the stream, but T7 only announces a
 * restoration of the groups when the bubble listened at the loss and the reconnection ran on its own. A stream reopened
 * by hand after T7 stopped trying, a bubble that came during the cut, or an account that follows no group therefore
 * left the bubble blocked for good. The bubble now says itself that it waits for its groups. Pure: no Android.
 */
public final class StreamReturn {

    private StreamReturn() {
    }

    /** What is done when the stream is established. */
    public enum Step {
        /** Nothing waits: a first opening registers its groups by itself. */
        NOTHING,
        /** The bubble is gone since the loss: its service starts again, and registers its groups. */
        RESTART_SERVICE,
        /** The bubble asks its groups again; the answer unblocks it. */
        REGISTER_AGAIN
    }

    /**
     * @param announced    T7 announced a restoration (a loss while the bubble listened)
     * @param bubbleAlive  the service of the bubble listens now
     * @param bubbleWaits  the bubble waits for its groups since an end of the stream
     */
    public static Step of(boolean announced, boolean bubbleAlive, boolean bubbleWaits) {
        if (bubbleAlive) return announced || bubbleWaits ? Step.REGISTER_AGAIN : Step.NOTHING;
        return announced ? Step.RESTART_SERVICE : Step.NOTHING;
    }
}

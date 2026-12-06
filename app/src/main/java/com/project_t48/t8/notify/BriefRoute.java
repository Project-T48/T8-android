package com.project_t48.t8.notify;

import androidx.annotation.NonNull;

/**
 * Where a short message of T8 shows (HiF INTERFACE-V2-PARTIES.md §16; owner, 2026-12-06: « Bulle seulement »): in the
 * screen of T8 as a Material snackbar; over the other applications only for the bubble; otherwise nowhere (it is
 * written to Logcat), never a {@code Toast}. Pure.
 */
public enum BriefRoute {
    /** A Material snackbar in the screen of T8. */
    SCREEN,
    /** The snackbar laid over the other applications, where the bubble floats. */
    BUBBLE,
    /** No screen of T8 and no bubble: nothing is shown. */
    NONE;

    /**
     * @param screen     a screen of T8 is in front (or the one that asked is still alive)
     * @param bubbleRuns the bubble's service runs
     * @param canOverlay T8 may draw over the other applications
     */
    @NonNull
    public static BriefRoute of(boolean screen, boolean bubbleRuns, boolean canOverlay) {
        if (screen) return SCREEN;
        if (bubbleRuns && canOverlay) return BUBBLE;
        return NONE;
    }
}

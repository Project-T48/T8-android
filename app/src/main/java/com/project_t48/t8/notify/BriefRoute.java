package com.project_t48.t8.notify;

import androidx.annotation.NonNull;

/**
 * Where a short message of T8 shows (HiF INTERFACE-V2-PARTIES.md §16; owner, 2026-12-06: « Bulle seulement »): over the
 * bubble while it floats (it covers every window, T8's too); else in the screen of T8 as a Material snackbar; otherwise nowhere (it is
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
     * The bubble floats over every window, the screens of T8 included: a snackbar laid in a screen of T8 went under its
     * head or its opened panel (owner, 2026-12-07: « la snackBar […] est cachée derrière la bubble »). While the bubble
     * runs and T8 may draw over the others, the message is laid over it, wherever the user is; the screen keeps it
     * otherwise.
     *
     * @param screen     a screen of T8 is in front (or the one that asked is still alive)
     * @param bubbleRuns the bubble's service runs
     * @param canOverlay T8 may draw over the other applications
     */
    @NonNull
    public static BriefRoute of(boolean screen, boolean bubbleRuns, boolean canOverlay) {
        if (bubbleRuns && canOverlay) return BUBBLE;
        if (screen) return SCREEN;
        return NONE;
    }
}

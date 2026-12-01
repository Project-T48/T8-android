package com.project_t48.t8.bubble;

/**
 * The spring of the bubble going back to its edge (UI v2 part 5, HiF BULLE-V2.md C6): it replaces the rebound computed
 * by hand ({@code bounceValue}). An underdamped spring, without dependency (the spring of AndroidX would be a download):
 * {@code 1 − e^(−9t)·cos(9t)}, one gentle overshoot (about 7 %), settled at the end.
 *
 * <p>It runs in a {@code ValueAnimator}: when the animations of the device are cut, the animator jumps to its end and
 * the bubble is at its edge at once.
 *
 * <p>Pure: no Android.
 */
public final class SpringCurve {

    /** How long the bubble takes to reach its edge, in ms. */
    public static final long DURATION_MS = 450;

    private static final double DAMPING = 9.0;
    private static final double FREQUENCY = 9.0;

    private SpringCurve() {
    }

    /** The share of the way done at {@code t} (0 to 1): 0 at the start, exactly 1 at the end. */
    public static float at(float t) {
        if (t <= 0f) return 0f;
        if (t >= 1f) return 1f;
        return (float) (1.0 - Math.exp(-DAMPING * t) * Math.cos(FREQUENCY * t));
    }
}

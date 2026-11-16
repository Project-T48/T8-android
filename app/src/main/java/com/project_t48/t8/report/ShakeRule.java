package com.project_t48.t8.report;

/**
 * Tells a deliberate shake from a phone that is only moved or dropped on a table: two strong jolts close together,
 * then a pause before the next shake counts. Fed with the accelerometer's samples; pure, so the thresholds are tested.
 */
public final class ShakeRule {

    /** A jolt: the acceleration above this many g (gravity included, so at rest it reads 1 g). */
    static final double THRESHOLD_G = 2.5;
    /** The second jolt must come this soon after the first. */
    static final long WINDOW_MS = 800;
    /** A jolt lasts several samples: strong samples closer than this belong to the same jolt. */
    static final long SAME_JOLT_MS = 120;
    /** After a shake, nothing counts for this long (the report screen is opening). */
    static final long COOLDOWN_MS = 3000;

    private static final double STANDARD_GRAVITY = 9.80665;

    private long firstJolt = -1;
    private long lastStrong = -1;
    private long lastShake = Long.MIN_VALUE / 2;

    /**
     * One sample of the accelerometer.
     *
     * @param atMs its time, in milliseconds on any monotonic clock
     * @param x    the acceleration along x, in m/s²
     * @param y    the acceleration along y, in m/s²
     * @param z    the acceleration along z, in m/s²
     * @return {@code true} when this sample completes a shake
     */
    public boolean sample(long atMs, float x, float y, float z) {
        final double g = Math.sqrt((double) x * x + (double) y * y + (double) z * z) / STANDARD_GRAVITY;
        if (g < THRESHOLD_G) return false;
        final boolean newJolt = lastStrong < 0 || atMs - lastStrong >= SAME_JOLT_MS;
        lastStrong = atMs;
        if (!newJolt || atMs - lastShake < COOLDOWN_MS) return false;
        if (firstJolt >= 0 && atMs - firstJolt <= WINDOW_MS) {
            lastShake = atMs;
            firstJolt = -1;
            return true;
        }
        firstJolt = atMs;
        return false;
    }
}

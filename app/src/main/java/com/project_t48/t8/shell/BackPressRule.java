package com.project_t48.t8.shell;

/**
 * The double press on back of the main screen: a first press announces, a second within two seconds opens the exit
 * window.
 *
 * <p>The rule does not know the clock: the screen passes it instants of {@code SystemClock.elapsedRealtime()}, which
 * does not jump when the user or the network changes the phone's time (with {@code currentTimeMillis}, a clock moved
 * back could give a second press an hour apart, or refuse one).
 */
public final class BackPressRule {

    /**
     * The time during which a second press counts for the double press.
     */
    static final long WINDOW_MS = 2000;

    /**
     * The value of « never pressed »: no instant of the monotonic clock is negative.
     */
    public static final long NEVER = -1;

    private BackPressRule() {
    }

    /**
     * True if the press of instant {@code now} follows that of instant {@code last} closely enough.
     *
     * @param last the instant of the last announced press, {@link #NEVER} if there was none
     * @param now  the instant of this press
     */
    public static boolean isSecondPress(long last, long now) {
        return last != NEVER && now >= last && now - last < WINDOW_MS;
    }
}

package com.project_t48.t8.media;

import androidx.annotation.NonNull;

/**
 * When to ask again for a media that could not be read, and when to stop. Pure: it answers with a delay, and
 * {@link RetryLoop} does the waiting.
 *
 * <p>A transient failure is retried {@code maxRetries} times with a delay that doubles from {@code baseMillis}
 * up to {@code capMillis} (1 s, 2 s, 4 s with the standard policy: seven seconds in all, long enough for a
 * network that comes back, short enough that the screen does not seem stuck). A refused session gets one retry,
 * a second later: the session may have been opened or renewed since the request left, and asking a revoked
 * session again and again only draws the server's refusals. A final failure is not retried.
 */
public final class RetryPolicy {

    /** The standard policy: three retries, 1 s, 2 s, 4 s. */
    public static final RetryPolicy STANDARD = new RetryPolicy(3, 1_000, 8_000);

    /** The delay returned when no retry is worth it. */
    public static final long GIVE_UP = -1;

    private final int maxRetries;
    private final long baseMillis;
    private final long capMillis;

    public RetryPolicy(int maxRetries, long baseMillis, long capMillis) {
        if (maxRetries < 0 || baseMillis <= 0 || capMillis < baseMillis) {
            throw new IllegalArgumentException("retries >= 0, 0 < base <= cap");
        }
        this.maxRetries = maxRetries;
        this.baseMillis = baseMillis;
        this.capMillis = capMillis;
    }

    /**
     * The delay before the next attempt, or {@link #GIVE_UP}.
     *
     * @param retriesDone how many retries have already been made (0 after the first failure)
     */
    public long delayMillis(@NonNull MediaFailure failure, int retriesDone) {
        switch (failure) {
            case TRANSIENT:
                if (retriesDone >= maxRetries) return GIVE_UP;
                // base * 2^retriesDone, without overflowing for a large count
                return retriesDone >= 30 ? capMillis : Math.min(capMillis, baseMillis << retriesDone);
            case UNAUTHORIZED:
                return retriesDone == 0 && maxRetries > 0 ? baseMillis : GIVE_UP;
            default:
                return GIVE_UP;
        }
    }
}

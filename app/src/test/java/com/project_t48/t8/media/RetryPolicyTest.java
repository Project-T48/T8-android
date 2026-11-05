package com.project_t48.t8.media;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import org.junit.Test;

/**
 * When a media that could not be read is asked for again, and when to stop.
 */
public class RetryPolicyTest {

    private static final RetryPolicy STANDARD = RetryPolicy.STANDARD;

    @Test
    public void transientFailureIsRetriedThreeTimesWithADoublingDelay() {
        assertEquals(1_000, STANDARD.delayMillis(MediaFailure.TRANSIENT, 0));
        assertEquals(2_000, STANDARD.delayMillis(MediaFailure.TRANSIENT, 1));
        assertEquals(4_000, STANDARD.delayMillis(MediaFailure.TRANSIENT, 2));
        assertEquals(RetryPolicy.GIVE_UP, STANDARD.delayMillis(MediaFailure.TRANSIENT, 3));
        assertEquals(RetryPolicy.GIVE_UP, STANDARD.delayMillis(MediaFailure.TRANSIENT, 10));
    }

    @Test
    public void refusedSessionGetsOneRetry() {
        assertEquals(1_000, STANDARD.delayMillis(MediaFailure.UNAUTHORIZED, 0));
        assertEquals(RetryPolicy.GIVE_UP, STANDARD.delayMillis(MediaFailure.UNAUTHORIZED, 1));
    }

    @Test
    public void aFinalFailureIsNeverRetried() {
        for (int retriesDone = 0; retriesDone < 4; retriesDone++) {
            assertEquals(RetryPolicy.GIVE_UP, STANDARD.delayMillis(MediaFailure.NOT_FOUND, retriesDone));
            assertEquals(RetryPolicy.GIVE_UP, STANDARD.delayMillis(MediaFailure.UNREADABLE, retriesDone));
        }
    }

    @Test
    public void theDelayStopsAtTheCap() {
        final RetryPolicy patient = new RetryPolicy(100, 1_000, 8_000);
        assertEquals(8_000, patient.delayMillis(MediaFailure.TRANSIENT, 3));
        assertEquals(8_000, patient.delayMillis(MediaFailure.TRANSIENT, 20));
        // a large count does not overflow into a negative delay
        assertEquals(8_000, patient.delayMillis(MediaFailure.TRANSIENT, 63));
        assertEquals(8_000, patient.delayMillis(MediaFailure.TRANSIENT, 99));
    }

    @Test
    public void aPolicyWithoutRetriesGivesUpAtOnce() {
        final RetryPolicy none = new RetryPolicy(0, 1_000, 1_000);
        assertEquals(RetryPolicy.GIVE_UP, none.delayMillis(MediaFailure.TRANSIENT, 0));
        assertEquals(RetryPolicy.GIVE_UP, none.delayMillis(MediaFailure.UNAUTHORIZED, 0));
    }

    @Test
    public void aPolicyMustBeSane() {
        assertThrows(IllegalArgumentException.class, () -> new RetryPolicy(-1, 1_000, 8_000));
        assertThrows(IllegalArgumentException.class, () -> new RetryPolicy(3, 0, 8_000));
        assertThrows(IllegalArgumentException.class, () -> new RetryPolicy(3, 2_000, 1_000));
    }

    @Test
    public void theWholeWaitIsShortEnoughToStayInANetworkOutageSlot() {
        // 1 + 2 + 4 s: the screen does not seem stuck, and a network that comes back is caught
        long total = 0;
        for (int retriesDone = 0; ; retriesDone++) {
            final long delay = STANDARD.delayMillis(MediaFailure.TRANSIENT, retriesDone);
            if (delay == RetryPolicy.GIVE_UP) break;
            total += delay;
        }
        assertEquals(7_000, total);
    }
}

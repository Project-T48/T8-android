package com.project_t48.t8.fonction;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/** A row's timer is set on the time its message has left, between a quarter of a second and a minute. */
public class TimeDisplayDelayTest {

    @Test
    public void anUnlimitedMessageIsCheckedOncePerMinute() {
        assertEquals(fonctionTimeDisplay.MAX_CHECK_MS, fonctionTimeDisplay.nextCheckDelay(Long.MAX_VALUE));
        assertEquals(fonctionTimeDisplay.MAX_CHECK_MS, fonctionTimeDisplay.nextCheckDelay(3_600_000L));
    }

    @Test
    public void aMessageCloseToItsEndIsCheckedJustAfterIt() {
        assertEquals(30_001L, fonctionTimeDisplay.nextCheckDelay(30_000L));
        assertEquals(fonctionTimeDisplay.MIN_CHECK_MS, fonctionTimeDisplay.nextCheckDelay(10L));
        assertEquals(fonctionTimeDisplay.MIN_CHECK_MS, fonctionTimeDisplay.nextCheckDelay(0L));
    }
}

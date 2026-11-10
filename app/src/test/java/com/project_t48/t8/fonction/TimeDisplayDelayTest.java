package com.project_t48.t8.fonction;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/** Le minuteur d'une ligne se règle sur le temps qui reste à son message, entre un quart de seconde et une minute. */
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

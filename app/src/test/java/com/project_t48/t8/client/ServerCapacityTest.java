package com.project_t48.t8.client;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** A full HiF is told at most once every few minutes (HiF 2.0.0-beta-34). */
public class ServerCapacityTest {

    private static final long NOW = 1_763_100_000_000L;

    @Test
    public void theRefusalIsToldOnceThenAfterTheQuietTime() {
        assertTrue("never told", ServerCapacity.tellAgain(NOW, 0));
        assertFalse(ServerCapacity.tellAgain(NOW + 60_000, NOW));
        assertTrue(ServerCapacity.tellAgain(NOW + ServerCapacity.QUIET_MILLIS, NOW));
        assertTrue("the clock went back", ServerCapacity.tellAgain(NOW - 1, NOW));
    }
}

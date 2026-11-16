package com.project_t48.t8.client;

import org.junit.Test;

import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

/** The version of T8 goes with the requests T8 makes itself to HiF (HiF APRES-TESTS.md §13). */
public class ClientVersionTest {

    @Test
    public void theVersionIsAddedWithoutTouchingTheGivenHeaders() {
        final Map<String, String> given = Map.of("token", "t");
        final Map<String, String> sent = ClientVersion.with(given, "69");
        assertEquals("69", sent.get("T8-Version"));
        assertEquals("t", sent.get("token"));
        assertFalse(given.containsKey("T8-Version"));
        assertEquals(Map.of("T8-Version", "69"), ClientVersion.with(null, "69"));
    }
}

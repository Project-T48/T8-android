package com.project_t48.t8.client;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/**
 * The refusal of the key lock (HiF 2.0.0-beta-83): only {@code 1013 keys}, not the capacity, the maintenance or an
 * ordinary restart.
 */
public class AccountKeysTest {

    @Test
    public void onlyTheKeysReasonIsARefusalOfTheLock() {
        assertTrue(AccountKeys.refusedStream(1013, "keys"));
        assertFalse(AccountKeys.refusedStream(1013, "maintenance"));
        assertFalse(AccountKeys.refusedStream(1013, "server_full"));
        assertFalse(AccountKeys.refusedStream(1013, null));
        assertFalse(AccountKeys.refusedStream(1008, "keys"));
        assertFalse(AccountKeys.refusedStream(1001, "keys"));
    }
}

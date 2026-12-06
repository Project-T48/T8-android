package com.project_t48.t8.notify;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.List;

public class DeliveryCheckTest {

    @Test
    public void theRareAndRestrictedBucketsHoldBack() {
        assertFalse(DeliveryCheck.rare(10)); // active
        assertFalse(DeliveryCheck.rare(30)); // frequent
        assertTrue(DeliveryCheck.rare(40)); // rare
        assertTrue(DeliveryCheck.rare(45)); // restricted
    }

    /** The settings show only what the user can lift: the phone sleeping now is a moment. */
    @Test
    public void theSettingsShowOnlyWhatLasts() {
        assertEquals(List.of(DeliveryCheck.Cause.BATTERY_OPTIMISED), DeliveryCheck.lasting(List.of(
                DeliveryCheck.Cause.DOZING, DeliveryCheck.Cause.BATTERY_OPTIMISED, DeliveryCheck.Cause.POWER_SAVE)));
    }
}

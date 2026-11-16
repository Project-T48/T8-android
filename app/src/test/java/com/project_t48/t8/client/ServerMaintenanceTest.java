package com.project_t48.t8.client;

import com.projectt48.T6.model.modelMaintenance;

import org.junit.Test;

import java.util.TimeZone;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** What T8 says of a maintenance of HiF, and of a version HiF refuses (HiF APRES-TESTS.md §13). */
public class ServerMaintenanceTest {

    private static final long NOW = 1_800_000_000_000L;
    private static final long HOUR = 3_600_000L;

    @Test
    public void theMessageSaysUntilWhenThenThatItGoesOn() {
        assertEquals(ServerMaintenance.Kind.over, ServerMaintenance.kind(false, 60, NOW + HOUR, NOW));
        assertEquals(ServerMaintenance.Kind.until, ServerMaintenance.kind(true, 60, NOW + HOUR, NOW));
        assertEquals("past the end told", ServerMaintenance.Kind.longer, ServerMaintenance.kind(true, 60, NOW, NOW));
        assertEquals(ServerMaintenance.Kind.retry, ServerMaintenance.kind(true, 60, 0, NOW));
        assertEquals(ServerMaintenance.Kind.plain, ServerMaintenance.kind(true, 0, 0, NOW));
    }

    @Test
    public void theAlertSaysWhenTheDoorsCloseOrThatItIsCalledOff() {
        assertEquals(MaintenanceNotice.Kind.calledOff, MaintenanceNotice.kind(new modelMaintenance(0, 0), NOW));
        assertEquals(MaintenanceNotice.Kind.later, MaintenanceNotice.kind(new modelMaintenance(NOW + HOUR, 0), NOW));
        assertEquals(MaintenanceNotice.Kind.now, MaintenanceNotice.kind(new modelMaintenance(NOW, NOW + HOUR), NOW));
    }

    @Test
    public void aTimeOfTodayIsShownWithoutItsDate() {
        final TimeZone paris = TimeZone.getTimeZone("Europe/Paris");
        assertTrue(MaintenanceNotice.sameDay(NOW, NOW + HOUR, paris));
        assertFalse(MaintenanceNotice.sameDay(NOW, NOW + 24 * HOUR, paris));
    }

    @Test
    public void theUpdateScreenIsShownOnce() {
        final AtomicBoolean done = new AtomicBoolean();
        assertTrue(ServerVersion.firstTime(done));
        assertFalse(ServerVersion.firstTime(done));
    }
}

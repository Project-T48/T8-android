package com.project_t48.t8.alerts;

import com.projectt48.T6.enums.enumAlertType;

import org.junit.Test;

import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** Which kinds get a page, and the rule a page's switch follows. */
public class AlertCatalogueTest {

    @Test
    public void theKindsAPersonReadsHaveAPageTheTechnicalOnesNone() {
        for (enumAlertType type : enumAlertType.values()) {
            final boolean technical = type == enumAlertType.circleChange || type == enumAlertType.rightsChange;
            assertEquals(type.name(), !technical, AlertCatalogue.shown(type));
        }
        assertFalse(AlertCatalogue.shown(null));
    }

    @Test
    public void aNameThisVersionDoesNotKnowIsNoKind() {
        assertEquals(enumAlertType.maintenance, AlertCatalogue.kind("maintenance"));
        assertNull(AlertCatalogue.kind("tomorrowsKind"));
        assertNull(AlertCatalogue.kind(null));
    }

    @Test
    public void aStrongKindAlwaysComes() {
        assertFalse(AlertCatalogue.declinable(enumAlertType.maintenance));
        assertTrue(AlertCatalogue.receives(enumAlertType.maintenance, false, Set.of("maintenance")));
    }

    @Test
    public void aWeakKindComesWhenTheGlobalSettingIsOnAndItsPageDidNotDeclineIt() {
        final enumAlertType reminder = enumAlertType.eventReminder;
        assertTrue(AlertCatalogue.declinable(reminder));
        assertTrue(AlertCatalogue.receives(reminder, true, Set.of()));
        assertFalse(AlertCatalogue.receives(reminder, true, Set.of("eventReminder")));
        assertFalse(AlertCatalogue.receives(reminder, false, Set.of()));
        // another page's choice does not touch it
        assertTrue(AlertCatalogue.receives(reminder, true, Set.of("eventRequest")));
    }
}

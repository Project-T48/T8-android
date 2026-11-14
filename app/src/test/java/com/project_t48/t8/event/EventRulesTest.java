package com.project_t48.t8.event;

import com.project_t48.t8.R;
import com.projectt48.T6.model.modelCircleRights;
import com.projectt48.T6.model.modelEventPresence;
import com.projectt48.T6.model.modelGroupEvent;
import com.projectt48.T7.api.events;

import org.junit.Test;

import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** The event screens' decisions (HiF APRES-TESTS.md §1). */
public class EventRulesTest {

    private static final long NOW = 1_800_000_000_000L;
    private static final long HOUR = 3_600_000L;
    private static final String SECRET = "00112233445566778899aabbccddeeff00112233";

    private static modelCircleRights rights(boolean complexContent) {
        return new modelCircleRights("c", 1, false, false, 1, 1, 1, 1, List.of(), Map.of("event", 2.5), complexContent);
    }

    @Test
    public void creatingNeedsThePurchaseAndAGroupThatAllowsEvents() {
        assertTrue(EventRules.canCreate(rights(true), true));
        assertFalse(EventRules.canCreate(rights(false), true));
        assertFalse(EventRules.canCreate(rights(true), false));
        assertFalse(EventRules.canCreate(null, true));
    }

    @Test
    public void aDefinitionIsCheckedBeforeItIsSent() {
        assertEquals(0, EventRules.problemOf("Picnic", "", true, NOW + HOUR, 2, 168, 0, NOW));
        assertEquals(R.string.event_problem_title, EventRules.problemOf("", "", true, NOW + HOUR, 2, 168, 0, NOW));
        assertEquals(R.string.event_problem_title, EventRules.problemOf("x".repeat(121), "", true, NOW + HOUR, 2, 168, 0, NOW));
        assertEquals(R.string.event_problem_description, EventRules.problemOf("A", "d".repeat(2001), true, NOW + HOUR, 2, 168, 0, NOW));
        assertEquals(R.string.event_problem_place, EventRules.problemOf("A", "", false, NOW + HOUR, 2, 168, 0, NOW));
        assertEquals("no start chosen", R.string.event_problem_start, EventRules.problemOf("A", "", true, -1, 2, 168, 0, NOW));
        assertEquals(R.string.event_problem_start, EventRules.problemOf("A", "", true, NOW + 400 * 24 * HOUR, 2, 168, 0, NOW));
        assertEquals(R.string.event_problem_end, EventRules.problemOf("A", "", true, NOW + HOUR, 49, 48, 0, NOW));
        assertEquals(R.string.event_problem_places, EventRules.problemOf("A", "", true, NOW + HOUR, 2, 168, -1, NOW));

        assertEquals("no hour allowed", R.string.event_problem_end, EventRules.problemOf("A", "", true, NOW + HOUR, 1, 0, 0, NOW));
        // a circle of 4 display hours allows 4 days
        assertEquals(96, EventRules.maxHours(new modelCircleRights("c", 1, false, false, 4 * HOUR, 1, 1, 1, List.of())));
        assertEquals(0, EventRules.maxHours(null));
        assertTrue(EventRules.mayDelete("carl", "ana", "carl"));
        assertTrue(EventRules.mayDelete("ana", "ana", null));
        assertFalse(EventRules.mayDelete("bob", "ana", "carl"));
        assertFalse(EventRules.mayDelete(null, "ana", "carl"));

        assertEquals(0, EventRules.placesOf(""));
        assertEquals(0, EventRules.placesOf(null));
        assertEquals(12, EventRules.placesOf(" 12 "));
        assertEquals(-1, EventRules.placesOf("douze"));
    }

    @Test
    public void theAuthorShowsTheCodeOfTheServersClockAndTheParticipantTypesIt() {
        final modelGroupEvent event = new modelGroupEvent();
        event.setIdEvent("e1");
        event.setPresenceSecret(SECRET);
        // this device is 25 s late on the server
        final long offset = 25_000L;
        final String code = EventRules.codeNow(event, NOW - offset, offset);
        assertEquals(modelEventPresence.code(SECRET, modelEventPresence.step(NOW)), code);
        assertEquals(10, EventRules.secondsLeft(NOW - offset, offset));
        assertEquals(1, EventRules.secondsLeft(NOW + 9_500L, 0));

        assertTrue(EventRules.isCode(" 012345 "));
        assertFalse(EventRules.isCode("12345"));
        assertFalse(EventRules.isCode("12345a"));
        final String payload = EventRules.typedPayload("e1", "012345", NOW - offset, offset);
        assertEquals("hifevent:e1:" + modelEventPresence.step(NOW) + ":012345", payload);
        assertEquals("e1", events.scannedEvent(payload));

        final modelGroupEvent notAuthor = new modelGroupEvent();
        assertEquals("", EventRules.codeNow(notAuthor, NOW, 0));
    }

    @Test
    public void presenceIsOfferedAtTheRightTimeOnceOnly() {
        final modelGroupEvent event = new modelGroupEvent();
        event.setPresenceProof(true);
        event.setStartsAt(NOW + HOUR);
        event.setEndsAt(NOW + 3 * HOUR);
        assertFalse("too early", EventRules.canProvePresence(event, NOW));
        assertTrue("30 minutes before", EventRules.canProvePresence(event, NOW + HOUR / 2));
        assertTrue(EventRules.canProvePresence(event, NOW + 2 * HOUR));
        assertFalse("over", EventRules.canProvePresence(event, NOW + 3 * HOUR));
        event.setMyPresent(true);
        assertFalse("already proven", EventRules.canProvePresence(event, NOW + 2 * HOUR));
        event.setMyPresent(false);
        event.setPresenceProof(false);
        assertFalse("no proof asked", EventRules.canProvePresence(event, NOW + 2 * HOUR));
    }

    @Test
    public void everyRefusalOfHifHasItsSentence() {
        for (String reason : List.of(events.REASON_FORBIDDEN, events.REASON_COMPLEX, events.REASON_RIGHTS,
                events.REASON_POINTS, events.REASON_TOO_MANY, events.REASON_TITLE, events.REASON_DESCRIPTION,
                events.REASON_PLACE, events.REASON_START, events.REASON_END, events.REASON_PLACES, events.REASON_ACCESS,
                events.REASON_CIRCLE13, events.REASON_PAST, events.REASON_REFUSED, events.REASON_PROOF, events.REASON_TIME,
                events.REASON_CODE, events.REASON_FAR, events.REASON_PRESENT)) {
            assertTrue(reason, EventRules.refusalOf(reason) != 0);
        }
        assertEquals(0, EventRules.refusalOf("sql"));
        assertEquals(0, EventRules.refusalOf(null));
    }
}

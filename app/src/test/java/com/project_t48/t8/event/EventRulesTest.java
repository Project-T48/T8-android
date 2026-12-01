package com.project_t48.t8.event;

import com.project_t48.t8.R;
import com.projectt48.T6.enums.enumEventPrivate;
import com.projectt48.T6.enums.enumEventRegistration;
import com.projectt48.T6.model.modelCircleRights;
import com.projectt48.T6.model.modelGroupEvent;
import com.projectt48.T7.api.events;

import org.junit.Test;

import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** The event screens' decisions (HiF CARTE.md §4). */
public class EventRulesTest {

    private static final long NOW = 1_800_000_000_000L;
    private static final long HOUR = 3_600_000L;

    private static modelCircleRights rights(boolean complexContent) {
        return new modelCircleRights("c", 1, false, false, 1, 1, 1, 1, List.of(), Map.of("event", 2.5), complexContent);
    }

    /** The usual durations are offered only when the circle allows them (part 7, « Puces + − / + »). */
    @Test
    public void lesDureesUsuellesSuiventLeCercle() {
        assertEquals(List.of(), EventRules.durationChips(0));
        assertEquals(List.of(1, 2, 4), EventRules.durationChips(23));
        assertEquals(List.of(1, 2, 4, 24), EventRules.durationChips(24));
        assertEquals(List.of(1, 2, 4, 24), EventRules.durationChips(72));
    }

    @Test
    public void uneDureeSeLitEnJoursEtHeures() {
        assertEquals(List.of(0, 3), List.of(EventRules.split(3)[0], EventRules.split(3)[1]));
        assertEquals(List.of(1, 0), List.of(EventRules.split(24)[0], EventRules.split(24)[1]));
        assertEquals(List.of(1, 6), List.of(EventRules.split(30)[0], EventRules.split(30)[1]));
        assertEquals(List.of(0, 0), List.of(EventRules.split(-5)[0], EventRules.split(-5)[1]));
    }

    private static modelGroupEvent event(String author, enumEventRegistration mine, long startsAt, long endsAt) {
        final modelGroupEvent event = new modelGroupEvent();
        event.setIdEvent("e1");
        event.setIdAuthor(author);
        event.setMyState(mine);
        event.setStartsAt(startsAt);
        event.setEndsAt(endsAt);
        return event;
    }

    private static int problem(enumEventPrivate kind, String value) {
        return EventRules.problemOf("Picnic", "", true, NOW + HOUR, 2, 168, kind, value, NOW);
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
        assertEquals(0, problem(enumEventPrivate.none, ""));
        assertEquals(R.string.event_problem_title, EventRules.problemOf("", "", true, NOW + HOUR, 2, 168,
                enumEventPrivate.none, "", NOW));
        assertEquals(R.string.event_problem_description, EventRules.problemOf("A", "x".repeat(2001), true, NOW + HOUR,
                2, 168, enumEventPrivate.none, "", NOW));
        assertEquals(R.string.event_problem_place, EventRules.problemOf("A", "", false, NOW + HOUR, 2, 168,
                enumEventPrivate.none, "", NOW));
        assertEquals(R.string.event_problem_start, EventRules.problemOf("A", "", true, NOW - 1, 2, 168,
                enumEventPrivate.none, "", NOW));
        assertEquals(R.string.event_problem_start, EventRules.problemOf("A", "", true, -1, 2, 168,
                enumEventPrivate.none, "", NOW));
        assertEquals(R.string.event_problem_end, EventRules.problemOf("A", "", true, NOW + HOUR, 169, 168,
                enumEventPrivate.none, "", NOW));
        assertEquals(R.string.event_problem_end, EventRules.problemOf("A", "", true, NOW + HOUR, 1, 0,
                enumEventPrivate.none, "", NOW));
    }

    @Test
    public void thePrivateContentIsATextAnHttpsAddressOrASurvey() {
        assertEquals(0, problem(enumEventPrivate.text, "Door code 1234"));
        assertEquals(R.string.event_problem_private_text, problem(enumEventPrivate.text, "  "));
        assertEquals(R.string.event_problem_private_text, problem(enumEventPrivate.text, "x".repeat(1001)));
        assertEquals(0, problem(enumEventPrivate.url, "https://example.org/a"));
        assertEquals(R.string.event_problem_private_url, problem(enumEventPrivate.url, "http://example.org"));
        assertEquals(R.string.event_problem_private_url, problem(enumEventPrivate.url, "example.org"));
        assertEquals(R.string.event_problem_private_url, problem(enumEventPrivate.url, null));
        assertEquals(0, problem(enumEventPrivate.survey, "s1"));
        assertEquals(R.string.event_problem_private_survey, problem(enumEventPrivate.survey, ""));
        assertFalse(EventRules.httpsAddress("https://"));
        assertTrue(EventRules.httpsAddress("HTTPS://Example.org"));
    }

    @Test
    public void aMemberAsksOnceAndWithdrawsARequestOrARegistration() {
        assertTrue(EventRules.canRequest(event("ana", enumEventRegistration.none, NOW + HOUR, NOW + 2 * HOUR), "bob", NOW));
        assertFalse("not to their own event", EventRules.canRequest(
                event("ana", enumEventRegistration.none, NOW + HOUR, NOW + 2 * HOUR), "ana", NOW));
        assertFalse("a refusal is final", EventRules.canRequest(
                event("ana", enumEventRegistration.refused, NOW + HOUR, NOW + 2 * HOUR), "bob", NOW));
        assertFalse("a withdrawal is final, like leaving a group", EventRules.canRequest(
                event("ana", enumEventRegistration.withdrawn, NOW + HOUR, NOW + 2 * HOUR), "bob", NOW));
        assertFalse(EventRules.canWithdraw(event("ana", enumEventRegistration.withdrawn, NOW + HOUR, NOW + 2 * HOUR), NOW));
        assertFalse("over", EventRules.canRequest(event("ana", enumEventRegistration.none, NOW - 2 * HOUR, NOW), "bob", NOW));
        assertFalse(EventRules.canRequest(event("ana", enumEventRegistration.none, NOW + HOUR, NOW + 2 * HOUR), null, NOW));

        assertTrue(EventRules.canWithdraw(event("ana", enumEventRegistration.requested, NOW + HOUR, NOW + 2 * HOUR), NOW));
        assertTrue(EventRules.canWithdraw(event("ana", enumEventRegistration.accepted, NOW + HOUR, NOW + 2 * HOUR), NOW));
        assertFalse(EventRules.canWithdraw(event("ana", enumEventRegistration.refused, NOW + HOUR, NOW + 2 * HOUR), NOW));
        assertFalse(EventRules.canWithdraw(event("ana", enumEventRegistration.accepted, NOW - 2 * HOUR, NOW), NOW));
    }

    @Test
    public void anAcceptedRegistrantArrivesFromHalfAnHourBeforeTheStartUntilTheEnd() {
        final long start = NOW + HOUR;
        final long end = NOW + 3 * HOUR;
        assertTrue(EventRules.canArrive(event("ana", enumEventRegistration.accepted, start, end), start - 30 * 60_000L));
        assertTrue(EventRules.canArrive(event("ana", enumEventRegistration.accepted, start, end), end - 1));
        assertFalse(EventRules.canArrive(event("ana", enumEventRegistration.accepted, start, end), start - 31 * 60_000L));
        assertFalse(EventRules.canArrive(event("ana", enumEventRegistration.accepted, start, end), end));
        assertFalse(EventRules.canArrive(event("ana", enumEventRegistration.requested, start, end), start));
    }

    @Test
    public void eachStateHasItsSentence() {
        assertEquals(0, EventRules.stateOf(event("ana", enumEventRegistration.none, NOW, NOW + HOUR)));
        assertEquals(R.string.event_my_requested, EventRules.stateOf(event("ana", enumEventRegistration.requested, NOW, NOW + HOUR)));
        assertEquals(R.string.event_my_refused, EventRules.stateOf(event("ana", enumEventRegistration.refused, NOW, NOW + HOUR)));
        assertEquals(R.string.event_my_withdrawn, EventRules.stateOf(event("ana", enumEventRegistration.withdrawn, NOW, NOW + HOUR)));
        final modelGroupEvent accepted = event("ana", enumEventRegistration.accepted, NOW, NOW + HOUR);
        assertEquals(R.string.event_my_accepted, EventRules.stateOf(accepted));
        accepted.setMyArrived(true);
        assertEquals(R.string.event_my_arrived, EventRules.stateOf(accepted));
    }

    @Test
    public void everyRefusalOfHiFHasASentence() {
        for (String reason : List.of(events.REASON_DISABLED, events.REASON_FORBIDDEN, events.REASON_COMPLEX,
                events.REASON_RIGHTS, events.REASON_POINTS, events.REASON_TOO_MANY, events.REASON_TITLE,
                events.REASON_DESCRIPTION, events.REASON_PLACE, events.REASON_ZONE, events.REASON_START,
                events.REASON_END, events.REASON_PRIVATE, events.REASON_ACCESS, events.REASON_CIRCLE13,
                events.REASON_PAST, events.REASON_REFUSED, events.REASON_AUTHOR, events.REASON_EXIST, events.REASON_WITHDRAWN,
                events.REASON_STATE, events.REASON_REGISTERED, events.REASON_TIME, events.REASON_FAR)) {
            assertTrue(reason, EventRules.refusalOf(reason) != 0);
        }
        assertEquals(0, EventRules.refusalOf("something else"));
        assertEquals(0, EventRules.refusalOf(null));
    }

    @Test
    public void thePlaceShownIsFittedToTheZonesServed() {
        final com.projectt48.T6.model.modelMapZone zone = new com.projectt48.T6.model.modelMapZone();
        assertTrue("no rectangle: HiF decides", com.project_t48.t8.map.MapRules.inside(zone, 40, -74));
        zone.setWest(-5.2);
        zone.setSouth(41.3);
        zone.setEast(9.6);
        zone.setNorth(51.1);
        assertTrue(com.project_t48.t8.map.MapRules.inside(zone, 45.76, 4.84));
        assertFalse(com.project_t48.t8.map.MapRules.inside(zone, 40, -74));
    }

    /** The card of an event (part 7, « Cartes avec la date »): its phase and this account's registration in chips. */
    @Test
    public void theChipsOfACardSayThePhaseAndTheRegistration() {
        final modelGroupEvent coming = event("bob", enumEventRegistration.none, NOW + HOUR, NOW + 2 * HOUR);
        assertEquals(EventRules.Phase.coming, EventRules.phase(coming, NOW));
        assertEquals(EventRules.Phase.ongoing, EventRules.phase(coming, NOW + HOUR));
        assertEquals("the end is past", EventRules.Phase.past, EventRules.phase(coming, NOW + 2 * HOUR));
        assertEquals(R.string.event_chip_coming, EventRules.phaseChip(EventRules.Phase.coming));
        assertEquals(R.string.event_chip_past, EventRules.phaseChip(EventRules.Phase.past));

        assertEquals(0, EventRules.chipOf(coming));
        assertEquals(R.string.event_chip_requested, EventRules.chipOf(event("bob", enumEventRegistration.requested, NOW, NOW)));
        final modelGroupEvent accepted = event("bob", enumEventRegistration.accepted, NOW, NOW);
        assertEquals(R.string.event_chip_accepted, EventRules.chipOf(accepted));
        accepted.setMyArrived(true);
        assertEquals(R.string.event_chip_arrived, EventRules.chipOf(accepted));
        assertEquals(R.string.event_chip_refused, EventRules.chipOf(event("bob", enumEventRegistration.refused, NOW, NOW)));
        assertEquals(R.string.event_chip_withdrawn, EventRules.chipOf(event("bob", enumEventRegistration.withdrawn, NOW, NOW)));
    }

    /** The date column and the hours of a card, in the phone's zone and language. */
    @Test
    public void theDateColumnAndTheHours() {
        final java.time.ZoneId paris = java.time.ZoneId.of("Europe/Paris");
        final java.util.Locale french = java.util.Locale.FRANCE;
        // 2026-12-12 18:00 in Paris
        final long start = java.time.ZonedDateTime.of(2026, 12, 12, 18, 0, 0, 0, paris).toInstant().toEpochMilli();
        assertEquals("12", EventTexts.day(start, paris));
        assertEquals("déc.", EventTexts.month(start, paris, french));
        assertEquals("18:00 \u2013 21:00", EventTexts.hours(start, start + 3 * HOUR, paris, french));
        assertEquals("18:00 \u2013 13 déc. 02:00", EventTexts.hours(start, start + 8 * HOUR, paris, french));
    }
}

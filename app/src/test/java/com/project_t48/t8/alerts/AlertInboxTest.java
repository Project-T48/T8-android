package com.project_t48.t8.alerts;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.Gson;
import com.projectt48.T6.enums.enumAlertType;

import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import com.projectt48.T7.chat.TempleKey;

/** The Alerts section's content with a file played by the test (written as Gson writes it); everything on the caller. */
public class AlertInboxTest {

    private static final long NOW = 1_800_000_000_000L;
    private static final long DAY = TimeUnit.DAYS.toMillis(1);
    private static final Gson GSON = new Gson();

    /** The file as JSON, like the real one: nothing shared between a reading and the next. */
    private String file;
    private int changes;
    private AlertInbox inbox;

    @Before
    public void build() {
        file = null;
        changes = 0;
        inbox = new AlertInbox(new AlertInbox.Store() {
            @Nullable
            @Override
            public AlertInbox.Content load() {
                return file == null ? null : GSON.fromJson(file, AlertInbox.Content.class);
            }

            @Override
            public void save(@NonNull AlertInbox.Content content) {
                file = GSON.toJson(content);
            }
        }, Runnable::run, Runnable::run);
        inbox.addListener(() -> changes++);
    }

    private static InboxAlert alert(String id, enumAlertType type, long at) {
        return new InboxAlert(id, type.name(), at, "{}", false);
    }

    @Test
    public void anAlertIsFiledOnceWhetherItComesLiveOrFromTheHistory() {
        inbox.add(alert("a1", enumAlertType.eventReminder, NOW - 1000), NOW);
        inbox.merge(List.of(alert("a1", enumAlertType.eventReminder, NOW - 1000),
                alert("a2", enumAlertType.eventReminder, NOW - 500)), 30, NOW);
        inbox.add(alert("a2", enumAlertType.eventReminder, NOW - 500), NOW);

        assertEquals(2, inbox.alerts(enumAlertType.eventReminder).size());
        assertEquals(2, inbox.unread());
    }

    @Test
    public void aPageAppearsWithTheFirstAlertOfItsKindInTheCatalogueOrder() {
        assertTrue(inbox.pages().isEmpty());
        inbox.add(alert("m", enumAlertType.maintenance, NOW), NOW);
        assertEquals(List.of(enumAlertType.maintenance), inbox.pages());
        inbox.add(alert("r", enumAlertType.eventRequest, NOW), NOW);
        assertEquals(List.of(enumAlertType.eventRequest, enumAlertType.maintenance), inbox.pages());
        assertEquals(2, changes);
    }

    @Test
    public void theTechnicalKindsGetNoPage() {
        inbox.add(alert("c", enumAlertType.circleChange, NOW), NOW);
        inbox.add(alert("r", enumAlertType.rightsChange, NOW), NOW);
        assertTrue(inbox.pages().isEmpty());
        assertNull(file);
        assertEquals(0, changes);
    }

    @Test
    public void aPageListsNewestFirstAndOpeningItMarksOnlyItsAlertsRead() {
        inbox.add(alert("old", enumAlertType.eventRequest, NOW - 2000), NOW);
        inbox.add(alert("new", enumAlertType.eventRequest, NOW - 1000), NOW);
        inbox.add(alert("m", enumAlertType.maintenance, NOW - 1500), NOW);

        final List<InboxAlert> requests = inbox.alerts(enumAlertType.eventRequest);
        assertEquals("new", requests.get(0).id());
        assertEquals("old", requests.get(1).id());
        assertEquals(2, inbox.unread(enumAlertType.eventRequest));

        inbox.markRead(enumAlertType.eventRequest.name());
        assertEquals(0, inbox.unread(enumAlertType.eventRequest));
        assertEquals(1, inbox.unread(enumAlertType.maintenance));
        assertEquals(1, inbox.unread());
        // the alert the screen held is not changed under it
        assertFalse(requests.get(0).read());
        assertTrue(inbox.alerts(enumAlertType.eventRequest).get(0).read());
    }

    @Test
    public void markingAPageWithNothingUnreadWritesNothing() {
        inbox.add(alert("m", enumAlertType.maintenance, NOW), NOW);
        inbox.markRead(enumAlertType.maintenance.name());
        final String written = file;
        final int before = changes;
        inbox.markRead(enumAlertType.maintenance.name());
        assertEquals(written, file);
        assertEquals(before, changes);
    }

    @Test
    public void theDaysHiFKeepsAreTakenAndOlderAlertsLeave() {
        inbox.add(alert("old", enumAlertType.eventReminder, NOW - 10 * DAY), NOW);
        assertEquals(AlertInbox.DEFAULT_KEEP_DAYS, inbox.keepDays());

        inbox.merge(List.of(alert("recent", enumAlertType.eventReminder, NOW - DAY)), 7, NOW);

        assertEquals(7, inbox.keepDays());
        final List<InboxAlert> left = inbox.alerts(enumAlertType.eventReminder);
        assertEquals(1, left.size());
        assertEquals("recent", left.get(0).id());
    }

    @Test
    public void aKindKeepsItsMostRecentAlertsOnly() {
        final List<InboxAlert> many = new ArrayList<>();
        for (int i = 0; i < AlertInbox.MAX_PER_KIND + 5; i++) {
            many.add(alert("r" + i, enumAlertType.eventReminder, NOW - DAY + i));
        }
        inbox.merge(many, 30, NOW);
        inbox.add(alert("m", enumAlertType.maintenance, NOW - 2 * DAY), NOW);

        final List<InboxAlert> reminders = inbox.alerts(enumAlertType.eventReminder);
        assertEquals(AlertInbox.MAX_PER_KIND, reminders.size());
        assertEquals("r" + (AlertInbox.MAX_PER_KIND + 4), reminders.get(0).id());
        // another kind is not pushed out by them
        assertEquals(1, inbox.alerts(enumAlertType.maintenance).size());
    }

    @Test
    public void clearingAPageRemovesItButHiFIsNotAskedForItsAlertsAgain() {
        inbox.add(alert("r", enumAlertType.eventRequest, NOW - 1000), NOW);
        inbox.add(alert("m", enumAlertType.maintenance, NOW - 3000), NOW);

        inbox.clear(enumAlertType.eventRequest.name());

        assertEquals(List.of(enumAlertType.maintenance), inbox.pages());
        final long[] after = {-1};
        inbox.since(from -> after[0] = from);
        // from the most recent alert ever filed (less a millisecond: two alerts may share it), not the oldest left
        assertEquals(NOW - 1001, after[0]);
    }

    @Test
    public void aPageTakingBackItsHistoryFilesOlderAlertsInTheirPlace() {
        inbox.add(alert("recent", enumAlertType.eventReminder, NOW - 1000), NOW);
        // the page was off: HiF kept two more, older ones
        inbox.merge(List.of(alert("older", enumAlertType.eventReminder, NOW - 5000),
                alert("recent", enumAlertType.eventReminder, NOW - 1000),
                alert("middle", enumAlertType.eventReminder, NOW - 3000)), 30, NOW);

        final List<InboxAlert> reminders = inbox.alerts(enumAlertType.eventReminder);
        assertEquals(List.of("recent", "middle", "older"), reminders.stream().map(InboxAlert::id).toList());
        final long[] after = {-1};
        inbox.since(from -> after[0] = from);
        assertEquals(NOW - 1001, after[0]);
    }

    @Test
    public void whatAClearedPageHeldNeverComesBackButItsNextAlertsDo() {
        inbox.add(alert("r1", enumAlertType.eventReminder, NOW - 2000), NOW);
        inbox.add(alert("m", enumAlertType.maintenance, NOW - 2500), NOW);
        inbox.clear(enumAlertType.eventReminder.name());

        // the page comes back on and takes back the whole history HiF keeps
        inbox.merge(List.of(alert("r0", enumAlertType.eventReminder, NOW - 3000),
                alert("r1", enumAlertType.eventReminder, NOW - 2000),
                alert("r2", enumAlertType.eventReminder, NOW - 500)), 30, NOW);
        inbox.add(alert("r3", enumAlertType.eventReminder, NOW - 100), NOW);

        assertEquals(List.of("r3", "r2"), inbox.alerts(enumAlertType.eventReminder).stream()
                .map(InboxAlert::id).toList());
        // another page is not touched by it
        assertEquals(1, inbox.alerts(enumAlertType.maintenance).size());
        // and the mark outlives the file being read again
        inbox.refresh();
        inbox.merge(List.of(alert("r1", enumAlertType.eventReminder, NOW - 2000)), 30, NOW);
        assertEquals(2, inbox.alerts(enumAlertType.eventReminder).size());
    }

    @Test
    public void anEmptySectionAsksForEverythingKept() {
        final long[] after = {-1};
        inbox.since(from -> after[0] = from);
        assertEquals(0, after[0]);
    }

    @Test
    public void aFileOfAnotherVersionLosesOnlyItsIncompleteEntries() {
        file = "{\"keepDays\":0,\"alerts\":[{\"id\":\"ok\",\"type\":\"maintenance\",\"at\":" + NOW + ",\"body\":\"{}\"},"
                + "{\"type\":\"maintenance\",\"at\":" + NOW + "},null]}";
        inbox.refresh();
        assertEquals(1, inbox.alerts(enumAlertType.maintenance).size());
        assertEquals(AlertInbox.DEFAULT_KEEP_DAYS, inbox.keepDays());
    }

    @Test
    public void theAlertsOfAnInstanceAreKeptApartAndNeverMoveTheMainServersHistory() {
        final String b = "https://B.exemple.org/";
        inbox.add(alert("a1", enumAlertType.eventReminder, NOW - 5000), NOW);
        // the same id from another instance is another alert
        inbox.add(new InboxAlert(TempleKey.of(b, "a1"), "eventReminder", NOW - 1000, "{}",
                false, b), NOW);
        assertEquals(2, inbox.alerts(enumAlertType.eventReminder).size());
        assertEquals("https://b.exemple.org", inbox.alerts(enumAlertType.eventReminder).get(0).server());

        final long[] after = {-1};
        inbox.since(from -> after[0] = from);
        assertEquals("the main server asks from its own last alert", NOW - 5000 - 1, after[0]);
        inbox.since("https://b.exemple.org", from -> after[0] = from);
        assertEquals(NOW - 1000 - 1, after[0]);
        inbox.since("https://c.exemple.org", from -> after[0] = from);
        assertEquals("an instance without alert asks for everything HiF keeps", 0, after[0]);

        // read and filed again, the instance's alert keeps where it came from
        inbox.markRead(enumAlertType.eventReminder.name());
        inbox.refresh();
        assertEquals("https://b.exemple.org", inbox.alerts(enumAlertType.eventReminder).get(0).server());
        assertTrue(inbox.alerts(enumAlertType.eventReminder).get(0).read());
    }
}

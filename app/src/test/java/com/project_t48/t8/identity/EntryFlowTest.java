package com.project_t48.t8.identity;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.settings.ServerAddress;
import com.projectt48.T7.records.identityEntry;
import com.projectt48.T7.records.identityHeld;
import com.projectt48.T7.records.result;
import com.projectt48.T7.records.serverCard;

import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** A visit to a secondary, its master and the secondary played by the test; one server at a time, nothing left open. */
public class EntryFlowTest {

    private static final String MASTER = "https://a.exemple.org/";
    private static final String SECONDARY = "https://b.exemple.org/";
    private static final identityEntry ENTRY = new identityEntry("g-1", 3, "c4", "https://a.exemple.org", true, false);

    /** Every call, in order, as "server:call". */
    private final List<String> calls = new ArrayList<>();
    private final List<String> steps = new ArrayList<>();
    private String failAt;
    private String failReason;
    private serverCard card;
    private String ticketAud;
    private int ticketMajor = -1;
    private String secondaryAsked;
    private EntryFlow.Step failedStep;
    private String failedReason;
    private EntryFlow.Visit visit;
    private EntryFlow flow;

    @Before
    public void build() {
        failAt = null;
        card = new serverCard("hif-b", "https://b.exemple.org", "ABCDEFGH12345678", 2);
        final EntryFlow.Master master = new EntryFlow.Master() {
            @Override
            public result<identityHeld> held() {
                return answer("A:held", new identityHeld("g-1", 3, "card", "copy", List.of("birth"), List.of()));
            }

            @Override
            public result<List<String>> ticket(String aud, int major) {
                ticketAud = aud;
                ticketMajor = major;
                return answer("A:ticket", List.of("chain", "card", "ticket"));
            }

            @NonNull
            @Override
            public String address() {
                return MASTER;
            }
        };
        flow = new EntryFlow(master, url -> {
            secondaryAsked = url;
            return new EntryFlow.Secondary() {
                @Override
                public result<serverCard> card() {
                    return answer("B:card", card);
                }

                @Override
                public result<identityEntry> enter(List<String> bundle) {
                    assertEquals(List.of("chain", "card", "ticket"), bundle);
                    return answer("B:enter", ENTRY);
                }

                @Override
                public result<Double> points(String idUser) {
                    assertEquals("g-1", idUser);
                    return answer("B:points", 12.5);
                }

                @Override
                public result<Boolean> close() {
                    return answer("B:close", true);
                }
            };
        }, ServerAddress::authority);
    }

    private <T> result<T> answer(String call, T value) {
        calls.add(call);
        return call.equals(failAt) ? result.failure(failReason) : result.success(value);
    }

    private void run(String server) {
        flow.run(server, new EntryFlow.Progress() {
            @Override
            public void step(@NonNull EntryFlow.Step step) {
                steps.add(step.name());
            }

            @Override
            public void failed(@NonNull EntryFlow.Step step, @Nullable String reason) {
                failedStep = step;
                failedReason = reason;
            }

            @Override
            public void done(@NonNull EntryFlow.Visit seen) {
                visit = seen;
            }
        });
    }

    @Test
    public void aVisitGoesOneServerAfterTheOtherAndClosesBehindIt() {
        run(SECONDARY);

        assertEquals(List.of("A:held", "B:card", "A:ticket", "B:enter", "B:points", "B:close"), calls);
        assertEquals(List.of("CHECK", "CARD", "TICKET", "ENTER", "READ", "CLOSE"), steps);
        assertEquals(SECONDARY, secondaryAsked);
        // the ticket names the address the other server gives itself
        assertEquals("https://b.exemple.org", ticketAud);
        assertEquals("the master is told the other server's major version", 2, ticketMajor);
        assertNotNull(visit);
        assertEquals("https://b.exemple.org", visit.server());
        assertEquals("ABCD EFGH 1234 5678", visit.fingerprint());
        assertEquals(ENTRY, visit.entry());
        assertEquals(12.5, visit.points(), 0.0);
        assertNull(failedStep);
    }

    @Test
    public void anAccountThatDoesNotWorkHereStopsBeforeTheOtherServerIsAsked() {
        failAt = "A:held";
        failReason = "unknown";
        run(SECONDARY);
        assertEquals(List.of("A:held"), calls);
        assertNull(secondaryAsked);
        assertEquals(EntryFlow.Step.CHECK, failedStep);
        assertEquals("unknown", failedReason);
    }

    @Test
    public void anUnreachableOtherServerCostsNoTicket() {
        failAt = "B:card";
        failReason = "network";
        run(SECONDARY);
        assertEquals(List.of("A:held", "B:card"), calls);
        assertEquals(EntryFlow.Step.CARD, failedStep);
    }

    @Test
    public void aServerWithoutKeyOrPublicAddressCannotTakeAnIdentity() {
        card = new serverCard("hif-b", "https://b.exemple.org", null);
        run(SECONDARY);
        assertEquals(EntryFlow.NO_KEY, failedReason);

        card = new serverCard("hif-b", "", "ABCD");
        run(SECONDARY);
        assertEquals(EntryFlow.NO_ORIGIN, failedReason);
        assertTrue(calls.stream().noneMatch(call -> call.equals("A:ticket")));
    }

    @Test
    public void theServerThisPhoneIsOnIsNoOtherServerWhateverItsAddressSays() {
        // another way of writing the master's address
        card = new serverCard("hif-a", "https://a.exemple.org", "ABCD");
        run("https://a.exemple.org:443/");
        assertEquals(EntryFlow.SELF, failedReason);
        assertTrue(calls.stream().noneMatch(call -> call.equals("A:ticket")));
    }

    @Test
    public void aRefusedEntryLeavesNothingToClose() {
        failAt = "B:enter";
        failReason = "entryRefused:EXPIRED";
        run(SECONDARY);
        assertEquals(List.of("A:held", "B:card", "A:ticket", "B:enter"), calls);
        assertEquals(EntryFlow.Step.ENTER, failedStep);
        assertNull(visit);
    }

    @Test
    public void unreadablePointsStillGiveTheVisitAndTheSessionIsStillClosed() {
        failAt = "B:points";
        failReason = "sql";
        run(SECONDARY);
        assertTrue(calls.contains("B:close"));
        assertNotNull(visit);
        assertNull(visit.points());
    }
}

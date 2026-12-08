package com.project_t48.t8.instances;

import com.projectt48.T7.identity.CrossingFlow;
import com.projectt48.T7.records.identityEntry;
import com.projectt48.T7.records.result;
import com.projectt48.T7.records.serverCard;
import com.projectt48.T7.records.serverResponse;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** The account on another instance: entered on demand, the key pinned, entered again when the server forgets it. */
public class InstanceLinkTest {

    private static final String KID = "ABCDEFGH12345678";
    /** The key as the visit kept it: the fingerprint the user reads. */
    private static final String KEY = new serverCard("hif-b", "https://b.exemple.org", KID, 2).fingerprint();

    /** What the master and the other server were asked, in order. */
    private final List<String> calls = new ArrayList<>();
    private serverCard card = new serverCard("hif-b", "https://b.exemple.org", KID, 2);
    private result<List<String>> ticket = result.success(List.of("bundle"));
    private int entries = 0;

    private final InstanceLink.Master master = (aud, major) -> {
        calls.add("ticket " + aud + " " + major);
        return ticket;
    };

    private final InstanceLink.Remote remote = new InstanceLink.Remote() {
        @Override
        public result<serverCard> card() {
            calls.add("card");
            return result.success(card);
        }

        @Override
        public result<identityEntry> enter(List<String> bundle) {
            calls.add("enter");
            entries++;
            return result.success(new identityEntry("u-b" + entries, 3, "c4", "https://a.exemple.org", true, false));
        }

        @Override
        public void forget() {
            calls.add("forget");
        }

        @Override
        public result<Boolean> close() {
            calls.add("close");
            return result.success(true);
        }
    };

    private InstanceLink link(String address, String fingerprint) {
        return new InstanceLink(address, fingerprint, master, remote);
    }

    @Test
    public void theFirstCallEntersThenTheSessionIsKept() {
        final InstanceLink link = link("https://B.exemple.org/", KEY);
        assertEquals("https://b.exemple.org", link.server());

        assertEquals("u-b1:x", link.call(idUser -> result.success(idUser + ":x")).value());
        assertEquals("u-b1:y", link.call(idUser -> result.success(idUser + ":y")).value());
        assertEquals(List.of("card", "ticket https://b.exemple.org 2", "enter"), calls);
    }

    @Test
    public void aSessionTheServerForgotIsEnteredAgainOnce() {
        final InstanceLink link = link("https://b.exemple.org", KEY);
        link.call(idUser -> result.success(idUser));
        calls.clear();
        final List<String> seen = new ArrayList<>();

        final result<String> answer = link.call(idUser -> {
            seen.add(idUser);
            return seen.size() == 1 ? result.failure(serverResponse.REASON_SESSION) : result.success("ok " + idUser);
        });

        assertEquals("ok u-b2", answer.value());
        assertEquals(List.of("forget", "card", "ticket https://b.exemple.org 2", "enter"), calls);
    }

    @Test
    public void aChangedPublicIdentityEntersAgainOnlyWhereASessionIsOpen() {
        // HiF owner, 2026-12-08: the new card carries the new name or photo at once
        final InstanceLink link = link("https://b.exemple.org", KEY);
        assertNull("no session: the next opening carries it", link.refresh());
        assertTrue(calls.isEmpty());
        link.call(idUser -> result.success(idUser));
        calls.clear();
        assertNull(link.refresh());
        assertEquals("entered again, nothing forgotten first",
                List.of("card", "ticket https://b.exemple.org 2", "enter"), calls);
        assertEquals("u-b2", link.idUser());

        // a refused new entry keeps the session open there
        ticket = result.failure("unknown");
        assertEquals("unknown", link.refresh());
        assertEquals("u-b2", link.idUser());
    }

    @Test
    public void aSessionStillRefusedAfterANewEntryIsNotTriedAThirdTime() {
        final InstanceLink link = link("https://b.exemple.org", KEY);
        final List<String> seen = new ArrayList<>();
        final result<String> answer = link.call(idUser -> {
            seen.add(idUser);
            return result.failure(serverResponse.REASON_SESSION);
        });
        assertEquals(serverResponse.REASON_SESSION, answer.reason());
        assertEquals(2, seen.size());
    }

    @Test
    public void anotherKeyThanTheOneOfTheVisitSendsNothing() {
        card = new serverCard("hif-b", "https://b.exemple.org", "ZZZZZZZZ99999999", 2);
        final InstanceLink link = link("https://b.exemple.org", KEY);

        assertEquals(InstanceLink.KEY_CHANGED, link.call(idUser -> result.success("never")).reason());
        assertEquals("no ticket asked, nothing entered", List.of("card"), calls);
        assertNull(link.idUser());
    }

    @Test
    public void aServerThatGivesAnotherAddressIsTheWrongServer() {
        card = new serverCard("hif-c", "https://c.exemple.org", KID, 2);
        assertEquals(InstanceLink.WRONG_SERVER, link("https://b.exemple.org", KEY).call(idUser -> result.success("x")).reason());
        assertEquals(List.of("card"), calls);
    }

    @Test
    public void oneAddressHoweverItIsWrittenIsTheSameServer() {
        card = new serverCard("hif-b", "https://B.EXEMPLE.org:443/", KID, 2);
        assertTrue(link("https://b.exemple.org", KEY).call(idUser -> result.success("x")).successful());
    }

    @Test
    public void theKeyIsComparedWhateverItsSpacing() {
        assertTrue(link("https://b.exemple.org", KID.toLowerCase()).call(idUser -> result.success("x")).successful());
    }

    @Test
    public void aServerWithoutKeyTakesNoIdentity() {
        card = new serverCard("hif-b", "https://b.exemple.org", null, 2);
        assertEquals(CrossingFlow.NO_KEY, link("https://b.exemple.org", KEY).call(idUser -> result.success("x")).reason());
    }

    @Test
    public void aVisitWithoutKeyPinsTheFirstOneRead() {
        final InstanceLink link = link("https://b.exemple.org", "");
        assertTrue(link.call(idUser -> result.success("x")).successful());
        assertEquals(KEY, link.fingerprint());

        link.lost();
        card = new serverCard("hif-b", "https://b.exemple.org", "ZZZZZZZZ99999999", 2);
        assertEquals(InstanceLink.KEY_CHANGED, link.call(idUser -> result.success("x")).reason());
    }

    @Test
    public void theMasterRefusalIsGiven() {
        ticket = result.failure("incompatible");
        assertEquals("incompatible", link("https://b.exemple.org", KEY).call(idUser -> result.success("x")).reason());
        assertEquals(List.of("card", "ticket https://b.exemple.org 2"), calls);
    }

    @Test
    public void closingRevokesOnlyAnOpenSession() {
        final InstanceLink link = link("https://b.exemple.org", KEY);
        link.close();
        assertEquals(List.of(), calls);
        assertNull(link.ensureOpen());
        link.close();
        assertEquals(List.of("card", "ticket https://b.exemple.org 2", "enter", "close"), calls);
        assertNull(link.idUser());
    }
}

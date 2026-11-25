package com.project_t48.t8.chat;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.projectt48.T6.enums.enumWs;
import com.projectt48.T6.model.modelMessageGroup;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Defect D15 of the tests of 2026-11-25 (HiF IL-ECRIT.md §6): one line per group naming everyone typing there, the
 * account's other devices, the shared draft. Frames as HiF 2.0.0-beta-89 relays them.
 */
public class TypingBoardTest {

    private final List<String> changes = new ArrayList<>();
    private final TypingBoard.Listener listener = (server, idGroup) -> changes.add(server + "/" + idGroup);
    private final List<Runnable> later = new ArrayList<>();

    @Before
    public void setUp() {
        TypingBoard.clear();
        DraftStore.clear();
        TypingBoard.addListener(listener);
        DraftStore.sharing = () -> true;
        DraftStore.ui = Runnable::run;
        DraftStore.later = (delay, task) -> later.add(task);
    }

    @After
    public void tearDown() {
        TypingBoard.removeListener(listener);
    }

    private static modelMessageGroup frame(String idUser, String idGroup, String draft) {
        final modelMessageGroup frame = TypingPresence.announcement(idGroup, idUser, 1, "k", draft);
        frame.setKeyMessage(null);
        return frame;
    }

    // ------------------------------------------------------------------ the board

    @Test
    public void oneLinePerGroupWithEveryoneTypingInTheOrderTheyBegan() {
        assertTrue(TypingBoard.heard("", "g1", "ana", 1_000));
        assertTrue(TypingBoard.heard("", "g1", "ben", 1_100));
        assertFalse("a repeat begins nothing", TypingBoard.heard("", "g1", "ana", 1_200));

        assertEquals(Arrays.asList("ana", "ben"), TypingBoard.typists("", "g1", 1_300));
        assertEquals(Collections.emptyList(), TypingBoard.typists("", "g2", 1_300));
        assertEquals(Collections.emptyList(), TypingBoard.typists("https://other", "g1", 1_300));
        assertEquals("one change per typist who began", Arrays.asList("/g1", "/g1"), changes);
    }

    @Test
    public void aTypistNotHeardForAMinuteGoesAndBeginsAgainAfter() {
        TypingBoard.heard("", "g1", "ana", 1_000);
        assertEquals(Collections.singletonList("ana"), TypingBoard.typists("", "g1", 1_000 + TypingBoard.MAX_AGE_MS - 1));
        assertEquals(Collections.emptyList(), TypingBoard.typists("", "g1", 1_000 + TypingBoard.MAX_AGE_MS));
        assertTrue("a new typing, a new notification", TypingBoard.heard("", "g1", "ana", 2_000 + TypingBoard.MAX_AGE_MS));
    }

    @Test
    public void anEndOrAMessageRemovesOnlyItsAuthor() {
        TypingBoard.heard("", "g1", "ana", 1_000);
        TypingBoard.heard("", "g1", "ben", 1_000);
        TypingBoard.ended("", "g1", "ana");
        assertEquals(Collections.singletonList("ben"), TypingBoard.typists("", "g1", 1_000));

        final modelMessageGroup message = new modelMessageGroup();
        message.setIdUser("ben");
        message.setIdGroup("g1");
        message.setIdMessage("m1");
        TypingFrames.message("", "me", message);
        assertEquals(Collections.emptyList(), TypingBoard.typists("", "g1", 1_000));
    }

    @Test
    public void anEndWithoutAnnouncementChangesNothing() {
        TypingBoard.ended("", "g1", "ana");
        assertTrue(changes.isEmpty());
    }

    @Test
    public void aClosedStreamOrADepartureClearsTheirTypists() {
        TypingBoard.heard("", "g1", "ana", 1_000);
        TypingBoard.heard("", "g2", "ana", 1_000);
        TypingBoard.heard("", "g2", "ben", 1_000);
        TypingBoard.heard("https://other", "g1", "ana", 1_000);

        TypingBoard.removeAuthor("", "ana");
        assertEquals(Collections.emptyList(), TypingBoard.typists("", "g1", 1_000));
        assertEquals(Collections.singletonList("ben"), TypingBoard.typists("", "g2", 1_000));
        assertEquals("another server keeps its own", Collections.singletonList("ana"),
                TypingBoard.typists("https://other", "g1", 1_000));

        TypingBoard.clearServer("");
        assertEquals(Collections.emptyList(), TypingBoard.typists("", "g2", 1_000));
        assertEquals(Collections.singletonList("ana"), TypingBoard.typists("https://other", "g1", 1_000));
    }

    // ------------------------------------------------------------------ frames

    @Test
    public void theNotificationComesOncePerTypingAndNeverForTheAccount() {
        assertTrue(TypingFrames.received("", "me", enumWs.presCallMessageWs, frame("ana", "g1", null)));
        assertFalse(TypingFrames.received("", "me", enumWs.presCallMessageWs, frame("ana", "g1", null)));
        assertFalse("the account on another device", TypingFrames.received("", "me", enumWs.presCallMessageWs,
                frame("me", "g1", null)));
        assertEquals("the account counts on the line", Arrays.asList("ana", "me"), TypingBoard.typists("", "g1",
                System.currentTimeMillis()));

        assertFalse(TypingFrames.received("", "me", enumWs.removePresCallMessageWs, frame("ana", "g1", null)));
        assertEquals(Collections.singletonList("me"), TypingBoard.typists("", "g1", System.currentTimeMillis()));
    }

    @Test
    public void aFrameWithoutGroupOrAuthorIsIgnored() {
        assertFalse(TypingFrames.received("", "me", enumWs.presCallMessageWs, frame("", "g1", null)));
        assertFalse(TypingFrames.received("", "me", enumWs.presCallMessageWs, frame("ana", "", null)));
        assertTrue(changes.isEmpty());
    }

    // ------------------------------------------------------------------ the shared draft

    @Test
    public void theDraftOfAnotherDeviceOfTheAccountIsAppliedToItsGroup() {
        final List<String> applied = new ArrayList<>();
        final DraftStore.Listener shown = (key, text) -> applied.add(key + "=" + text);
        DraftStore.addListener(shown);
        try {
            TypingFrames.received("", "me", enumWs.presCallMessageWs, frame("me", "g1", "bonjour"));
            assertEquals("bonjour", DraftStore.draftOf("g1"));
            assertEquals(Collections.singletonList("g1=bonjour"), applied);

            TypingFrames.received("", "me", enumWs.presCallMessageWs, frame("me", "g1", null));
            assertEquals("a frame without draft says nothing about it", "bonjour", DraftStore.draftOf("g1"));

            TypingFrames.received("", "me", enumWs.removePresCallMessageWs, frame("me", "g1", ""));
            assertEquals("erased everywhere", "", DraftStore.draftOf("g1"));
        } finally {
            DraftStore.removeListener(shown);
        }
    }

    @Test
    public void theDraftOfAnotherAccountIsNeverApplied() {
        TypingFrames.received("", "me", enumWs.presCallMessageWs, frame("ana", "g1", "secret"));
        assertEquals("", DraftStore.draftOf("g1"));
    }

    @Test
    public void nothingIsAppliedWhenTheDraftsAreNotShared() {
        DraftStore.sharing = () -> false;
        TypingFrames.received("", "me", enumWs.presCallMessageWs, frame("me", "g1", "bonjour"));
        assertEquals("", DraftStore.draftOf("g1"));
    }

    @Test
    public void aDraftReceivedWhileTypingWaitsForTheFieldToBeIdle() {
        DraftStore.keep("g1", "ici", 10_000);
        DraftStore.remote("g1", "là-bas", 10_000 + DraftStore.LOCAL_GUARD_MS - 1);
        assertEquals("not overwritten under the fingers", "ici", DraftStore.draftOf("g1"));
        assertEquals(1, later.size());

        DraftStore.applyHeld("g1", 10_000 + DraftStore.LOCAL_GUARD_MS);
        assertEquals("applied once idle", "là-bas", DraftStore.draftOf("g1"));
    }

    @Test
    public void typingAgainAfterADraftReceivedKeepsTheLocalText() {
        DraftStore.keep("g1", "ici", 10_000);
        DraftStore.remote("g1", "là-bas", 10_001);
        DraftStore.keep("g1", "ici encore", 10_002);

        DraftStore.applyHeld("g1", 20_000);
        assertEquals("the local text, sent after, is the last", "ici encore", DraftStore.draftOf("g1"));
    }

    @Test
    public void aMessageOfAnotherDeviceClearsTheDraftAMessageSentHereDoesNot() {
        DraftStore.remote("g1", "bonjour", 1);
        final modelMessageGroup echo = new modelMessageGroup();
        echo.setIdUser("me");
        echo.setIdGroup("g1");
        echo.setIdMessage("m-here");
        DraftStore.sentHere("m-here");
        TypingFrames.message("", "me", echo);
        assertEquals("bonjour", DraftStore.draftOf("g1"));

        echo.setIdMessage("m-other-device");
        TypingFrames.message("", "me", echo);
        assertEquals("", DraftStore.draftOf("g1"));
    }

    @Test
    public void aMessageOfAnotherAccountLeavesTheDraft() {
        DraftStore.remote("g1", "bonjour", 1);
        final modelMessageGroup message = new modelMessageGroup();
        message.setIdUser("ana");
        message.setIdGroup("g1");
        message.setIdMessage("m1");
        TypingFrames.message("", "me", message);
        assertEquals("bonjour", DraftStore.draftOf("g1"));
    }

    // ------------------------------------------------------------------ the line

    private static final TypingLine.Texts TEXTS = new TypingLine.Texts() {
        @Override
        public String one(String name) {
            return name + " écrit…";
        }

        @Override
        public String two(String first, String second) {
            return first + " et " + second + " écrivent…";
        }

        @Override
        public String many(String first, String second, int others) {
            return first + ", " + second + " et " + others + " autres écrivent…";
        }

        @Override
        public String you() {
            return "Vous écrivez sur un autre appareil…";
        }

        @Override
        public String youToo(String others) {
            return others + " · vous aussi, sur un autre appareil";
        }
    };

    @Test
    public void theLineNamesEveryone() {
        assertEquals(null, TypingLine.text(Collections.emptyList(), false, TEXTS));
        assertEquals("Ana écrit…", TypingLine.text(Collections.singletonList("Ana"), false, TEXTS));
        assertEquals("Ana et Ben écrivent…", TypingLine.text(Arrays.asList("Ana", "Ben"), false, TEXTS));
        assertEquals("Ana, Ben et 2 autres écrivent…",
                TypingLine.text(Arrays.asList("Ana", "Ben", "Cleo", "Dan"), false, TEXTS));
        assertEquals("Vous écrivez sur un autre appareil…", TypingLine.text(Collections.emptyList(), true, TEXTS));
        assertEquals("Ana écrit… · vous aussi, sur un autre appareil",
                TypingLine.text(Collections.singletonList("Ana"), true, TEXTS));
    }
}

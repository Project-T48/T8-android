package com.project_t48.t8.people;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import com.projectt48.T6.enums.enumRequestState;
import com.projectt48.T6.enums.enumTypeGroup;
import com.projectt48.T6.model.modelFollowRequest;
import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelGroupInvitation;

import org.junit.Test;

import java.util.List;

/** How T8 reads the follows, the invitations and the spaces (HiF SUIVIS-ESPACES.md). */
public class PeopleLookTest {

    private static final long NOW = 1_000_000L;

    private static modelFollowRequest row(String follower, String followed, String askedBy, enumRequestState state,
                                          long retryAt) {
        return new modelFollowRequest(follower, followed, askedBy, state, 1, 0, retryAt);
    }

    private static modelGroupInvitation invitation(String from, String to, enumRequestState state, long retryAt) {
        return new modelGroupInvitation("g1", "Vélo", enumTypeGroup.Private, null, from, to, state, 1, 0, retryAt);
    }

    @Test
    public void theStepOfAFollowDependsOnWhoAskedAndItsState() {
        assertEquals(PeopleLook.Step.ASK, PeopleLook.stepOf(null, "ana", NOW));
        assertEquals(PeopleLook.Step.WAITING,
                PeopleLook.stepOf(row("ana", "bob", "ana", enumRequestState.pending, 0), "ana", NOW));
        // Bob invited Ana to follow him: Ana answers
        assertEquals(PeopleLook.Step.ANSWER,
                PeopleLook.stepOf(row("ana", "bob", "bob", enumRequestState.pending, 0), "ana", NOW));
        assertEquals(PeopleLook.Step.DONE,
                PeopleLook.stepOf(row("ana", "bob", "ana", enumRequestState.accepted, 0), "ana", NOW));
        // a refusal blocks the one who asked, for its time only
        assertEquals(PeopleLook.Step.WAIT_RETRY,
                PeopleLook.stepOf(row("ana", "bob", "ana", enumRequestState.refused, NOW + 1), "ana", NOW));
        assertEquals(PeopleLook.Step.ASK,
                PeopleLook.stepOf(row("ana", "bob", "ana", enumRequestState.refused, NOW - 1), "ana", NOW));
        assertEquals(PeopleLook.Step.ASK,
                PeopleLook.stepOf(row("ana", "bob", "bob", enumRequestState.refused, NOW + 1), "ana", NOW));
    }

    @Test
    public void theRequestsAreSortedBetweenReceivedAndSent() {
        final modelFollowRequest asksMe = row("bob", "ana", "bob", enumRequestState.pending, 0);
        final modelFollowRequest invitesMe = row("ana", "cleo", "cleo", enumRequestState.pending, 0);
        final modelFollowRequest mine = row("ana", "dan", "ana", enumRequestState.pending, 0);
        final modelFollowRequest refusedLong = row("ana", "eve", "ana", enumRequestState.refused, NOW - 1);
        final modelFollowRequest refusedNow = row("ana", "fred", "ana", enumRequestState.refused, NOW + 1);
        final modelFollowRequest accepted = row("ana", "gus", "ana", enumRequestState.accepted, 0);
        final List<modelFollowRequest> rows = List.of(asksMe, invitesMe, mine, refusedLong, refusedNow, accepted);

        assertEquals(List.of(asksMe, invitesMe), PeopleLook.received(rows, "ana"));
        assertEquals(List.of(mine, refusedNow), PeopleLook.sent(rows, "ana", NOW));
        assertEquals("bob", PeopleLook.other(asksMe, "ana"));
        assertFalse(PeopleLook.iFollow(asksMe, "ana"));
        assertTrue(PeopleLook.iFollow(invitesMe, "ana"));
        assertSame(mine, PeopleLook.row(rows, "ana", "dan"));
        assertNull(PeopleLook.row(rows, "dan", "ana"));
    }

    @Test
    public void theInvitationsAreSortedBetweenReceivedAndSent() {
        final modelGroupInvitation toMe = invitation("bob", "ana", enumRequestState.pending, 0);
        final modelGroupInvitation fromMe = invitation("ana", "cleo", enumRequestState.pending, 0);
        final modelGroupInvitation refused = invitation("ana", "dan", enumRequestState.refused, NOW + 1);
        final modelGroupInvitation old = invitation("ana", "eve", enumRequestState.refused, NOW - 1);
        final List<modelGroupInvitation> all = List.of(toMe, fromMe, refused, old);

        assertEquals(List.of(toMe), PeopleLook.invitationsReceived(all, "ana"));
        assertEquals(List.of(fromMe, refused), PeopleLook.invitationsSent(all, "ana", NOW));
    }

    @Test
    public void onlyTheOwnersSpaceIsItsOwnAndNeitherSpacesNorConversationsTakeInvitations() {
        final modelGroup space = new modelGroup();
        space.setIdGroup("sp-1");
        space.setIdUser("ana");
        space.setSpaceOf("ana");
        final modelGroup club = new modelGroup();
        club.setIdGroup("g1");
        club.setIdUser("ana");
        final modelGroup other = new modelGroup();
        other.setIdGroup("g2");
        other.setIdUser("bob");

        assertTrue(PeopleLook.isOwnSpace(space, "ana"));
        assertFalse(PeopleLook.isOwnSpace(space, "bob"));
        assertFalse(PeopleLook.isOwnSpace(club, "ana"));
        assertEquals(List.of(club), PeopleLook.invitable(List.of(space, club, other), "ana"));
    }
}

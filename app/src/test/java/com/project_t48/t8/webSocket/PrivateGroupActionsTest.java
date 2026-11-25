package com.project_t48.t8.webSocket;

import com.projectt48.T6.enums.enumRefActionGroupSuivi;
import com.projectt48.T6.enums.enumTypeGroup;
import com.projectt48.T6.model.modelRequestGroupUserWs;

import org.junit.Test;

import static com.project_t48.t8.webSocket.PrivateGroupActions.Outcome.ACCEPTED;
import static com.project_t48.t8.webSocket.PrivateGroupActions.Outcome.ANSWERED;
import static com.project_t48.t8.webSocket.PrivateGroupActions.Outcome.EXCLUDED;
import static com.project_t48.t8.webSocket.PrivateGroupActions.Outcome.IGNORE;
import static com.project_t48.t8.webSocket.PrivateGroupActions.Outcome.LEFT;
import static com.project_t48.t8.webSocket.PrivateGroupActions.Outcome.REQUEST_RECEIVED;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** Defect D3 (HiF TEST-APPAREIL.md, 2026-11-23): what a private group action told by the stream means for the account. */
public class PrivateGroupActionsTest {

    private static final String BEN = "hif1itcy7vw35nqsxsw7mt5iyo2xtfxa3iz4376kpycf3v262lqproca";
    private static final String CLEO = "hif13nda6qski55fnzxc42r2oa2gfsf2jzezovisbhcsc2365qxsvwtq";
    private static final String ANA = "hif1pp26z4prt6chosrmuegnpevh5zpojvig27efdcrsvwvotlse44dq";

    @Test
    public void theCreatorReceivesTheRequest() {
        assertEquals(REQUEST_RECEIVED, PrivateGroupActions.of(CLEO, action(BEN, BEN, enumRefActionGroupSuivi.request)));
    }

    @Test
    public void theRequesterIgnoresItsOwnRequest() {
        assertEquals(IGNORE, PrivateGroupActions.of(BEN, action(BEN, BEN, enumRefActionGroupSuivi.request)));
    }

    @Test
    public void theRequesterLearnsItIsAccepted() {
        assertEquals(ACCEPTED, PrivateGroupActions.of(BEN, action(CLEO, BEN, enumRefActionGroupSuivi.suivi)));
    }

    @Test
    public void theCreatorsAnswerReachesHerOtherDevice() {
        // Cleo accepts on the Pixel: the medium's row in « Demandes » takes the answer too
        assertEquals(ANSWERED, PrivateGroupActions.of(CLEO, action(CLEO, BEN, enumRefActionGroupSuivi.suivi)));
        assertEquals(ANSWERED, PrivateGroupActions.of(CLEO, action(CLEO, BEN, enumRefActionGroupSuivi.banned)));
        assertEquals(IGNORE, PrivateGroupActions.of(CLEO, action(CLEO, CLEO, enumRefActionGroupSuivi.suivi)));
    }

    /** Defect D17 (tests of 2026-11-25): HiF tells every device of the account that it left the group. */
    @Test
    public void theAccountThatLeftTakesTheGroupOutOnEveryDevice() {
        assertEquals(LEFT, PrivateGroupActions.of(BEN, action(BEN, BEN, enumRefActionGroupSuivi.delete)));
        // another account's departure, or its own request, is nothing to this one
        assertEquals(IGNORE, PrivateGroupActions.of(CLEO, action(BEN, BEN, enumRefActionGroupSuivi.delete)));
        assertEquals(IGNORE, PrivateGroupActions.of(BEN, action(BEN, BEN, enumRefActionGroupSuivi.request)));
        // the creator taking a member out stays an answer on its devices, an exclusion on the member's
        assertEquals(ANSWERED, PrivateGroupActions.of(CLEO, action(CLEO, BEN, enumRefActionGroupSuivi.delete)));
    }

    @Test
    public void aBanOrARemovalExcludesTheMemberAimedAt() {
        assertEquals(EXCLUDED, PrivateGroupActions.of(BEN, action(CLEO, BEN, enumRefActionGroupSuivi.banned)));
        assertEquals(EXCLUDED, PrivateGroupActions.of(BEN, action(CLEO, BEN, enumRefActionGroupSuivi.delete)));
    }

    @Test
    public void anActionOnSomeoneElseChangesNothing() {
        assertEquals(IGNORE, PrivateGroupActions.of(ANA, action(CLEO, BEN, enumRefActionGroupSuivi.banned)));
        // a staff member acting in Cleo's group: Cleo is told, nothing of hers changes here
        assertEquals(IGNORE, PrivateGroupActions.of(CLEO, action(ANA, BEN, enumRefActionGroupSuivi.banned)));
    }

    @Test
    public void aRequestForSomeoneElseIsNotARequest() {
        assertEquals(IGNORE, PrivateGroupActions.of(CLEO, action(ANA, BEN, enumRefActionGroupSuivi.request)));
    }

    @Test
    public void incompleteActionsAreIgnored() {
        assertEquals(IGNORE, PrivateGroupActions.of(null, action(BEN, BEN, enumRefActionGroupSuivi.request)));
        assertEquals(IGNORE, PrivateGroupActions.of(CLEO, null));
        assertEquals(IGNORE, PrivateGroupActions.of(CLEO, action(BEN, BEN, null)));
        final modelRequestGroupUserWs noGroup = action(BEN, BEN, enumRefActionGroupSuivi.request);
        noGroup.setIdGroup("");
        assertEquals(IGNORE, PrivateGroupActions.of(CLEO, noGroup));
        assertEquals(IGNORE, PrivateGroupActions.of(BEN, action(CLEO, BEN, enumRefActionGroupSuivi.lawnLevel)));
    }

    @Test
    public void theCreatorsAcceptanceAndBanAreTold() {
        // the test compared Ben with the creator: Cleo's acceptance of 16:09 never left (2026-11-23)
        assertTrue(PrivateGroupActions.announced(enumTypeGroup.Private, enumRefActionGroupSuivi.suivi, CLEO, BEN));
        assertTrue(PrivateGroupActions.announced(enumTypeGroup.Private, enumRefActionGroupSuivi.banned, CLEO, BEN));
        assertTrue(PrivateGroupActions.announced(enumTypeGroup.Private, enumRefActionGroupSuivi.delete, CLEO, BEN));
        assertTrue(PrivateGroupActions.announced(enumTypeGroup.Private, enumRefActionGroupSuivi.request, BEN, BEN));
    }

    @Test
    public void followingOnesOwnGroupOrAnotherTypeIsNotTold() {
        assertFalse(PrivateGroupActions.announced(enumTypeGroup.Private, enumRefActionGroupSuivi.suivi, CLEO, CLEO));
        assertFalse(PrivateGroupActions.announced(enumTypeGroup.Public, enumRefActionGroupSuivi.suivi, CLEO, BEN));
        assertFalse(PrivateGroupActions.announced(enumTypeGroup.Protected, enumRefActionGroupSuivi.request, BEN, BEN));
        assertFalse(PrivateGroupActions.announced(enumTypeGroup.Private, null, CLEO, BEN));
        assertFalse(PrivateGroupActions.announced(enumTypeGroup.Private, enumRefActionGroupSuivi.suivi, null, BEN));
        assertFalse(PrivateGroupActions.announced(enumTypeGroup.Private, enumRefActionGroupSuivi.lawnLevel, CLEO, BEN));
    }

    private static modelRequestGroupUserWs action(String actor, String target, enumRefActionGroupSuivi kind) {
        final modelRequestGroupUserWs action = new modelRequestGroupUserWs();
        action.setIdGroup("dzBtp-KODO-MCYM");
        action.setIdUserCreatorRequest(actor);
        action.setIdUserInsert(target);
        action.setRefActionGroupSuivi(kind);
        return action;
    }
}

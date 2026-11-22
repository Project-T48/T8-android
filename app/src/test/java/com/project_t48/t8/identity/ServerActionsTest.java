package com.project_t48.t8.identity;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.project_t48.t8.identity.ServerActions.Action;

import org.junit.Test;

import java.util.List;

/** What touching a server of « Serveurs » offers (owner, 2026-11-22). */
public class ServerActionsTest {

    @Test
    public void theMainServerIsNeverMovedToNorTakenOut() {
        assertEquals(List.of(Action.CREATE_GROUP, Action.CREATE_EPHEMERAL, Action.REFRESH),
                ServerActions.of(true, false, false, false));
    }

    @Test
    public void anInstanceOffersEveryActionInOrder() {
        assertEquals(List.of(Action.OPEN, Action.CREATE_GROUP, Action.CREATE_EPHEMERAL, Action.FAVOURITE_ADD,
                        Action.REFRESH, Action.MAKE_MAIN, Action.DELETE),
                ServerActions.of(false, false, false, false));
    }

    @Test
    public void aFavouriteIsTakenOutOfTheFavourites() {
        final List<Action> actions = ServerActions.of(false, true, false, false);
        assertTrue(actions.contains(Action.FAVOURITE_REMOVE));
        assertFalse(actions.contains(Action.FAVOURITE_ADD));
    }

    @Test
    public void noSecondMoveWhileOneIsKept() {
        assertFalse(ServerActions.of(false, true, true, false).contains(Action.MAKE_MAIN));
        assertTrue(ServerActions.of(false, true, true, false).contains(Action.DELETE));
    }

    @Test
    public void theEphemeralGroupHeldThereOpens() {
        final List<Action> here = ServerActions.of(false, true, false, true);
        assertTrue(here.contains(Action.OPEN_EPHEMERAL));
        assertFalse(here.contains(Action.CREATE_EPHEMERAL));
        assertTrue(ServerActions.of(true, false, false, true).contains(Action.OPEN_EPHEMERAL));
    }

    @Test
    public void everyActionHasItsWords() {
        for (Action action : Action.values()) assertTrue(action.name(), ServerActions.label(action) != 0);
    }
}

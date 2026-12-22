package com.project_t48.t8.shell;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/**
 * The server polling: an error announced once per series, a version announced once, a period always valid.
 */
public class ServerPollStateTest {

    @Test
    public void lePremierEchecEstAnnonce() {
        assertTrue(new ServerPollState().onFailure());
    }

    @Test
    public void lesEchecsSuivantsSeTaisent() {
        final ServerPollState state = new ServerPollState();
        assertTrue(state.onFailure());
        // one card per series of failures, not one every thirty seconds
        assertFalse(state.onFailure());
        assertFalse(state.onFailure());
    }

    @Test
    public void uneReponseRearmeLAnnonceDeLaPanne() {
        final ServerPollState state = new ServerPollState();
        assertTrue(state.onFailure());
        state.onSuccess();
        assertTrue(state.onFailure());
        assertFalse(state.onFailure());
    }

    @Test
    public void uneReponseSansPanneNeChangeRien() {
        final ServerPollState state = new ServerPollState();
        state.onSuccess();
        state.onSuccess();
        assertTrue(state.onFailure());
    }

    @Test
    public void uneVersionPlusRecenteEstAnnonceeUneFois() {
        final ServerPollState state = new ServerPollState();
        assertTrue(state.announceVersion(19, 20));
        // the next poll sees the same version: the window does not come back
        assertFalse(state.announceVersion(19, 20));
        assertFalse(state.announceVersion(19, 20));
    }

    @Test
    public void uneVersionEncorePlusRecenteEstAnnonceeDeNouveau() {
        final ServerPollState state = new ServerPollState();
        assertTrue(state.announceVersion(19, 20));
        assertTrue(state.announceVersion(19, 21));
        assertFalse(state.announceVersion(19, 21));
    }

    @Test
    public void uneApplicationAJourOuPlusRecenteNAnnonceRien() {
        final ServerPollState state = new ServerPollState();
        assertFalse(state.announceVersion(20, 20));
        assertFalse(state.announceVersion(21, 20));
        // and this silence does not count as an announcement: the server's version 21 remains to be announced
        assertTrue(state.announceVersion(20, 21));
    }

    @Test
    public void lErreurEtLaVersionSontIndependantes() {
        final ServerPollState state = new ServerPollState();
        assertTrue(state.announceVersion(19, 20));
        assertTrue(state.onFailure());
        state.onSuccess();
        assertFalse(state.announceVersion(19, 20));
    }

    @Test
    public void laPeriodeSuitLeReglage() {
        assertEquals(60_000L, ServerPollState.periodMillis(60));
        assertEquals(1_000L, ServerPollState.periodMillis(1));
    }

    @Test
    public void uneValeurAbsenteOuNegativeDonneLaPeriodeParDefaut() {
        assertEquals(30_000L, ServerPollState.periodMillis(0));
        assertEquals(30_000L, ServerPollState.periodMillis(-5));
        assertEquals(30_000L, ServerPollState.periodMillis(Integer.MIN_VALUE));
    }

    @Test
    public void laPeriodeNeDebordePasUnEntier() {
        // 2,500,000 s x 1000 exceeds Integer.MAX_VALUE
        assertEquals(2_500_000_000L, ServerPollState.periodMillis(2_500_000));
    }
}

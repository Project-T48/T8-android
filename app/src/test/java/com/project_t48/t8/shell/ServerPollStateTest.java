package com.project_t48.t8.shell;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/**
 * Le sondage du serveur : une erreur annoncée une fois par série, une version annoncée une fois, une
 * période toujours valable.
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
        // une carte par série de pannes, pas une toutes les trente secondes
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
        // le sondage suivant voit la même version : la fenêtre ne revient pas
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
        // et ce silence ne compte pas pour une annonce : la version 21 du serveur reste à annoncer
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
        // 2 500 000 s x 1000 dépasse Integer.MAX_VALUE
        assertEquals(2_500_000_000L, ServerPollState.periodMillis(2_500_000));
    }
}

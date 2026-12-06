package com.project_t48.t8.notify;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.project_t48.t8.res.TestStrings;
import com.project_t48.t8.shell.ServiceUiState;

import org.junit.Test;

import java.util.List;

/**
 * « Une seule » (owner, 2026-12-06; HiF INTERFACE-V2-PARTIES.md §16): one permanent notification for the stream and the
 * bubble, the state of the pill with its buttons.
 */
public class PresenceRulesTest {

    @Test
    public void laBulleAjouteSonBoutonEnPremier() {
        assertEquals(List.of(PresenceRules.Action.SHOW_BUBBLE, PresenceRules.Action.STOP),
                PresenceRules.actions(ServiceUiState.CONNECTED, true));
        assertEquals("bulle fermée, flux vivant : on peut la rouvrir",
                List.of(PresenceRules.Action.OPEN_BUBBLE, PresenceRules.Action.STOP),
                PresenceRules.actions(ServiceUiState.CONNECTED, false));
    }

    @Test
    public void uneConnexionLenteProposeDeReessayerUnFluxTombeDeRelancer() {
        assertEquals(List.of(PresenceRules.Action.SHOW_BUBBLE, PresenceRules.Action.RETRY, PresenceRules.Action.STOP),
                PresenceRules.actions(ServiceUiState.STALLED, true));
        for (ServiceUiState down : List.of(ServiceUiState.FAILED, ServiceUiState.KEYS_UNAVAILABLE,
                ServiceUiState.STOPPED)) {
            assertEquals(down.name(), List.of(PresenceRules.Action.RESTART, PresenceRules.Action.STOP),
                    PresenceRules.actions(down, false));
        }
        assertEquals("on attend : rien à réparer, la bulle peut se rouvrir",
                List.of(PresenceRules.Action.OPEN_BUBBLE, PresenceRules.Action.STOP),
                PresenceRules.actions(ServiceUiState.CONNECTING, false));
        assertEquals(List.of(PresenceRules.Action.OPEN_BUBBLE, PresenceRules.Action.RETRY, PresenceRules.Action.STOP),
                PresenceRules.actions(ServiceUiState.STALLED, false));
    }

    @Test
    public void jamaisPlusDeTroisBoutons() {
        for (ServiceUiState state : ServiceUiState.values()) {
            assertTrue(state.name(), PresenceRules.actions(state, true).size() <= 3);
            assertTrue(state.name(), PresenceRules.actions(state, false).size() <= 3);
        }
    }

    /** Read again while awaited: « Connexion lente » shows after 30 s even with no screen of T8 open. */
    @Test
    public void laNotificationRelitLEtatPendantLAttente() {
        assertTrue(PresenceRules.readAgainSoon(ServiceUiState.CONNECTING));
        assertTrue(PresenceRules.readAgainSoon(ServiceUiState.RECONNECTING));
        assertFalse(PresenceRules.readAgainSoon(ServiceUiState.CONNECTED));
        assertFalse("déjà lente : rien de plus à attendre", PresenceRules.readAgainSoon(ServiceUiState.STALLED));
    }

    @Test
    public void laLigneDeLaBulleSeulementQuandElleTourne() {
        assertEquals("Bulle ouverte", PresenceRules.of(ServiceUiState.CONNECTED, true, "Bulle ouverte").bubbleLine());
        assertNull(PresenceRules.of(ServiceUiState.CONNECTED, false, "Bulle ouverte").bubbleLine());
        assertNull(PresenceRules.of(ServiceUiState.CONNECTED, true, "").bubbleLine());
    }

    @Test
    public void lesMotsSontCeuxDeLaPastille() {
        final var texts = TestStrings.french();
        assertEquals("Connecté", texts.string(PresenceRules.title(ServiceUiState.CONNECTED)));
        assertEquals("Connexion lente", texts.string(PresenceRules.title(ServiceUiState.STALLED)));
        assertEquals("Afficher la bulle", texts.string(PresenceRules.label(PresenceRules.Action.SHOW_BUBBLE)));
        assertEquals("Ouvrir la bulle", texts.string(PresenceRules.label(PresenceRules.Action.OPEN_BUBBLE)));
        assertEquals("Réessayer", texts.string(PresenceRules.label(PresenceRules.Action.RETRY)));
        assertEquals("Relancer", texts.string(PresenceRules.label(PresenceRules.Action.RESTART)));
        assertEquals("Arrêter", texts.string(PresenceRules.label(PresenceRules.Action.STOP)));
        for (ServiceUiState state : ServiceUiState.values()) {
            assertFalse(state.name(), texts.string(PresenceRules.detail(state)).isEmpty());
        }
    }
}

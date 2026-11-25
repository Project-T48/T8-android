package com.project_t48.t8.shell;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.projectt48.T6.enums.enumWs;

import org.junit.Test;

/**
 * Les trois états du bouton du service global et la fermeture du flux qui les accompagne.
 */
public class ServiceUiStateTest {

    @Test
    public void unFluxOuvertEstConnecteQuelQueSoitLeMotif() {
        assertEquals(ServiceUiState.CONNECTED, ServiceUiState.of(true, null));
        assertEquals(ServiceUiState.CONNECTED, ServiceUiState.of(true, enumWs.normalExitWs));
        assertEquals(ServiceUiState.CONNECTED, ServiceUiState.of(true, enumWs.failureExitWs));
    }

    /** The key lock (HiF beta-83): its own state until the keys come back, whatever the exit announced. */
    @Test
    public void unRefusDesClesEstUnEtatAPart() {
        assertEquals(ServiceUiState.KEYS_UNAVAILABLE, ServiceUiState.of(false, enumWs.failureExitWs, true));
        assertEquals(ServiceUiState.KEYS_UNAVAILABLE, ServiceUiState.of(false, null, true));
        assertEquals(ServiceUiState.CONNECTED, ServiceUiState.of(true, null, true));
        assertEquals(ServiceUiState.FAILED, ServiceUiState.of(false, enumWs.failureExitWs, false));
    }

    @Test
    public void unEchecAnnonceEstUnEchec() {
        assertEquals(ServiceUiState.FAILED, ServiceUiState.of(false, enumWs.failureExitWs));
    }

    @Test
    public void uneFinNormaleEtLAbsenceDeMotifSontArretees() {
        assertEquals(ServiceUiState.STOPPED, ServiceUiState.of(false, enumWs.normalExitWs));
        assertEquals(ServiceUiState.STOPPED, ServiceUiState.of(false, null));
    }

    @Test
    public void unAutreMotifQueLesDeuxFinsEstArrete() {
        assertEquals(ServiceUiState.STOPPED, ServiceUiState.of(false, enumWs.notificationMessageWs));
    }

    @Test
    public void seulUneFinAnnonceeFermeLeFlux() {
        assertTrue(ServiceUiState.mustCloseStream(false, enumWs.normalExitWs, false));
        assertTrue(ServiceUiState.mustCloseStream(false, enumWs.failureExitWs, false));
    }

    @Test
    public void relireLEtatNeFermeRien() {
        assertFalse(ServiceUiState.mustCloseStream(false, null, false));
        assertFalse(ServiceUiState.mustCloseStream(false, enumWs.notificationMessageWs, false));
    }

    /** Defect D7 (tests of 2026-11-25): the button closed the stream T7 was retrying after a restart of HiF. */
    @Test
    public void aRetriedLossIsNotClosed() {
        assertFalse(ServiceUiState.mustCloseStream(false, enumWs.failureExitWs, true));
        assertFalse(ServiceUiState.mustCloseStream(false, enumWs.normalExitWs, true));
    }

    @Test
    public void unFluxOuvertNeSeFermeJamais() {
        assertFalse(ServiceUiState.mustCloseStream(true, enumWs.normalExitWs, false));
        assertFalse(ServiceUiState.mustCloseStream(true, enumWs.failureExitWs, false));
        assertFalse(ServiceUiState.mustCloseStream(true, null, false));
    }
}

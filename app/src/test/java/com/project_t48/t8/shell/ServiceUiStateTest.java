package com.project_t48.t8.shell;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.projectt48.T6.enums.enumWs;

import org.junit.Test;

/**
 * Les états de la pastille du service global (G3) et la fermeture du flux qui les accompagne.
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

    // ---- G3 (tests of 2026-11-23): the pill reads five facts, not a snapshot of the last announcement ----

    private static ServiceUiState of(boolean ready, boolean keys, boolean retrying, enumWs lastEnd, boolean running) {
        return ServiceUiState.of(new ServiceUiState.Facts(ready, keys, retrying, lastEnd, running));
    }

    @Test
    public void unEchecResteUnEchecALaRelecture() {
        // before: a reading with no reason fell back on « arrêté »
        assertEquals(ServiceUiState.FAILED, of(false, false, false, enumWs.failureExitWs, false));
    }

    @Test
    public void unServiceQuiTourneSansFluxSeConnecte() {
        assertEquals(ServiceUiState.CONNECTING, of(false, false, false, null, true));
        assertEquals(ServiceUiState.CONNECTING, of(false, false, false, enumWs.normalExitWs, true));
        assertEquals(ServiceUiState.STOPPED, of(false, false, false, null, false));
    }

    @Test
    public void laRepriseDeT7SeVoit() {
        assertEquals(ServiceUiState.RECONNECTING, of(false, false, true, enumWs.failureExitWs, true));
        assertEquals(ServiceUiState.RECONNECTING, of(false, false, true, null, false));
    }

    @Test
    public void lOrdreDesFaits() {
        assertEquals(ServiceUiState.CONNECTED, of(true, true, true, enumWs.failureExitWs, true));
        assertEquals(ServiceUiState.KEYS_UNAVAILABLE, of(false, true, true, enumWs.failureExitWs, true));
        // a failure announced, the service still there for a moment: the failure, until a restart forgets it
        assertEquals(ServiceUiState.FAILED, of(false, false, false, enumWs.failureExitWs, true));
    }

    @Test
    public void seulsLesEtatsArretesProposentDeRelancer() {
        assertTrue(ServiceUiState.FAILED.offersRestart());
        assertTrue(ServiceUiState.STOPPED.offersRestart());
        assertTrue(ServiceUiState.KEYS_UNAVAILABLE.offersRestart());
        assertFalse(ServiceUiState.CONNECTED.offersRestart());
        assertFalse(ServiceUiState.CONNECTING.offersRestart());
        assertFalse(ServiceUiState.RECONNECTING.offersRestart());
    }

    @Test
    public void laFinGardeeSEffaceALOuvertureOuAuRelancement() {
        ServiceEnds.forget();
        ServiceEnds.announced(enumWs.notificationMessageWs);
        assertEquals("un autre motif n'est pas une fin", null, ServiceEnds.last());
        ServiceEnds.announced(enumWs.failureExitWs);
        assertEquals(enumWs.failureExitWs, ServiceEnds.last());
        ServiceEnds.forget();
        assertEquals(null, ServiceEnds.last());
    }
}

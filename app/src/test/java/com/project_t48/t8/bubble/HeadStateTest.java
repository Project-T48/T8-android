package com.project_t48.t8.bubble;

import static org.junit.Assert.assertEquals;

import com.project_t48.t8.shell.ServiceUiState;

import org.junit.Test;

/** What the head of the bubble says of the connection (UI v2 part 5, BULLE-V2 C6, G6). */
public class HeadStateTest {

    @Test
    public void lesGroupesRejointsFontUneTeteConnectee() {
        for (ServiceUiState stream : ServiceUiState.values()) {
            assertEquals(stream.name(), HeadState.CONNECTED, HeadState.of(false, stream));
        }
    }

    @Test
    public void unFluxQuiVientOuQuiReprendFaitUneTeteEnConnexion() {
        assertEquals(HeadState.CONNECTING, HeadState.of(true, ServiceUiState.CONNECTING));
        assertEquals(HeadState.CONNECTING, HeadState.of(true, ServiceUiState.RECONNECTING));
        assertEquals("le flux est ouvert, les groupes se rejoignent", HeadState.CONNECTING,
                HeadState.of(true, ServiceUiState.CONNECTED));
    }

    @Test
    public void unFluxQueRienNeRameneFaitUneTeteCoupee() {
        assertEquals(HeadState.CUT, HeadState.of(true, ServiceUiState.FAILED));
        assertEquals(HeadState.CUT, HeadState.of(true, ServiceUiState.STOPPED));
        assertEquals(HeadState.CUT, HeadState.of(true, ServiceUiState.KEYS_UNAVAILABLE));
    }
}

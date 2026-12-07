package com.project_t48.t8.notify;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/**
 * « Bulle seulement » (owner, 2026-12-06; HiF INTERFACE-V2-PARTIES.md §16): a short message is a Material snackbar in
 * the screen of T8; over the other applications only for the bubble; never a Toast.
 */
public class BriefRouteTest {

    @Test
    public void unEcranDeT8SansBulleGardeLeMessage() {
        assertEquals(BriefRoute.SCREEN, BriefRoute.of(true, false, false));
        assertEquals(BriefRoute.SCREEN, BriefRoute.of(true, false, true));
        assertEquals("sans la permission de superposition, l'écran garde le message", BriefRoute.SCREEN,
                BriefRoute.of(true, true, false));
    }

    /** Owner, 2026-12-07: « la snackBar […] est cachée derrière la bubble ». */
    @Test
    public void laBulleQuiFlotteNeCacheJamaisLeMessage() {
        assertEquals(BriefRoute.BUBBLE, BriefRoute.of(true, true, true));
    }

    @Test
    public void parDessusLesAutresApplicationsSeulementPourLaBulle() {
        assertEquals(BriefRoute.BUBBLE, BriefRoute.of(false, true, true));
        assertEquals("sans bulle, plus de message par-dessus les autres applications", BriefRoute.NONE,
                BriefRoute.of(false, false, true));
        assertEquals("sans la permission de superposition, rien (plus de Toast)", BriefRoute.NONE,
                BriefRoute.of(false, true, false));
    }
}

package com.project_t48.t8.mesh;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** One ephemeral group for the whole account, whatever server launches it (owner, 2026-11-22). */
public class MeshPlaceTest {

    private static final String B = "https://b.exemple.org";

    @Test
    public void theServerWhereItLivesOpensIt() {
        assertEquals(MeshHost.Place.HERE, MeshPlace.place("", true, ""));
        assertEquals(MeshHost.Place.HERE, MeshPlace.place(B, false, "https://B.exemple.org:443/"));
    }

    @Test
    public void heldElsewhereItStaysWhereItIs() {
        assertEquals(MeshHost.Place.ELSEWHERE, MeshPlace.place("", true, B));
        assertEquals(MeshHost.Place.ELSEWHERE, MeshPlace.place(B, true, ""));
    }

    @Test
    public void notHeldItMoves() {
        assertEquals(MeshHost.Place.MOVED, MeshPlace.place("", false, B));
        assertEquals(MeshHost.Place.MOVED, MeshPlace.place(B, false, ""));
    }

    @Test
    public void emptyAndNullAreTheMainServer() {
        assertTrue(MeshPlace.sameServer(null, ""));
        assertFalse(MeshPlace.sameServer(null, B));
        assertTrue(MeshPlace.sameServer(B + "/", "HTTPS://b.exemple.org:443"));
    }
}

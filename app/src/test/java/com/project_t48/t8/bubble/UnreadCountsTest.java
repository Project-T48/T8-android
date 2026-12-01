package com.project_t48.t8.bubble;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.List;

/** The counters of the group pills of the bubble (UI v2 part 5, HiF BULLE-V2.md C7). */
public class UnreadCountsTest {

    @Test
    public void unGroupeQuiNEstPasLuCompteSesMessages() {
        final UnreadCounts counts = new UnreadCounts();
        counts.show("a");
        assertTrue(counts.message("b"));
        assertTrue(counts.message("b"));
        assertTrue("la bulle fermée ne lit pas le groupe affiché", counts.message("a"));
        assertEquals(2, counts.count("b"));
        assertEquals(1, counts.count("a"));
        assertEquals(3, counts.total());
    }

    @Test
    public void leGroupeAfficheDansLaBulleOuverteNeCompteRien() {
        final UnreadCounts counts = new UnreadCounts();
        counts.show("a");
        counts.reading(true);
        assertFalse(counts.message("a"));
        assertEquals(0, counts.count("a"));
        assertTrue(counts.message("b"));
    }

    @Test
    public void ouvrirLaBulleOuAfficherUnGroupeLeLit() {
        final UnreadCounts counts = new UnreadCounts();
        counts.show("a");
        counts.message("a");
        counts.message("b");
        assertTrue("la bulle s'ouvre sur le groupe affiché", counts.reading(true));
        assertEquals(0, counts.count("a"));
        assertTrue(counts.show("b"));
        assertEquals(0, counts.total());
        assertFalse("rien à lire", counts.show("a"));
    }

    @Test
    public void afficherUnGroupeBulleFermeeNeLeLitPas() {
        final UnreadCounts counts = new UnreadCounts();
        counts.message("b");
        assertFalse(counts.show("b"));
        assertEquals(1, counts.count("b"));
        counts.reading(false);
        assertEquals(1, counts.count("b"));
    }

    @Test
    public void unGroupeQuittePerdSonCompteur() {
        final UnreadCounts counts = new UnreadCounts();
        counts.message("a");
        counts.message("b");
        assertTrue(counts.retain(List.of("b")));
        assertEquals(0, counts.count("a"));
        assertFalse(counts.retain(List.of("b")));
    }

    @Test
    public void unGroupeSansIdentifiantNeCompteRien() {
        final UnreadCounts counts = new UnreadCounts();
        assertFalse(counts.message(null));
        assertFalse(counts.message(""));
        assertEquals(0, counts.count(null));
    }

    @Test
    public void leCompteurDit99PlusAuDela() {
        assertEquals("", UnreadCounts.label(0));
        assertEquals("7", UnreadCounts.label(7));
        assertEquals("99", UnreadCounts.label(99));
        assertEquals("99+", UnreadCounts.label(100));
    }
}

package com.project_t48.t8.chat;

import static com.project_t48.t8.chat.TypingPresence.Signal.NONE;
import static com.project_t48.t8.chat.TypingPresence.Signal.STOPPED;
import static com.project_t48.t8.chat.TypingPresence.Signal.TYPING;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;

import com.projectt48.T6.enums.enumWs;
import com.projectt48.T6.model.modelMessageGroup;

import org.junit.Before;
import org.junit.Test;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Le brouillon par groupe et l'annonce de saisie : les deux règles de la zone de saisie qui se jugent
 * sans écran. Le brouillon répété à chaque frappe (FS-01) et l'indicateur retiré trop tôt (FS-02) y
 * sont fixés.
 */
public class ComposerRulesTest {

    @Before
    public void emptyStore() {
        DraftStore.clear();
    }

    // ------------------------------------------------------------------ brouillons

    @Test
    public void unGroupeSansBrouillonALeBrouillonVide() {
        assertEquals("", DraftStore.draftOf("g1"));
        assertEquals("", DraftStore.draftOf(null));
    }

    @Test
    public void leBrouillonEstLeTexteEntierDeLaSaisie() {
        // en tapant « abc », la saisie passe par « a », « ab » puis « abc » : le brouillon est le dernier
        DraftStore.keep("g1", "a", 1);
        DraftStore.keep("g1", "ab", 2);
        DraftStore.keep("g1", "abc", 3);
        assertEquals("abc", DraftStore.draftOf("g1"));
    }

    @Test
    public void chaqueGroupeGardeLeSien() {
        DraftStore.keep("g1", "bonjour", 1);
        DraftStore.keep("g2", "salut", 1);
        assertEquals("bonjour", DraftStore.draftOf("g1"));
        assertEquals("salut", DraftStore.draftOf("g2"));
    }

    @Test
    public void unGroupeSupprimeOubliePourDeBonSonBrouillon() {
        DraftStore.keep("g1", "bonjour", 1);
        DraftStore.keep("g2", "salut", 1);

        DraftStore.forget("g1");
        DraftStore.forget(null);
        DraftStore.forget("inconnu");

        assertEquals("", DraftStore.draftOf("g1"));
        assertEquals("salut", DraftStore.draftOf("g2"));
    }

    @Test
    public void unMessageEnvoyeVideLeBrouillonDeSonGroupeSeulement() {
        DraftStore.keep("g1", "bonjour", 1);
        DraftStore.keep("g2", "salut", 1);
        DraftStore.discard("g1");
        assertEquals("", DraftStore.draftOf("g1"));
        assertEquals("salut", DraftStore.draftOf("g2"));
    }

    @Test
    public void unTexteAbsentEstUnBrouillonVide() {
        DraftStore.keep("g1", "a", 1);
        DraftStore.keep("g1", null, 2);
        assertEquals("", DraftStore.draftOf("g1"));
    }

    // ------------------------------------------------------------------ annonce de saisie

    // D9 (tests of 2026-11-24): the field decides from its own announcements, not from the lines of the account

    @Test
    public void ecrireSansAnnonceAnnonceQueL_onEcrit() {
        final TypingPresence presence = new TypingPresence(() -> "m1");
        assertEquals(TYPING, presence.next(1, 1_000));
        assertTrue(presence.announced());
    }

    @Test
    public void ecrireApresUneAnnonceRecenteNeRienAnnonce() {
        final TypingPresence presence = new TypingPresence(() -> "m1");
        presence.next(1, 1_000);
        assertEquals(NONE, presence.next(5, 1_000 + TypingPresence.REFRESH_MS - 1));
    }

    @Test
    public void ecrireLongtempsRepeteLAnnonce() {
        // the line of the members goes away after a minute without news: a long typing announces again
        final TypingPresence presence = new TypingPresence(() -> "m1");
        presence.next(1, 1_000);
        assertEquals(TYPING, presence.next(9, 1_000 + TypingPresence.REFRESH_MS));
        assertEquals(NONE, presence.next(10, 1_000 + TypingPresence.REFRESH_MS + 1));
    }

    @Test
    public void viderLaSaisieApresUneAnnonceLaRetire() {
        // no longer waits for the announcement to come back from HiF (it used to need the line shown)
        final TypingPresence presence = new TypingPresence(() -> "m1");
        presence.next(1, 1_000);
        assertEquals(STOPPED, presence.next(0, 1_001));
    }

    @Test
    public void viderLaSaisieSansAnnonceNeRienAnnonce() {
        assertEquals(NONE, new TypingPresence(() -> "m1").next(0, 1_000));
    }

    @Test
    public void apresLaFinLaSaisieSuivanteAnnonceDeNouveau() {
        final TypingPresence presence = new TypingPresence(() -> "m1");
        presence.next(1, 1_000);
        presence.reset();
        assertFalse(presence.announced());
        assertEquals(TYPING, presence.next(1, 1_002));
    }

    // ------------------------------------------------------------------ identifiant du message à venir

    @Test
    public void l_identifiantDuMessageEstCreeUneFoisPuisGarde() {
        final AtomicInteger counter = new AtomicInteger();
        final TypingPresence presence = new TypingPresence(() -> "id" + counter.incrementAndGet());

        assertEquals("id1", presence.idMessage());
        assertEquals("id1", presence.idMessage());
        assertEquals(1, counter.get());
    }

    @Test
    public void apresReinitialisationLeMessageSuivantAUnAutreIdentifiant() {
        final AtomicInteger counter = new AtomicInteger();
        final TypingPresence presence = new TypingPresence(() -> "id" + counter.incrementAndGet());

        final String first = presence.idMessage();
        presence.reset();

        assertNotEquals(first, presence.idMessage());
    }

    @Test
    public void l_annoncePorteL_identifiantDuGroupeAucunTexteEtLaCleDonnee() {
        // D15: one static id per group, whatever the message to come
        final modelMessageGroup message = TypingPresence.announcement("g1", "alice", 99L, "cle-presence", null);

        assertEquals("g1", message.getIdGroup());
        assertEquals("g1", message.getIdMessage());
        assertEquals("alice", message.getIdUser());
        assertEquals(99L, message.getDate());
        assertNull(message.getMessage());
        assertEquals("cle-presence", message.getKeyMessage());
        assertTrue("no draft: the drafts are not shared", message.getUpdates().isEmpty());
        assertNull(TypingFrames.draftOf(message));
    }

    @Test
    public void l_annoncePorteLeBrouillonCommeSaSeuleModification() {
        final modelMessageGroup message = TypingPresence.announcement("g1", "alice", 99L, "cle", "bonjour");
        assertEquals(1, message.getUpdates().size());
        assertEquals("bonjour", TypingFrames.draftOf(message));
        assertNull("the text field never carries it", message.getMessage());

        assertEquals("an empty draft erases it everywhere", "",
                TypingFrames.draftOf(TypingPresence.announcement("g1", "alice", 99L, "cle", "")));
    }
}

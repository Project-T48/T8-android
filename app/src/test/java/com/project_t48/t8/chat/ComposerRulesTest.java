package com.project_t48.t8.chat;

import static com.project_t48.t8.chat.TypingPresence.Signal.NONE;
import static com.project_t48.t8.chat.TypingPresence.Signal.STOPPED;
import static com.project_t48.t8.chat.TypingPresence.Signal.TYPING;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;

import com.projectt48.T6.enums.enumWs;
import com.projectt48.T6.model.modelMessageGroup;

import org.junit.Test;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Le brouillon par groupe et l'annonce de saisie : les deux règles de la zone de saisie qui se jugent
 * sans écran. Le brouillon répété à chaque frappe (FS-01) et l'indicateur retiré trop tôt (FS-02) y
 * sont fixés.
 */
public class ComposerRulesTest {

    // ------------------------------------------------------------------ brouillons

    @Test
    public void unGroupeSansBrouillonALeBrouillonVide() {
        assertEquals("", new DraftStore().draftOf("g1"));
        assertEquals("", new DraftStore().draftOf(null));
    }

    @Test
    public void leBrouillonEstLeTexteEntierDeLaSaisie() {
        final DraftStore drafts = new DraftStore();
        // en tapant « abc », la saisie passe par « a », « ab » puis « abc » : le brouillon est le dernier
        drafts.keep("g1", "a");
        drafts.keep("g1", "ab");
        drafts.keep("g1", "abc");
        assertEquals("abc", drafts.draftOf("g1"));
    }

    @Test
    public void chaqueGroupeGardeLeSien() {
        final DraftStore drafts = new DraftStore();
        drafts.keep("g1", "bonjour");
        drafts.keep("g2", "salut");
        assertEquals("bonjour", drafts.draftOf("g1"));
        assertEquals("salut", drafts.draftOf("g2"));
    }

    @Test
    public void unGroupeSupprimeOubliePourDeBonSonBrouillon() {
        final DraftStore drafts = new DraftStore();
        drafts.keep("g1", "bonjour");
        drafts.keep("g2", "salut");

        drafts.forget("g1");
        drafts.forget(null);
        drafts.forget("inconnu");

        assertEquals("", drafts.draftOf("g1"));
        assertEquals("salut", drafts.draftOf("g2"));
    }

    @Test
    public void unMessageEnvoyeVideLeBrouillonDeSonGroupeSeulement() {
        final DraftStore drafts = new DraftStore();
        drafts.keep("g1", "bonjour");
        drafts.keep("g2", "salut");
        drafts.discard("g1");
        assertEquals("", drafts.draftOf("g1"));
        assertEquals("salut", drafts.draftOf("g2"));
    }

    @Test
    public void unTexteAbsentEstUnBrouillonVide() {
        final DraftStore drafts = new DraftStore();
        drafts.keep("g1", "a");
        drafts.keep("g1", null);
        assertEquals("", drafts.draftOf("g1"));
    }

    // ------------------------------------------------------------------ annonce de saisie

    @Test
    public void ecrireSansIndicateurAfficheAnnonceQueL_onEcrit() {
        assertEquals(TYPING, TypingPresence.signalFor(1, enumWs.presCallMessageWs));
        assertEquals(TYPING, TypingPresence.signalFor(12, enumWs.presCallMessageWs));
    }

    @Test
    public void ecrireAvecIndicateurDejaAfficheNeRienAnnonce() {
        assertEquals(NONE, TypingPresence.signalFor(3, enumWs.notificationMessageWs));
    }

    @Test
    public void viderLaSaisieAvecIndicateurLeRetire() {
        assertEquals(STOPPED, TypingPresence.signalFor(0, enumWs.notificationMessageWs));
    }

    @Test
    public void viderLaSaisieSansIndicateurNeRienAnnonce() {
        assertEquals(NONE, TypingPresence.signalFor(0, enumWs.presCallMessageWs));
    }

    @Test
    public void unEtatInconnuNeRienAnnonce() {
        assertEquals(NONE, TypingPresence.signalFor(2, null));
        assertEquals(NONE, TypingPresence.signalFor(0, null));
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
    public void l_annonceNePorteAucunTexteEtLaCleDonnee() {
        final modelMessageGroup message = TypingPresence.announcement("g1", "m1", "alice", 99L, "cle-presence");

        assertEquals("g1", message.getIdGroup());
        assertEquals("m1", message.getIdMessage());
        assertEquals("alice", message.getIdUser());
        assertEquals(99L, message.getDate());
        assertNull(message.getMessage());
        assertEquals("cle-presence", message.getKeyMessage());
    }
}

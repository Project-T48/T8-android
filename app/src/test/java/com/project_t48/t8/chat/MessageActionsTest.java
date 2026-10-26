package com.project_t48.t8.chat;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.projectt48.T6.model.modelMessageGroup;

import org.junit.Test;

/**
 * Ce qui part aux autres membres quand un vote est accepté : seul un vote nouvellement enregistré
 * s'annonce, et l'annonce porte le message voté, pas son texte.
 */
public class MessageActionsTest {

    @Test
    public void seulUnVoteEnregistreS_annonce() {
        assertTrue(MessageActions.announcesVote("ok"));
    }

    @Test
    public void unVoteDejaCompteNeS_annoncePas() {
        assertFalse(MessageActions.announcesVote("exist"));
    }

    @Test
    public void unVoteSurSonPropreMessageNeS_annoncePas() {
        assertFalse(MessageActions.announcesVote("author"));
    }

    @Test
    public void uneReponseAbsenteNeS_annoncePas() {
        assertFalse(MessageActions.announcesVote(null));
    }

    @Test
    public void l_annonceDuVoteDesigneLeMessageVoteSansSonTexte() {
        final modelMessageGroup voted = new modelMessageGroup();
        voted.setIdGroup("g1");
        voted.setIdMessage("m1");
        voted.setIdUser("alice");
        voted.setMessage("bonjour");
        voted.setKeyMessage("cle-du-message");

        final modelMessageGroup announcement = MessageActions.voteAnnouncement(voted, 1234L);

        assertEquals("g1", announcement.getIdGroup());
        assertEquals("m1", announcement.getIdMessage());
        assertEquals("alice", announcement.getIdUser());
        assertEquals(1234L, announcement.getDate());
        assertNull(announcement.getMessage());
        // l'annonce est un autre objet : le message voté garde son texte et sa clé, et l'annonce n'a pas la
        // sienne (l'appelant y pose la clé d'ajout de point du groupe)
        assertEquals("bonjour", voted.getMessage());
        assertEquals("cle-du-message", voted.getKeyMessage());
        assertNotEquals("cle-du-message", announcement.getKeyMessage());
    }
}

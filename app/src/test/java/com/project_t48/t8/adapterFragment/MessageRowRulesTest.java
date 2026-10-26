package com.project_t48.t8.adapterFragment;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/**
 * Les deux règles qui décident, pour une ligne de message, du séparateur de jour et de l'avatar. Elles
 * se jugent sur des libellés de jour et des identifiants, sans appareil.
 */
public class MessageRowRulesTest {

    @Test
    public void lePremierMessageDeLaListeN_aPasDeSeparateur() {
        assertFalse(MessageRowRules.startsNewDay(0, "Il y a quelques secondes", null));
    }

    @Test
    public void unSeparateurOuvreUnJourDifferent() {
        assertTrue(MessageRowRules.startsNewDay(3, "Il y a moins d'un jour", "Il y a quelques secondes"));
    }

    @Test
    public void ilN_yAPasDeSeparateurSousLeMemeJour() {
        assertFalse(MessageRowRules.startsNewDay(3, "Il y a moins d'un jour", "Il y a moins d'un jour"));
    }

    @Test
    public void ilN_yAPasDeSeparateurSansLibelleDeJour() {
        assertFalse(MessageRowRules.startsNewDay(3, "", "Il y a moins d'un jour"));
    }

    @Test
    public void ilN_yAPasDeSeparateurSansMessagePrecedent() {
        assertFalse(MessageRowRules.startsNewDay(3, "Il y a moins d'un jour", null));
    }

    @Test
    public void l_avatarSeMasqueQuandL_auteurEtLeJourSontLesMemes() {
        assertTrue(MessageRowRules.sameAuthorSameDay("alice", "alice", "hier", "hier"));
    }

    @Test
    public void l_avatarSeMontreQuandL_auteurChange() {
        assertFalse(MessageRowRules.sameAuthorSameDay("alice", "bob", "hier", "hier"));
    }

    @Test
    public void l_avatarSeMontreQuandLeJourChange() {
        assertFalse(MessageRowRules.sameAuthorSameDay("alice", "alice", "hier", "avant-hier"));
    }

    @Test
    public void l_avatarSeMontreSansMessagePrecedent() {
        assertFalse(MessageRowRules.sameAuthorSameDay("alice", null, "hier", null));
    }

    @Test
    public void l_avatarSeMontreSansLibelleDeJour() {
        assertFalse(MessageRowRules.sameAuthorSameDay("alice", "alice", "", ""));
    }

    @Test
    public void unAuteurInconnuNeMasquePasL_avatar() {
        assertFalse(MessageRowRules.sameAuthorSameDay(null, null, "hier", "hier"));
    }
}

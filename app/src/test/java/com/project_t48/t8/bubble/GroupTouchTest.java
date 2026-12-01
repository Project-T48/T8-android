package com.project_t48.t8.bubble;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * A touch on a group opens the bubble on it (bug of 2026-12-01, HiF BUGS-2026-12-01.md §2: « la bubble ne s'affiche
 * pas en cliquant sur un groupe »). These tests say nothing of the bubble on a screen.
 */
public class GroupTouchTest {

    @Test
    public void unGroupeRejointSAfficheEtLaBulleSOuvre() {
        assertEquals(GroupTouch.Step.SHOW_AND_OPEN, GroupTouch.of(true, true, true, false, false));
        assertEquals("le groupe déjà affiché ouvre la bulle aussi", GroupTouch.Step.RELOAD_AND_OPEN,
                GroupTouch.of(true, true, true, false, true));
    }

    @Test
    public void uneBulleBloqueeGardeLeGroupeTouchePourLaReponse() {
        assertEquals(GroupTouch.Step.WAIT_FOR_ANSWER, GroupTouch.of(true, false, false, true, false));
        assertEquals("une bulle juste posée ne se réinscrit pas", GroupTouch.Step.WAIT_FOR_ANSWER,
                GroupTouch.of(true, true, true, true, false));
    }

    @Test
    public void unGroupePasEncoreRejointOuSansCleSInscrit() {
        assertEquals(GroupTouch.Step.REGISTER_THEN_WAIT, GroupTouch.of(true, false, true, false, false));
        assertEquals(GroupTouch.Step.REGISTER_THEN_WAIT, GroupTouch.of(true, true, false, false, false));
    }

    @Test
    public void sansBulleLeServiceRepart() {
        assertEquals(GroupTouch.Step.RESTART_SERVICE, GroupTouch.of(false, true, true, false, true));
    }

    @Test
    public void laReponseOuvreLeGroupeTouchéOuLOublie() {
        assertEquals(GroupTouch.Answer.OPEN, GroupTouch.answer(true, true, false));
        assertEquals(GroupTouch.Answer.OPEN, GroupTouch.answer(true, false, true));
        assertEquals("refusé par HiF", GroupTouch.Answer.FORGET, GroupTouch.answer(false, true, false));
        assertEquals("absent de la première réponse", GroupTouch.Answer.FORGET, GroupTouch.answer(false, false, true));
        assertEquals("la réponse d'une autre inscription", GroupTouch.Answer.KEEP, GroupTouch.answer(false, false, false));
    }

    @Test
    public void rienADemanderAHiFNeLaissePlusLaBulleAttendre() {
        assertTrue("tous les groupes suivis sont déjà dans la session", GroupTouch.onlyHeld(0, 2));
        assertFalse(GroupTouch.onlyHeld(1, 2));
        assertFalse("aucun groupe suivi", GroupTouch.onlyHeld(0, 0));
    }

    /** No way out of a touch is silent, and a tap on the tags of a card is the card's. */
    @Test
    public void leToucherNEstJamaisPerdu() throws IOException {
        final String actions = java("adapter/GroupRowActions.java");
        assertEquals("flux fermé, d'un favori ou du serveur principal : on le dit", 2,
                count(actions, "R.string.bubble_stream_cut"));
        final String row = java("adapter/GroupRowHolder.java");
        assertTrue(row.contains("views.tags.addOnItemTouchListener("));
        assertTrue(row.contains("itemView.performClick();"));
        final String service = java("service/serviceGroup.java");
        assertTrue(service.contains("bubble.open(\"groupe \" + idGroup + \" touché\")"));
        assertTrue(service.contains("GroupTouch.onlyHeld("));
    }

    private static int count(String text, String part) {
        int count = 0;
        for (int at = text.indexOf(part); at >= 0; at = text.indexOf(part, at + part.length())) count++;
        return count;
    }

    private static String java(String relative) throws IOException {
        for (String root : new String[]{"src/main/java/com/project_t48/t8/", "app/src/main/java/com/project_t48/t8/"}) {
            final Path path = new File(root + relative).toPath();
            if (Files.isRegularFile(path)) return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
        }
        throw new AssertionError(relative + " introuvable");
    }
}

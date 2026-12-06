package com.project_t48.t8.chat;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.projectt48.T6.model.modelMessageGroup;
import com.projectt48.T7.chat.MessageChange;

import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Loaded messages go at the place of their date (bug of 2026-12-01, HiF BUGS-2026-12-01.md §2: « bulle fermée puis
 * réouverture, le système a écrit avant les anciens items ; cela provoque aussi l'erreur temps inconnu »).
 */
public class DatedMergeTest {

    private static modelMessageGroup message(String id, long date) {
        final modelMessageGroup message = new modelMessageGroup();
        message.setIdMessage(id);
        message.setIdGroup("g");
        message.setDate(date);
        return message;
    }

    private static List<modelMessageGroup> list(modelMessageGroup... rows) {
        final List<modelMessageGroup> list = new ArrayList<>();
        for (modelMessageGroup row : rows) list.add(row);
        return list;
    }

    private static String ids(List<modelMessageGroup> list) {
        final StringBuilder ids = new StringBuilder();
        for (modelMessageGroup row : list) ids.append(row.getIdMessage());
        return ids.toString();
    }

    /** The owner's case: a list left stale, the history gives older and newer messages; the newer go below. */
    @Test
    public void lesMessagesPlusRecentsQueLaListeVontEnBasPasEnTete() {
        final List<modelMessageGroup> shown = list(message("b", 200), message("c", 300));
        final DatedMerge.Result result = DatedMerge.merge(shown,
                list(message("b", 200), message("c", 300), message("d", 400), message("e", 500), message("a", 100)));
        assertEquals("abcde", ids(shown));
        assertEquals(1, result.placed().top());
        assertEquals(2, result.placed().bottom());
        assertEquals(0, result.placed().middle());
    }

    @Test
    public void unMessageManquantAuMilieuReprendSaPlace() {
        final List<modelMessageGroup> shown = list(message("a", 100), message("c", 300));
        final DatedMerge.Result result = DatedMerge.merge(shown, list(message("b", 200)));
        assertEquals("abc", ids(shown));
        assertEquals(1, result.placed().middle());
        assertEquals(List.of(new MessageChange(MessageChange.Kind.INSERTED, 1, 1)), result.changes());
    }

    @Test
    public void aDateEgaleLeMessageChargeVientApresCeuxDejaLa() {
        final List<modelMessageGroup> shown = list(message("a", 100), message("b", 200));
        DatedMerge.merge(shown, list(message("x", 100)));
        assertEquals("axb", ids(shown));
    }

    @Test
    public void unMessageDejaLaNEntrePasDeuxFois() {
        final List<modelMessageGroup> shown = list(message("a", 100));
        final DatedMerge.Result result = DatedMerge.merge(shown, list(message("a", 100), message("a", 100)));
        assertEquals("a", ids(shown));
        assertTrue(result.changes().isEmpty());
        assertEquals(0, result.placed().total());
    }

    @Test
    public void laLigneDAttenteDuRechargementPartEtLesAncienSeSuiventEnUnSeulBloc() {
        final List<modelMessageGroup> shown = new ArrayList<>();
        shown.add(null);
        shown.add(message("c", 300));
        shown.add(message("d", 400));
        final DatedMerge.Result result = DatedMerge.merge(shown, list(message("b", 200), message("a", 100)));
        assertEquals("abcd", ids(shown));
        assertEquals(List.of(new MessageChange(MessageChange.Kind.WAIT_ROW_REMOVED, 0, 1),
                new MessageChange(MessageChange.Kind.INSERTED, 0, 2)), result.changes());
        assertEquals(2, result.placed().top());
    }

    @Test
    public void uneListeVidePrendTousLesMessagesDansLOrdreDesDates() {
        final List<modelMessageGroup> shown = new ArrayList<>();
        final DatedMerge.Result result = DatedMerge.merge(shown,
                list(message("c", 300), message("a", 100), message("b", 200)));
        assertEquals("abc", ids(shown));
        assertEquals(List.of(new MessageChange(MessageChange.Kind.INSERTED, 0, 3)), result.changes());
        assertEquals(3, result.placed().bottom());
    }

    @Test
    public void unMessageSansDateSeCompte() {
        final List<modelMessageGroup> shown = list(message("b", 200));
        final DatedMerge.Result result = DatedMerge.merge(shown, list(message("z", 0)));
        assertEquals("zb", ids(shown));
        assertEquals(1, result.placed().unknownDates());
        assertEquals("1 en tête, 0 au milieu, 0 en bas, 1 sans date", result.placed().describe());
    }

    @Test
    public void rienARecevoirNeChangeQueLaLigneDAttente() {
        final List<modelMessageGroup> shown = new ArrayList<>();
        shown.add(null);
        final DatedMerge.Result result = DatedMerge.merge(shown, null);
        assertTrue(shown.isEmpty());
        assertEquals(List.of(new MessageChange(MessageChange.Kind.WAIT_ROW_REMOVED, 0, 1)), result.changes());
    }

    /** The paths that put messages at the top or at the end without their dates are gone; the left groups go. */
    @Test
    public void lesCheminsSansDateNExistentPlus() throws IOException {
        final String service = java("service/serviceGroup.java");
        assertFalse(service.contains("session.groups().addMessages("));
        assertTrue(service.contains("forgetLeftGroups();"));
        assertTrue("la perte du flux ne fait pas oublier les groupes", service.contains("leaveAllGroups(false);"));
        assertFalse(java("chat/ChatController.java").contains("session.groups().addMessages("));
        final String adapter = java("adapter/MessageListAdapter.java");
        assertFalse(adapter.contains("MessageList.addAll("));
        assertTrue(adapter.contains("DatedMerge.merge(list, toAdd)"));
    }

    private static String java(String relative) throws IOException {
        for (String root : new String[]{"src/main/java/com/project_t48/t8/", "app/src/main/java/com/project_t48/t8/"}) {
            final Path path = new File(root + relative).toPath();
            if (Files.isRegularFile(path)) return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
        }
        throw new AssertionError(relative + " introuvable");
    }
}

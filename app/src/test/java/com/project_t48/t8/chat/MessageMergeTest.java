package com.project_t48.t8.chat;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import com.projectt48.T6.model.modelMessageGroup;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Le tri de la réponse du serveur au chargement des anciens messages : ce que la liste n'a pas, et les
 * auteurs dont on demande le profil.
 */
public class MessageMergeTest {

    private static modelMessageGroup message(String idMessage, String idUser) {
        final modelMessageGroup message = new modelMessageGroup();
        message.setIdMessage(idMessage);
        message.setIdUser(idUser);
        return message;
    }

    private static List<modelMessageGroup> list(modelMessageGroup... messages) {
        return new ArrayList<>(Arrays.asList(messages));
    }

    @Test
    public void lesIdentifiantsIgnorentLesLignesVidesEtLesMessagesSansIdentifiant() {
        final List<modelMessageGroup> shown = list(message("m1", "a"), null, message(null, "a"), message("m2", "b"));
        final Set<String> expected = new HashSet<>(Arrays.asList("m1", "m2"));
        assertEquals(expected, MessageMerge.idsOf(shown));
    }

    @Test
    public void seulsLesMessagesAbsentsDeLaListeSontGardes() {
        final modelMessageGroup old = message("m1", "a");
        final modelMessageGroup fresh = message("m0", "b");
        final List<modelMessageGroup> received = list(old, fresh);

        final List<modelMessageGroup> missing = MessageMerge.missing(Collections.singleton("m1"), received);

        assertEquals(1, missing.size());
        assertSame(fresh, missing.get(0));
    }

    @Test
    public void unMessageRepeteDansLaReponseNEstGardeQuUneFois() {
        final modelMessageGroup first = message("m5", "a");
        final List<modelMessageGroup> received = list(first, message("m5", "a"), message("m6", "a"));

        final List<modelMessageGroup> missing = MessageMerge.missing(Collections.emptySet(), received);

        assertEquals(2, missing.size());
        assertSame(first, missing.get(0));
        assertEquals("m6", missing.get(1).getIdMessage());
    }

    @Test
    public void lesLignesVidesEtLesMessagesSansIdentifiantNeSontJamaisGardes() {
        final List<modelMessageGroup> received = list(null, message(null, "a"), message("m1", "a"));
        assertEquals(1, MessageMerge.missing(Collections.emptySet(), received).size());
    }

    @Test
    public void laListeConnueNEstPasModifiee() {
        final Set<String> known = new HashSet<>(Collections.singleton("m1"));
        MessageMerge.missing(known, list(message("m2", "a")));
        assertEquals(Collections.singleton("m1"), known);
    }

    @Test
    public void uneReponseDejaConnueNeDonneRien() {
        final Set<String> known = new HashSet<>(Arrays.asList("m1", "m2"));
        assertTrue(MessageMerge.missing(known, list(message("m1", "a"), message("m2", "b"))).isEmpty());
    }

    @Test
    public void lesAuteursSontDistinctsDansLOrdreDeLaReponse() {
        final List<modelMessageGroup> received = list(message("m1", "bob"), message("m2", "alice"),
                null, message("m3", "bob"), message("m4", null));
        assertEquals(Arrays.asList("bob", "alice"), MessageMerge.authorsOf(received));
    }

    @Test
    public void sansReponseIlNYAPasDAuteur() {
        assertTrue(MessageMerge.authorsOf(null).isEmpty());
    }
}

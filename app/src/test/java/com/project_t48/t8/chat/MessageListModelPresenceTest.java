package com.project_t48.t8.chat;

import static com.project_t48.t8.chat.MessageRows.changed;
import static com.project_t48.t8.chat.MessageRows.changes;
import static com.project_t48.t8.chat.MessageRows.ids;
import static com.project_t48.t8.chat.MessageRows.inserted;
import static com.project_t48.t8.chat.MessageRows.list;
import static com.project_t48.t8.chat.MessageRows.message;
import static com.project_t48.t8.chat.MessageRows.stopped;
import static com.project_t48.t8.chat.MessageRows.text;
import static com.project_t48.t8.chat.MessageRows.typing;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.project_t48.t8.chat.MessageListModel.Change;
import com.projectt48.T6.model.modelMessageGroup;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;
import com.projectt48.T7.chat.MurmurBoard;

/**
 * Ce qui entre dans la liste d'un message arrivé du flux. « Il écrit » n'y entre plus (defect D15 of the tests of
 * 2026-11-25): its frames go to {@link MurmurBoard}, and the message that follows a typing is a row like any other.
 */
public class MessageListModelPresenceTest {

    @Test
    public void unMessageSAjouteALaFin() {
        final List<modelMessageGroup> list = list(text("m1", "ana"));

        final List<Change> result = MessageListModel.insert(list, text("m2", "bob"), false);

        assertEquals(Arrays.asList("m1", "m2"), ids(list));
        assertEquals(changes(inserted(1)), result);
    }

    @Test
    public void unMessageEnOrdreInverseSAjouteEnTeteEtRedessineLaLigneQuiLeSuit() {
        final List<modelMessageGroup> list = list(text("m1", "ana"), text("m2", "ana"));

        final List<Change> result = MessageListModel.insert(list, text("m0", "bob"), true);

        assertEquals(Arrays.asList("m0", "m1", "m2"), ids(list));
        // c'est la ligne voisine qui dépend du nouveau message, pas la ligne qui vient d'arriver (AD-63)
        assertEquals(changes(inserted(0), changed(1)), result);
    }

    @Test
    public void unMessageEnOrdreInverseDansUneListeVideNAnnonceQueSonInsertion() {
        final List<modelMessageGroup> list = list();

        assertEquals(changes(inserted(0)), MessageListModel.insert(list, text("m0", "bob"), true));
    }

    @Test
    public void unMessageSansEtiquetteSAjoute() {
        final List<modelMessageGroup> list = list(text("m0", "ana"));

        final List<Change> result = MessageListModel.insert(list, message("m1", "ana", null), false);

        assertEquals(Arrays.asList("m0", "m1"), ids(list));
        assertEquals(changes(inserted(1)), result);
    }

    @Test
    public void uneAnnonceDeSaisieNEntreJamaisDansLaListe() {
        final List<modelMessageGroup> list = list(text("m1", "ana"));

        assertTrue(MessageListModel.insert(list, typing("g1", "bob"), false).isEmpty());
        assertTrue(MessageListModel.insert(list, typing("g1", "bob"), true).isEmpty());

        assertEquals(Arrays.asList("m1"), ids(list));
    }

    @Test
    public void uneFinDeSaisieNeRetireNiNAjouteRien() {
        final List<modelMessageGroup> list = list(text("m1", "ana"), text("g1", "bob"));

        assertTrue(MessageListModel.insert(list, stopped("g1", "bob"), false).isEmpty());

        assertEquals(Arrays.asList("m1", "g1"), ids(list));
    }

    @Test
    public void leMessageQuiSuitUneSaisieSAjouteCommeLesAutres() {
        // the announcement carried the id of the group (D15): its message never replaces anything
        final List<modelMessageGroup> list = list(text("m1", "ana"));
        MessageListModel.insert(list, typing("g1", "bob"), false);

        final List<Change> result = MessageListModel.insert(list, text("m2", "bob"), false);

        assertEquals(Arrays.asList("m1", "m2"), ids(list));
        assertEquals(changes(inserted(1)), result);
    }

    @Test
    public void unMessageDejaAfficheNeRevientPas() {
        // l'écho du serveur, ou la réémission du flux après une reconnexion
        final List<modelMessageGroup> list = list(text("m1", "ana"));

        final List<Change> result = MessageListModel.insert(list, text("m1", "ana"), false);

        assertEquals(1, list.size());
        assertTrue(result.isEmpty());
    }

    @Test
    public void unMessageSansIdentifiantEntreToujours() {
        final List<modelMessageGroup> list = list(text(null, "ana"));

        final List<Change> result = MessageListModel.insert(list, text(null, "ana"), false);

        assertEquals(2, list.size());
        assertEquals(changes(inserted(1)), result);
    }

    @Test
    public void laLigneDAttenteNEmpecheRienEtResteEnTete() {
        final List<modelMessageGroup> list = list(null, text("m1", "ana"));

        final List<Change> result = MessageListModel.insert(list, text("m2", "bob"), false);

        assertEquals(Arrays.asList(null, "m1", "m2"), ids(list));
        assertEquals(changes(inserted(2)), result);
    }
}

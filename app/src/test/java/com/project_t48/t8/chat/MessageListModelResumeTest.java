package com.project_t48.t8.chat;

import static com.project_t48.t8.chat.MessageRows.changed;
import static com.project_t48.t8.chat.MessageRows.changes;
import static com.project_t48.t8.chat.MessageRows.refreshed;
import static com.project_t48.t8.chat.MessageRows.ids;
import static com.project_t48.t8.chat.MessageRows.inserted;
import static com.project_t48.t8.chat.MessageRows.list;
import static com.project_t48.t8.chat.MessageRows.removed;
import static com.project_t48.t8.chat.MessageRows.text;
import static com.project_t48.t8.chat.MessageRows.typing;
import static com.project_t48.t8.chat.MessageRows.waitRowRemoved;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.project_t48.t8.chat.MessageListModel.Change;
import com.projectt48.T6.model.modelMessageGroup;
import com.projectt48.T6.model.modelUpdateMessage;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * La reprise du flux : le groupe affiché est relu en entier et fusionné dans la liste. Pendant la
 * coupure le client n'a reçu ni message, ni vote, ni modification, et le serveur ne rejoue rien.
 */
public class MessageListModelResumeTest {

    private static modelMessageGroup dated(String idMessage, long date) {
        final modelMessageGroup message = text(idMessage, "ana");
        message.setDate(date);
        return message;
    }

    private static modelMessageGroup withPoints(String idMessage, int points) {
        final modelMessageGroup message = text(idMessage, "ana");
        message.setPoints(points);
        return message;
    }

    private static modelUpdateMessage update(String newMessage, long date) {
        final modelUpdateMessage update = new modelUpdateMessage();
        update.setNewMessage(newMessage);
        update.setDate(date);
        return update;
    }

    // ---- ce qui est arrivé pendant la coupure ----

    @Test
    public void lesMessagesArrivesPendantLaCoupureSAjoutentALaSuite() {
        final List<modelMessageGroup> list = list(dated("m1", 10), dated("m2", 20));

        final List<Change> result = MessageListModel.resume(list,
                list(dated("m1", 10), dated("m2", 20), dated("m3", 30), dated("m4", 40)));

        assertEquals(Arrays.asList("m1", "m2", "m3", "m4"), ids(list));
        assertEquals(changes(inserted(2, 2)), result);
    }

    @Test
    public void leServeurNeRangePasSesLignesElleSontTrieesParDate() {
        final List<modelMessageGroup> list = list(dated("m1", 10));

        MessageListModel.resume(list, list(dated("m4", 40), dated("m2", 20), dated("m3", 30), dated("m1", 10)));

        assertEquals(Arrays.asList("m1", "m2", "m3", "m4"), ids(list));
    }

    @Test
    public void unMessageDejaAfficheNEntrePasUneSecondeFoisEtRienDeNouveauNeChangeRien() {
        final List<modelMessageGroup> list = list(dated("m1", 10), dated("m2", 20));

        final List<Change> result = MessageListModel.resume(list, list(dated("m2", 20), dated("m1", 10)));

        assertEquals(Arrays.asList("m1", "m2"), ids(list));
        assertTrue(result.isEmpty());
    }

    @Test
    public void unMessageRepeteDansLaReponseNEntreQuUneFois() {
        final List<modelMessageGroup> list = list(dated("m1", 10));

        MessageListModel.resume(list, list(dated("m2", 20), dated("m2", 20)));

        assertEquals(Arrays.asList("m1", "m2"), ids(list));
    }

    @Test
    public void unMessageSansIdentifiantEntreEtUneLigneVideNon() {
        final List<modelMessageGroup> list = list(dated("m1", 10));
        final modelMessageGroup anonymous = text(null, "ana");
        anonymous.setDate(20);

        MessageListModel.resume(list, list(anonymous, null));

        assertEquals(Arrays.asList("m1", null), ids(list));
    }

    @Test
    public void laListeVideRecoitToutLeGroupe() {
        final List<modelMessageGroup> list = list();

        final List<Change> result = MessageListModel.resume(list, list(dated("m2", 20), dated("m1", 10)));

        assertEquals(Arrays.asList("m1", "m2"), ids(list));
        assertEquals(changes(inserted(0, 2)), result);
    }

    // ---- ce que le serveur sait de plus récent sur les messages affichés ----

    @Test
    public void lesPointsMontentEtNeBaissentJamais() {
        final List<modelMessageGroup> list = list(withPoints("m1", 2), withPoints("m2", 5));

        final List<Change> result = MessageListModel.resume(list, list(withPoints("m1", 4), withPoints("m2", 3)));

        assertEquals(4, list.get(0).getPoints(), 0);
        assertEquals("un vote est définitif : la valeur ne descend pas", 5, list.get(1).getPoints(), 0);
        assertEquals(changes(refreshed(0)), result);
    }

    @Test
    public void unVoteDeLAppelantUneFoisDonneLeResteEtSeRedessine() {
        final modelMessageGroup shown = text("m1", "ana");
        final modelMessageGroup server = text("m1", "ana");
        server.setUserVoted(true);
        final List<modelMessageGroup> list = list(shown);

        final List<Change> result = MessageListModel.resume(list, list(server));

        assertTrue(shown.isUserVoted());
        assertEquals(changes(refreshed(0)), result);

        final modelMessageGroup later = text("m1", "ana");
        MessageListModel.resume(list, list(later));
        assertTrue("une réponse sans vote n'efface pas un vote donné", shown.isUserVoted());
    }

    @Test
    public void lesModificationsPlusLonguesDuServeurSontReprisesLesPlusCourtesNon() {
        final modelMessageGroup edited = text("m1", "ana");
        edited.setUpdates(new ArrayList<>(List.of(update("v2", 20))));
        final modelMessageGroup untouched = text("m2", "ana");
        untouched.setUpdates(new ArrayList<>(List.of(update("a", 10), update("b", 20))));
        final List<modelMessageGroup> list = list(edited, untouched);

        final modelMessageGroup serverEdited = text("m1", "ana");
        serverEdited.setUpdates(new ArrayList<>(List.of(update("v2", 20), update("v3", 30))));
        final modelMessageGroup serverShorter = text("m2", "ana");
        serverShorter.setUpdates(new ArrayList<>(List.of(update("a", 10))));

        final List<Change> result = MessageListModel.resume(list, list(serverEdited, serverShorter));

        assertEquals(2, edited.getUpdates().size());
        assertEquals("v3", edited.getUpdates().get(1).getNewMessage());
        assertEquals(2, untouched.getUpdates().size());
        assertEquals(changes(refreshed(0)), result);
    }

    @Test
    public void unMessageSansUpdatesRecoitCellesDuServeur() {
        final modelMessageGroup shown = text("m1", "ana");
        final modelMessageGroup server = text("m1", "ana");
        server.setUpdates(new ArrayList<>(List.of(update("v2", 20))));

        MessageListModel.resume(list(shown), list(server));

        assertEquals(1, shown.getUpdates().size());
    }

    @Test
    public void ceQuiNeChangePasNeRedessinePas() {
        final List<modelMessageGroup> list = list(withPoints("m1", 3));

        assertTrue(MessageListModel.resume(list, list(withPoints("m1", 3))).isEmpty());
    }

    // ---- lignes d'attente et de présence ----

    @Test
    public void laLigneDAttenteDUnRechargementDisparait() {
        final List<modelMessageGroup> list = list(null, dated("m2", 20));

        final List<Change> result = MessageListModel.resume(list, list(dated("m2", 20), dated("m3", 30)));

        assertEquals(Arrays.asList("m2", "m3"), ids(list));
        assertEquals(changes(waitRowRemoved(0), inserted(1)), result);
    }

    @Test
    public void uneLigneIlEcritDontLeMessageDefinitifArriveEstRetiree() {
        final List<modelMessageGroup> list = list(dated("m1", 10), typing("m2", "bob"));

        final List<Change> result = MessageListModel.resume(list, list(dated("m1", 10), dated("m2", 20)));

        assertEquals("la ligne « il écrit » est remplacée par le message", Arrays.asList("m1", "m2"), ids(list));
        assertFalse(list.get(1).getTagMessage() == typing("x", "bob").getTagMessage());
        assertEquals(changes(removed(1), inserted(1)), result);
    }

    @Test
    public void uneLigneIlEcritSansMessageDefinitifRestePlace() {
        final List<modelMessageGroup> list = list(dated("m1", 10), typing("m9", "bob"));

        final List<Change> result = MessageListModel.resume(list, list(dated("m1", 10), dated("m2", 20)));

        assertEquals(Arrays.asList("m1", "m9", "m2"), ids(list));
        assertEquals(changes(inserted(2)), result);
    }

    @Test
    public void lesPositionsDesLignesRedessineesSontCellesApresLesRetraits() {
        final List<modelMessageGroup> list = list(null, typing("m5", "bob"), withPoints("m1", 1));

        final List<Change> result = MessageListModel.resume(list, list(withPoints("m1", 4), dated("m5", 50)));

        // l'attente part (0), la ligne « il écrit » part (devenue 0), m1 est alors à la position 0
        assertEquals(changes(waitRowRemoved(0), removed(0), refreshed(0), inserted(1)), result);
        assertEquals(Arrays.asList("m1", "m5"), ids(list));
        assertEquals(4, list.get(0).getPoints(), 0);
    }
}

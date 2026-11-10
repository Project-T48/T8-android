package com.project_t48.t8.chat;

import static com.project_t48.t8.chat.MessageRows.changed;
import static com.project_t48.t8.chat.MessageRows.changes;
import static com.project_t48.t8.chat.MessageRows.ids;
import static com.project_t48.t8.chat.MessageRows.inserted;
import static com.project_t48.t8.chat.MessageRows.list;
import static com.project_t48.t8.chat.MessageRows.text;
import static com.project_t48.t8.chat.MessageRows.waitRowRemoved;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import com.project_t48.t8.chat.MessageListModel.Change;
import com.projectt48.T6.model.modelMessageGroup;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * La liste des messages d'un groupe, hors présence d'appel (voir {@link MessageListModelPresenceTest}) : les
 * messages chargés, l'expiration, la ligne d'attente d'un rechargement et les lectures.
 */
public class MessageListModelTest {

    // ---- addAll ----

    @Test
    public void lHistoriqueRecuDansLeDesordreSAfficheDansLOrdreDesDates() {
        final List<modelMessageGroup> list = list(text("m4", "ana"));
        list.get(0).setDate(4000);
        final modelMessageGroup late = text("m3", "ana");
        late.setDate(3000);
        final modelMessageGroup early = text("m1", "ana");
        early.setDate(1000);
        final modelMessageGroup middle = text("m2", "ana");
        middle.setDate(2000);

        MessageListModel.addAll(list, list(late, early, middle), true);

        assertEquals(Arrays.asList("m1", "m2", "m3", "m4"), ids(list));
    }

    @Test
    public void lesAnciensMessagesSAjoutentEnTete() {
        final List<modelMessageGroup> list = list(text("m3", "ana"));

        final List<Change> result = MessageListModel.addAll(
                list, list(text("m1", "ana"), text("m2", "ana")), true);

        assertEquals(Arrays.asList("m1", "m2", "m3"), ids(list));
        assertEquals(changes(inserted(0, 2)), result);
    }

    @Test
    public void lesMessagesChargesSAjoutentALaSuiteSansOrdreInverse() {
        final List<modelMessageGroup> list = list(text("m1", "ana"));

        final List<Change> result = MessageListModel.addAll(list, list(text("m2", "ana"), text("m3", "ana")), false);

        assertEquals(Arrays.asList("m1", "m2", "m3"), ids(list));
        assertEquals(changes(inserted(1, 2)), result);
    }

    @Test
    public void laLigneDAttenteDisparaitAvecLArriveeDesMessages() {
        final List<modelMessageGroup> list = list(null, text("m3", "ana"));

        final List<Change> result = MessageListModel.addAll(list, list(text("m2", "ana")), true);

        assertEquals(Arrays.asList("m2", "m3"), ids(list));
        // d'abord l'attente, puis l'insertion calculée sur la liste sans elle
        assertEquals(changes(waitRowRemoved(0), inserted(0)), result);
    }

    @Test
    public void unRechargementSansRienDeNouveauNeRetireQueLAttente() {
        final List<modelMessageGroup> list = list(null, text("m1", "ana"));

        final List<Change> result = MessageListModel.addAll(list, list(text("m1", "ana")), true);

        assertEquals(Collections.singletonList("m1"), ids(list));
        assertEquals(changes(waitRowRemoved(0)), result);
    }

    @Test
    public void lesMessagesDejaPresentsOuRepetesEntrentUneSeuleFois() {
        final List<modelMessageGroup> list = list(text("m2", "ana"));

        final List<Change> result = MessageListModel.addAll(
                list, list(text("m1", "ana"), text("m2", "ana"), text("m1", "ana")), true);

        assertEquals(Arrays.asList("m1", "m2"), ids(list));
        assertEquals(changes(inserted(0)), result);
    }

    @Test
    public void lesMessagesSansIdentifiantEntrentEtLesLignesVidesNon() {
        final List<modelMessageGroup> list = list();

        final List<Change> result = MessageListModel.addAll(
                list, list(text(null, "ana"), null, text(null, "bob")), false);

        assertEquals(2, list.size());
        assertEquals(changes(inserted(0, 2)), result);
    }

    @Test
    public void rienDeNouveauNeDonneAucuneAnnonce() {
        final List<modelMessageGroup> list = list(text("m1", "ana"));

        assertTrue(MessageListModel.addAll(list, list(text("m1", "ana")), true).isEmpty());
        assertTrue(MessageListModel.addAll(list, new ArrayList<modelMessageGroup>(), true).isEmpty());
    }

    // ---- markObsolete ----

    @Test
    public void lExpirationMarqueLeMessageEtLeRedessine() {
        final modelMessageGroup old = text("m1", "ana");
        final List<modelMessageGroup> list = list(text("m0", "bob"), old);

        final List<Change> result = MessageListModel.markObsolete(list, "m1");

        assertTrue(old.isObsolete());
        assertEquals(changes(changed(1)), result);
    }

    @Test
    public void unMessageDejaObsoleteOuInconnuNeChangeRien() {
        final modelMessageGroup old = text("m1", "ana");
        old.setObsolete(true);
        final List<modelMessageGroup> list = list(null, old);

        assertTrue(MessageListModel.markObsolete(list, "m1").isEmpty());
        assertTrue(MessageListModel.markObsolete(list, "zz").isEmpty());
        assertTrue(MessageListModel.markObsolete(list, null).isEmpty());
        // la ligne d'attente reste : l'expiration ne touche pas à un rechargement en cours (AD-61)
        assertNull(list.get(0));
    }

    // ---- ligne d'attente ----

    @Test
    public void laLigneDAttenteSePoseEnTeteUneSeuleFois() {
        final List<modelMessageGroup> list = list(text("m1", "ana"));

        assertEquals(changes(inserted(0)), MessageListModel.addWaitRow(list));
        assertTrue(MessageListModel.addWaitRow(list).isEmpty());

        assertEquals(Arrays.asList(null, "m1"), ids(list));
    }

    @Test
    public void laLigneDAttenteSePoseDansUneListeVide() {
        final List<modelMessageGroup> list = list();

        assertEquals(changes(inserted(0)), MessageListModel.addWaitRow(list));
        assertEquals(1, list.size());
    }

    @Test
    public void lEchecDuChargementRetireLaLigneDAttente() {
        final List<modelMessageGroup> list = list(null, text("m1", "ana"));

        assertEquals(changes(waitRowRemoved(0)), MessageListModel.removeWaitRow(list));
        assertTrue(MessageListModel.removeWaitRow(list).isEmpty());
        assertEquals(Collections.singletonList("m1"), ids(list));
    }

    // ---- removeMessage (suppression par l'auteur) ----

    @Test
    public void unMessageSupprimeDisparaitSansRienAsaPlace() {
        final List<modelMessageGroup> list = list(text("m1", "ana"), text("m2", "bob"), text("m3", "ana"));

        final List<Change> result = MessageListModel.removeMessage(list, "m2");

        assertEquals(Arrays.asList("m1", "m3"), ids(list));
        assertEquals(changes(MessageRows.removed(1)), result);
    }

    @Test
    public void unMessageSupprimeQueLaListeNeContientPasNeChangeRien() {
        // plus ancien que ce qui est chargé, ou groupe jamais ouvert
        final List<modelMessageGroup> list = list(text("m1", "ana"));

        assertTrue(MessageListModel.removeMessage(list, "zz").isEmpty());
        assertTrue(MessageListModel.removeMessage(list, null).isEmpty());
        assertTrue(MessageListModel.removeMessage(new ArrayList<>(), "m1").isEmpty());
        assertEquals(Collections.singletonList("m1"), ids(list));
    }

    @Test
    public void laSuppressionNeTouchePasALaLigneDAttenteNiALaLigneIlEcrit() {
        // la ligne « il écrit » porte l'identifiant du message à venir : l'événement ne la concerne pas
        final List<modelMessageGroup> list = list(null, text("m1", "ana"), MessageRows.typing("m2", "bob"));

        final List<Change> result = MessageListModel.removeMessage(list, "m2");

        assertTrue(result.isEmpty());
        assertEquals(Arrays.asList(null, "m1", "m2"), ids(list));

        assertEquals(changes(MessageRows.removed(1)), MessageListModel.removeMessage(list, "m1"));
        assertEquals(Arrays.asList(null, "m2"), ids(list));
    }

    // ---- lectures ----

    @Test
    public void unePositionHorsDeLaListeNeDonneAucunMessage() {
        // la liste raccourcit pendant qu'un autre fil la lit (AD-55)
        final modelMessageGroup first = text("m1", "ana");
        final List<modelMessageGroup> list = list(first);

        assertSame(first, MessageListModel.itemAt(list, 0));
        assertNull(MessageListModel.itemAt(list, 1));
        assertNull(MessageListModel.itemAt(list, -1));
        assertNull(MessageListModel.itemAt(list((modelMessageGroup) null), 0));
    }

    @Test
    public void unMessageIntrouvableEstALaPositionMoinsUn() {
        // 0 est une position valide : l'ancien code rafraîchissait la première ligne (AD-54)
        final List<modelMessageGroup> list = list(null, text("m1", "ana"), text("m2", "ana"));

        assertEquals(2, MessageListModel.indexOf(list, "m2"));
        assertEquals(-1, MessageListModel.indexOf(list, "zz"));
        assertEquals(-1, MessageListModel.indexOf(list, null));
    }
}

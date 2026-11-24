package com.project_t48.t8.chat;

import static com.project_t48.t8.chat.MessageRows.changed;
import static com.project_t48.t8.chat.MessageRows.changes;
import static com.project_t48.t8.chat.MessageRows.ids;
import static com.project_t48.t8.chat.MessageRows.inserted;
import static com.project_t48.t8.chat.MessageRows.list;
import static com.project_t48.t8.chat.MessageRows.message;
import static com.project_t48.t8.chat.MessageRows.removed;
import static com.project_t48.t8.chat.MessageRows.stopped;
import static com.project_t48.t8.chat.MessageRows.text;
import static com.project_t48.t8.chat.MessageRows.typing;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import com.project_t48.t8.chat.MessageListModel.Change;
import com.projectt48.T6.enums.enumWs;
import com.projectt48.T6.model.modelMessageGroup;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * La présence d'appel — l'indicateur « il écrit » — est le code le plus subtil du chat : chaque scénario a
 * son test, et les annonces attendues sont celles que RecyclerView doit recevoir, dans l'ordre.
 */
public class MessageListModelPresenceTest {

    // ---- insert : un message sans présence ----

    @Test
    public void unMessageSansPresenceSAjouteALaFin() {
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
    public void unMessageSansEtiquetteSAjouteSansChercherDePresence() {
        final List<modelMessageGroup> list = list(typing("p1", "ana"));

        final List<Change> result = MessageListModel.insert(list, message("m1", "ana", null), false);

        assertEquals(Arrays.asList("p1", "m1"), ids(list));
        assertEquals(changes(inserted(1)), result);
    }

    // ---- insert : l'annonce « il écrit » ----

    @Test
    public void uneAnnonceDeSaisieSAjouteCommeUneLigne() {
        final List<modelMessageGroup> list = list(text("m1", "bob"));

        final List<Change> result = MessageListModel.insert(list, typing("p1", "ana"), false);

        assertEquals(Arrays.asList("m1", "p1"), ids(list));
        assertEquals(changes(inserted(1)), result);
    }

    @Test
    public void uneAnnonceRepeteeDuMemeMessageEstIgnoree() {
        final List<modelMessageGroup> list = list(typing("p1", "ana"));

        final List<Change> result = MessageListModel.insert(list, typing("p1", "ana"), false);

        assertEquals(Collections.singletonList("p1"), ids(list));
        assertTrue(result.isEmpty());
    }

    @Test
    public void deuxAppareilsDuMemeCompteOntChacunLeurLigne() {
        // D9 (tests of 2026-11-24): one account on two devices, two messages being written
        final List<modelMessageGroup> list = list(typing("p1", "ana"));

        final List<Change> result = MessageListModel.insert(list, typing("p2", "ana"), false);

        assertEquals(Arrays.asList("p1", "p2"), ids(list));
        assertEquals(changes(inserted(1)), result);
    }

    @Test
    public void leMessageDUnAppareilNeRemplaceQueSaLigne() {
        final modelMessageGroup other = typing("p1", "ana");
        final List<modelMessageGroup> list = list(other, typing("p2", "ana"));

        final List<Change> result = MessageListModel.insert(list, text("p2", "ana"), false);

        assertEquals(changes(changed(1)), result);
        assertSame(other, list.get(0));
        assertEquals(enumWs.notificationMessageWs, list.get(1).getTagMessage());
    }

    @Test
    public void laFinDeSaisieDUnAppareilNeRetireQueSaLigne() {
        final List<modelMessageGroup> list = list(typing("p1", "ana"), typing("p2", "ana"));

        final List<Change> result = MessageListModel.insert(list, stopped("p1", "ana"), false);

        assertEquals(Collections.singletonList("p2"), ids(list));
        assertEquals(changes(removed(0)), result);
    }

    @Test
    public void personneNeRetireLaLigneDUnAutreAuteur() {
        // the same id from another author touches nothing
        final List<modelMessageGroup> list = list(typing("p1", "ana"));

        assertTrue(MessageListModel.insert(list, stopped("p1", "bob"), false).isEmpty());
        assertEquals(Collections.singletonList("p1"), ids(list));
    }

    @Test
    public void lAnnonceDUnAutreAuteurAUneLigneAPart() {
        final List<modelMessageGroup> list = list(typing("p1", "ana"));

        final List<Change> result = MessageListModel.insert(list, typing("p2", "bob"), false);

        assertEquals(Arrays.asList("p1", "p2"), ids(list));
        assertEquals(changes(inserted(1)), result);
    }

    // ---- insert : le message définitif ----

    @Test
    public void leMessageRemplaceLIndicateurDeSaisieDeSonAuteur() {
        final modelMessageGroup indicator = typing("m1", "ana");
        final modelMessageGroup real = text("m1", "ana");
        final List<modelMessageGroup> list = list(text("m0", "bob"), indicator);

        final List<Change> result = MessageListModel.insert(list, real, false);

        // même nombre de lignes : une mise à jour, pas une insertion (AD-51)
        assertEquals(2, list.size());
        assertSame(real, list.get(1));
        assertEquals(changes(changed(1)), result);
    }

    @Test
    public void leMessageDefinitifPorteLeMemeIdentifiantQueLAnnonceEtLaRemplaceQuandMeme() {
        // l'identifiant de l'annonce est celui du message à venir : la ligne « il écrit » ne compte pas comme
        // « message déjà affiché », sans quoi le message serait jeté et l'indicateur resterait
        final List<modelMessageGroup> list = list(typing("m7", "ana"));

        final List<Change> result = MessageListModel.insert(list, text("m7", "ana"), false);

        assertEquals(changes(changed(0)), result);
        assertEquals(enumWs.notificationMessageWs, list.get(0).getTagMessage());
    }

    @Test
    public void leMessageNeRemplacePasLIndicateurDUnAutreAuteur() {
        final modelMessageGroup indicator = typing("p1", "ana");
        final List<modelMessageGroup> list = list(indicator);

        final List<Change> result = MessageListModel.insert(list, text("m1", "bob"), false);

        assertEquals(Arrays.asList("p1", "m1"), ids(list));
        assertSame(indicator, list.get(0));
        assertEquals(changes(inserted(1)), result);
    }

    // ---- insert : la fin de saisie ----

    @Test
    public void laFinDeSaisieRetireLIndicateur() {
        final List<modelMessageGroup> list = list(text("m0", "bob"), typing("p1", "ana"), text("m2", "bob"));

        final List<Change> result = MessageListModel.insert(list, stopped("p1", "ana"), false);

        assertEquals(Arrays.asList("m0", "m2"), ids(list));
        assertEquals(changes(removed(1)), result);
    }

    @Test
    public void uneFinDeSaisieSansIndicateurNeFaitRienEtNeSAffichePas() {
        final List<modelMessageGroup> list = list(text("m0", "bob"));

        final List<Change> result = MessageListModel.insert(list, stopped("p1", "ana"), false);

        assertEquals(Collections.singletonList("m0"), ids(list));
        assertTrue(result.isEmpty());
    }

    @Test
    public void laFinDeSaisieDUnAutreAuteurNeRetirePasLIndicateur() {
        final List<modelMessageGroup> list = list(typing("p1", "ana"));

        final List<Change> result = MessageListModel.insert(list, stopped("p2", "bob"), false);

        assertEquals(Collections.singletonList("p1"), ids(list));
        assertTrue(result.isEmpty());
    }

    // ---- insert : un autre message de l'auteur qui écrit ----

    @Test
    public void unAutreMessageDeLAuteurQuiEcritEstAjouteEtLIndicateurReste() {
        // l'ancien code ne traitait que le message définitif et la fin de saisie : tout autre message d'un
        // auteur qui tapait était jeté (AD-50)
        final modelMessageGroup indicator = typing("p1", "ana");
        final List<modelMessageGroup> list = list(indicator);

        final List<Change> result = MessageListModel.insert(
                list, message("u1", "ana", enumWs.notificationUpdateMessageWs), false);

        assertEquals(Arrays.asList("p1", "u1"), ids(list));
        assertSame(indicator, list.get(0));
        assertEquals(changes(inserted(1)), result);
    }

    @Test
    public void unAutreMessageDeLAuteurQuiEcritEnOrdreInverseSAjouteEnTete() {
        final List<modelMessageGroup> list = list(typing("p1", "ana"));

        final List<Change> result = MessageListModel.insert(
                list, message("u1", "ana", enumWs.notificationUpdateMessageWs), true);

        assertEquals(Arrays.asList("u1", "p1"), ids(list));
        assertEquals(changes(inserted(0), changed(1)), result);
    }

    // ---- insert : lignes en double et messages répétés ----

    @Test
    public void unMessageDUnAutreIdentifiantNeRetireAucuneLigneDeSonAuteur() {
        // the lines of the author's other device stay; a stale one goes with its age (expireTyping)
        final List<modelMessageGroup> list = list(typing("p1", "ana"), text("m1", "bob"));

        final List<Change> result = MessageListModel.insert(list, text("m9", "ana"), false);

        assertEquals(changes(inserted(2)), result);
        assertEquals(Arrays.asList("p1", "m1", "m9"), ids(list));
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

        final List<Change> result = MessageListModel.insert(list, typing("p1", "bob"), false);

        assertEquals(Arrays.asList(null, "m1", "p1"), ids(list));
        assertEquals(changes(inserted(2)), result);
    }

    // ---- removePresence ----

    @Test
    public void lAuteurQuiPartPerdSaLigneDePresence() {
        final List<modelMessageGroup> list = list(text("m0", "bob"), typing("p1", "ana"));

        final List<Change> result = MessageListModel.removePresence(list, "ana");

        assertEquals(Collections.singletonList("m0"), ids(list));
        assertEquals(changes(removed(1)), result);
    }

    @Test
    public void unAuteurSansLigneDePresenceNeChangeRien() {
        final List<modelMessageGroup> list = list(text("m0", "ana"), typing("p1", "bob"));

        final List<Change> result = MessageListModel.removePresence(list, "ana");

        // ses vrais messages restent : seule la ligne « il écrit » s'efface
        assertEquals(Arrays.asList("m0", "p1"), ids(list));
        assertTrue(result.isEmpty());
    }

    @Test
    public void lAuteurQuiPartPerdToutesSesLignesDePresence() {
        // an account on two devices may have two lines (D9)
        final List<modelMessageGroup> list = list(typing("p1", "ana"), text("m1", "bob"), typing("p2", "ana"));

        final List<Change> result = MessageListModel.removePresence(list, "ana");

        assertEquals(Collections.singletonList("m1"), ids(list));
        assertEquals(changes(removed(2), removed(0)), result);
    }

    // ---- expireTyping (D8, owner 2026-11-24: one minute) ----

    @Test
    public void uneLigneSansNouvelleDepuisUneMinuteSEnVa() {
        final String id = "d8-expire-" + System.nanoTime();
        final List<modelMessageGroup> list = list(text("m1", "bob"));
        MessageListModel.insert(list, typing(id, "ana"), false, 1_000);

        assertTrue(MessageListModel.expireTyping(list, 1_000 + MessageListModel.TYPING_MAX_AGE_MS - 1).isEmpty());
        assertTrue(MessageListModel.hasTyping(list));

        final List<Change> result = MessageListModel.expireTyping(list, 1_000 + MessageListModel.TYPING_MAX_AGE_MS);
        assertEquals(changes(removed(1)), result);
        assertEquals(Collections.singletonList("m1"), ids(list));
    }

    @Test
    public void uneAnnonceRepeteeGardeLaLigne() {
        final String id = "d8-repeat-" + System.nanoTime();
        final List<modelMessageGroup> list = list();
        MessageListModel.insert(list, typing(id, "ana"), false, 1_000);
        MessageListModel.insert(list, typing(id, "ana"), false, 40_000);

        assertTrue(MessageListModel.expireTyping(list, 70_000).isEmpty());
        assertEquals(changes(removed(0)), MessageListModel.expireTyping(list, 100_000));
    }

    @Test
    public void uneLigneDontLAnnonceNAPasEteEntendueCompteDeMaintenant() {
        final String id = "d8-unheard-" + System.nanoTime();
        final List<modelMessageGroup> list = list(typing(id, "ana"));

        assertTrue(MessageListModel.expireTyping(list, 5_000).isEmpty());
        assertEquals(changes(removed(0)),
                MessageListModel.expireTyping(list, 5_000 + MessageListModel.TYPING_MAX_AGE_MS));
    }

    @Test
    public void lesVraisMessagesNExpirentPas() {
        final List<modelMessageGroup> list = list(text("m1", "ana"));

        assertTrue(MessageListModel.expireTyping(list, Long.MAX_VALUE / 2).isEmpty());
        assertFalse(MessageListModel.hasTyping(list));
    }
}

package com.project_t48.t8.adapter;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelRequestGroup;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Les listes d'un onglet : ce qui entre, ce qui reste dehors, et où chaque élément se trouve après
 * chaque mutation.
 */
public class GroupListModelTest {

    private static modelGroup group(String idGroup) {
        final modelGroup group = new modelGroup();
        group.setIdGroup(idGroup);
        return group;
    }

    private static modelRequestGroup request(String idGroup, String idUser) {
        final modelRequestGroup request = new modelRequestGroup();
        request.setIdGroup(idGroup);
        request.setIdUserRequest(idUser);
        return request;
    }

    @Test
    public void theSameIdOnTwoServersIsTwoRows() {
        final GroupListModel model = new GroupListModel();
        model.insertGroups(list(group("g1")), false);
        assertNotNull("a favourite's group of the same id is another group",
                model.insertGroups("https://b.exemple.org", list(group("g1")), false));
        assertNull("the same favourite's group again: nothing new",
                model.insertGroups("https://B.exemple.org:443/", list(group("g1")), false));
        assertEquals(2, model.groupCount());
        assertEquals(0, model.indexOfGroup("g1"));
        assertEquals(1, model.indexOfGroup("https://b.exemple.org", "g1"));

        // the main server's events touch only its own rows
        assertEquals(0, model.removeGroup("g1"));
        assertEquals(0, model.indexOfGroup("https://b.exemple.org", "g1"));
        assertEquals("https://b.exemple.org", model.groupRows().get(0).server);
        assertEquals(0, model.removeGroup("https://b.exemple.org", "g1"));
        assertEquals(0, model.groupCount());
    }

    private static List<modelGroup> list(modelGroup... groups) {
        return new ArrayList<>(Arrays.asList(groups));
    }

    // ---- groupes ----

    @Test
    public void lesGroupesNouveauxSontAjoutesALaFinDansLOrdreDuLot() {
        final GroupListModel model = new GroupListModel();
        model.insertGroups(list(group("a")), false);

        final GroupListModel.Range range = model.insertGroups(list(group("b"), group("c")), false);

        assertNotNull(range);
        assertEquals(1, range.start);
        assertEquals(2, range.count);
        assertEquals(3, model.groupCount());
        assertEquals("c", model.groupAt(2).getIdGroup());
    }

    @Test
    public void lesGroupesDuFluxPassentEnTeteQuandOnLeDemande() {
        final GroupListModel model = new GroupListModel();
        model.insertGroups(list(group("a")), false);

        final GroupListModel.Range range = model.insertGroups(list(group("b"), group("c")), true);

        assertEquals(0, range.start);
        assertEquals(2, range.count);
        assertEquals("b", model.groupAt(0).getIdGroup());
        assertEquals("a", model.groupAt(2).getIdGroup());
    }

    @Test
    public void unGroupeDejaPresentNEntrePasUneSecondeFois() {
        final GroupListModel model = new GroupListModel();
        final modelGroup first = group("a");
        model.insertGroups(list(first), false);

        // le flux réémet : même identifiant, autre objet
        assertNull(model.insertGroups(list(group("a")), false));

        assertEquals(1, model.groupCount());
        assertSame(first, model.groupAt(0));
    }

    @Test
    public void unLotQuiSeRepeteNEntreQuUneFois() {
        final GroupListModel model = new GroupListModel();

        final GroupListModel.Range range = model.insertGroups(list(group("a"), group("b"), group("a")), false);

        assertEquals(2, range.count);
        assertEquals(2, model.groupCount());
    }

    @Test
    public void unGroupeAbsentOuSansIdentifiantNEntrePas() {
        final GroupListModel model = new GroupListModel();
        final modelGroup anonymous = new modelGroup();
        anonymous.setIdGroup(null);

        assertNull(model.insertGroups(list(null, anonymous), false));
        assertEquals(0, model.groupCount());
    }

    @Test
    public void laPositionSuitLesInsertionsEnTete() {
        final GroupListModel model = new GroupListModel();
        model.insertGroups(list(group("a"), group("b")), false);
        assertEquals(1, model.indexOfGroup("b"));

        // la table remplie à la liaison restait à 1 : le groupe est maintenant en position 3
        model.insertGroups(list(group("x"), group("y")), true);

        assertEquals(3, model.indexOfGroup("b"));
        assertEquals(0, model.indexOfGroup("x"));
    }

    @Test
    public void laPositionSuitLesRetraits() {
        final GroupListModel model = new GroupListModel();
        model.insertGroups(list(group("a"), group("b"), group("c")), false);

        assertEquals(0, model.removeGroup("a"));

        assertEquals(-1, model.indexOfGroup("a"));
        assertEquals(0, model.indexOfGroup("b"));
        assertEquals(1, model.indexOfGroup("c"));
        assertEquals(2, model.groupCount());
    }

    @Test
    public void retirerUnGroupeInconnuNeChangeRien() {
        final GroupListModel model = new GroupListModel();
        model.insertGroups(list(group("a")), false);

        assertEquals(-1, model.removeGroup("z"));
        assertEquals(-1, model.removeGroup(null));
        assertEquals(1, model.groupCount());
    }

    @Test
    public void remplacerUnGroupeGardeSaPlace() {
        final GroupListModel model = new GroupListModel();
        model.insertGroups(list(group("a"), group("b")), false);
        final modelGroup newer = group("b");

        assertEquals(1, model.replaceGroup(newer));

        assertSame(newer, model.groupAt(1));
        assertEquals(1, model.indexOfGroup("b"));
        assertEquals(2, model.groupCount());
    }

    @Test
    public void remplacerUnGroupeAbsentNeFaitRien() {
        final GroupListModel model = new GroupListModel();
        model.insertGroups(list(group("a")), false);

        assertEquals(-1, model.replaceGroup(group("z")));
        assertEquals(1, model.groupCount());
    }

    @Test
    public void laPositionHorsDeLaListeNeDonneRien() {
        final GroupListModel model = new GroupListModel();
        model.insertGroups(list(group("a")), false);

        assertNull(model.groupAt(-1));
        assertNull(model.groupAt(1));
        assertEquals(-1, model.indexOfGroup(null));
    }

    @Test
    public void lesGroupesSignalesSontComptes() {
        final GroupListModel model = new GroupListModel();
        final modelGroup reported = group("a");
        reported.setReported(true);
        model.insertGroups(list(reported, group("b")), false);
        assertEquals(1, model.reportedCount());

        // le groupe est relu sans signalement : le compte suit le remplacement
        model.replaceGroup(group("a"));
        assertEquals(0, model.reportedCount());

        final modelGroup other = group("c");
        other.setReported(true);
        model.insertGroups(list(other), true);
        assertEquals(1, model.reportedCount());
        model.removeGroup("c");
        assertEquals(0, model.reportedCount());
    }

    @Test
    public void laCopieDesGroupesNeSuitPasLaListe() {
        final GroupListModel model = new GroupListModel();
        model.insertGroups(list(group("a")), false);

        final List<GroupListModel.Row> snapshot = model.groupRows();
        model.insertGroups(list(group("b")), false);

        assertEquals(1, snapshot.size());
        assertEquals(2, model.groupRows().size());
    }

    @Test
    public void lesLignesPubliesPortentLesGroupesDansLOrdreDeLaListe() {
        final GroupListModel model = new GroupListModel();
        final modelGroup a = group("a");
        final modelGroup b = group("b");
        model.insertGroups(list(a, b), false);

        final List<GroupListModel.Row> rows = model.groupRows();

        assertSame(a, rows.get(0).item);
        assertSame(b, rows.get(1).item);
    }

    // ---- révisions ----

    @Test
    public void uneLigneNeuveEstALaRevisionZero() {
        final GroupListModel model = new GroupListModel();
        model.insertGroups(list(group("a")), false);
        model.insertRequests(Collections.singletonList(request("g1", "u1")), false);

        assertEquals(0, model.groupRows().get(0).revision);
        assertEquals(0, model.requestRows().get(0).revision);
    }

    @Test
    public void toucherUnGroupePasseSaLigneALaRevisionSuivanteSansChangerSonObjet() {
        final GroupListModel model = new GroupListModel();
        final modelGroup a = group("a");
        model.insertGroups(list(a, group("b")), false);
        final GroupListModel.Row before = model.groupRows().get(0);

        assertEquals(0, model.touchGroup("a"));

        final GroupListModel.Row after = model.groupRows().get(0);
        assertSame(a, after.item);
        assertEquals(1, after.revision);
        assertFalse(before.equals(after));
        // les autres lignes ne bougent pas
        assertEquals(0, model.groupRows().get(1).revision);
    }

    @Test
    public void toucherUnGroupeAbsentNeChangeRien() {
        final GroupListModel model = new GroupListModel();
        model.insertGroups(list(group("a")), false);

        assertEquals(-1, model.touchGroup("z"));
        assertEquals(-1, model.touchGroup(null));
        assertEquals(0, model.groupRows().get(0).revision);
    }

    @Test
    public void remplacerUnGroupePasseSaLigneALaRevisionSuivanteMemeAvecLeMemeObjet() {
        final GroupListModel model = new GroupListModel();
        final modelGroup a = group("a");
        model.insertGroups(list(a), false);

        model.replaceGroup(a);

        assertEquals(1, model.groupRows().get(0).revision);
    }

    @Test
    public void remplacerUneDemandePasseSaLigneALaRevisionSuivante() {
        final GroupListModel model = new GroupListModel();
        model.insertRequests(Arrays.asList(request("g1", "u1"), request("g1", "u2")), false);

        model.replaceRequest(request("g1", "u2"));

        assertEquals(0, model.requestRows().get(0).revision);
        assertEquals(1, model.requestRows().get(1).revision);
    }

    @Test
    public void toucherToutPasseToutesLesLignesALaRevisionSuivante() {
        final GroupListModel model = new GroupListModel();
        model.insertGroups(list(group("a"), group("b")), false);
        model.insertRequests(Collections.singletonList(request("g1", "u1")), false);

        model.touchAll();

        assertEquals(1, model.groupRows().get(0).revision);
        assertEquals(1, model.groupRows().get(1).revision);
        assertEquals(1, model.requestRows().get(0).revision);
    }

    @Test
    public void deuxLignesSontEgalesQuandLObjetEtLaRevisionLeSont() {
        final modelGroup a = group("a");

        assertTrue(new GroupListModel.Row(a, 2).equals(new GroupListModel.Row(a, 2)));
        assertEquals(new GroupListModel.Row(a, 2).hashCode(), new GroupListModel.Row(a, 2).hashCode());
        assertFalse(new GroupListModel.Row(a, 2).equals(new GroupListModel.Row(a, 3)));
        // même identifiant, autre objet
        assertFalse(new GroupListModel.Row(a, 2).equals(new GroupListModel.Row(group("a"), 2)));
        assertFalse(new GroupListModel.Row(a, 0).equals(null));
        assertFalse(new GroupListModel.Row(a, 0).equals("a"));
    }

    @Test
    public void unLotDInsertionNeTouchePasLesRevisionsDesLignesPresentes() {
        final GroupListModel model = new GroupListModel();
        model.insertGroups(list(group("a")), false);
        model.touchGroup("a");

        model.insertGroups(list(group("b")), true);

        // « a » est maintenant en seconde position, à la révision qu'il avait
        assertEquals(1, model.groupRows().get(1).revision);
        assertEquals(0, model.groupRows().get(0).revision);
    }

    // ---- demandes ----

    @Test
    public void uneDemandeSeReconnaitAuGroupeEtAuDemandeur() {
        final GroupListModel model = new GroupListModel();
        model.insertRequests(Arrays.asList(request("g1", "u1"), request("g1", "u2")), false);

        // un autre objet pour la même demande : relue des préférences
        assertEquals(1, model.indexOfRequest(request("g1", "u2")));
        assertEquals(-1, model.indexOfRequest(request("g2", "u2")));
    }

    @Test
    public void deuxDemandesDeUnMemeGroupeParDeuxUtilisateursSontGardees() {
        final GroupListModel model = new GroupListModel();

        final GroupListModel.Range range = model.insertRequests(
                Arrays.asList(request("g1", "u1"), request("g1", "u2")), false);

        assertEquals(2, range.count);
        assertEquals(2, model.requestCount());
    }

    @Test
    public void uneDemandeDejaPresenteOuRepeteeNEntreQuUneFois() {
        final GroupListModel model = new GroupListModel();
        model.insertRequests(Collections.singletonList(request("g1", "u1")), false);

        final GroupListModel.Range range = model.insertRequests(
                Arrays.asList(request("g1", "u1"), request("g1", "u3"), request("g1", "u3")), false);

        assertEquals(1, range.start);
        assertEquals(1, range.count);
        assertEquals(2, model.requestCount());
    }

    @Test
    public void uneDemandeAbsenteNEntrePasEtRienDeNouveauNeDonnePasDePlage() {
        final GroupListModel model = new GroupListModel();
        model.insertRequests(Collections.singletonList(request("g1", "u1")), false);

        assertNull(model.insertRequests(Arrays.asList(null, request("g1", "u1")), false));
        assertEquals(1, model.requestCount());
    }

    @Test
    public void lesDemandesDuFluxPassentEnTete() {
        final GroupListModel model = new GroupListModel();
        model.insertRequests(Collections.singletonList(request("g1", "u1")), false);

        final GroupListModel.Range range = model.insertRequests(Collections.singletonList(request("g1", "u2")), true);

        assertEquals(0, range.start);
        assertEquals(0, model.indexOfRequest(request("g1", "u2")));
        assertEquals(1, model.indexOfRequest(request("g1", "u1")));
    }

    @Test
    public void remplacerUneDemandeGardeSaPlace() {
        final GroupListModel model = new GroupListModel();
        model.insertRequests(Arrays.asList(request("g1", "u1"), request("g1", "u2")), false);
        final modelRequestGroup answered = request("g1", "u2");

        assertEquals(1, model.replaceRequest(answered));

        assertSame(answered, model.requestAt(1));
        assertEquals(-1, model.replaceRequest(request("g9", "u9")));
    }

    @Test
    public void deuxDemandesSontLesMemesQuandLeGroupeEtLeDemandeurLeSont() {
        assertTrue(GroupListModel.sameRequest(request("g1", "u1"), request("g1", "u1")));
        assertFalse(GroupListModel.sameRequest(request("g1", "u1"), request("g1", "u2")));
        assertFalse(GroupListModel.sameRequest(request("g1", "u1"), request("g2", "u1")));
        // un identifiant absent vaut un identifiant vide
        assertTrue(GroupListModel.sameRequest(request(null, "u1"), request("", "u1")));
    }

    @Test
    public void lesDemandesDUnGroupeSupprimeSortentToutesEtLesAutresRestentPositionnees() {
        final GroupListModel model = new GroupListModel();
        model.insertRequests(Arrays.asList(request("g1", "u1"), request("g2", "u1"), request("g1", "u2"),
                request("g3", "u3")), false);

        assertEquals(2, model.removeRequestsOfGroup("g1"));

        assertEquals(2, model.requestCount());
        assertEquals("g2", model.requestAt(0).getIdGroup());
        assertEquals("g3", model.requestAt(1).getIdGroup());
        // la table des positions suit : la demande de g3 se retrouve, celles de g1 non
        assertEquals(1, model.indexOfRequest(request("g3", "u3")));
        assertEquals(-1, model.indexOfRequest(request("g1", "u1")));
    }

    @Test
    public void celuiQuiNAPasDeDemandeDeCeGroupeNeChangeRien() {
        final GroupListModel model = new GroupListModel();
        model.insertRequests(Collections.singletonList(request("g1", "u1")), false);

        assertEquals(0, model.removeRequestsOfGroup("g9"));
        assertEquals(0, model.removeRequestsOfGroup(null));
        assertEquals(1, model.requestCount());
    }

    @Test
    public void laPositionHorsDeLaListeDesDemandesNeDonneRien() {
        final GroupListModel model = new GroupListModel();

        assertNull(model.requestAt(0));
        assertNull(model.requestAt(-1));
    }
}

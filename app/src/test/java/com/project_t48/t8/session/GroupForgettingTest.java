package com.project_t48.t8.session;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelKeyGroupUser;
import com.projectt48.T6.model.modelRequestGroup;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Ce que l'application oublie d'un groupe supprimé : la même règle pour les listes de groupes, les demandes
 * et les clés. « Rien à écrire » ({@code null}) quand la liste ne contenait pas le groupe, pour que seules
 * les listes touchées soient réécrites.
 */
public class GroupForgettingTest {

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

    private static modelKeyGroupUser key(String idGroup) {
        final modelKeyGroupUser key = new modelKeyGroupUser();
        key.setIdGroup(idGroup);
        return key;
    }

    private static List<String> groupIds(List<modelGroup> groups) {
        final List<String> ids = new ArrayList<>();
        for (modelGroup group : groups) ids.add(group.getIdGroup());
        return ids;
    }

    @Test
    public void leGroupeSupprimeSortDeLaListeEtLesAutresRestentDansLOrdre() {
        final List<modelGroup> groups = Arrays.asList(group("a"), group("b"), group("c"));

        final ArrayList<modelGroup> kept = GroupForgetting.withoutGroup(groups, "b");

        assertNotNull(kept);
        assertEquals(Arrays.asList("a", "c"), groupIds(kept));
        assertEquals("la liste reçue n'est pas modifiée", 3, groups.size());
    }

    @Test
    public void uneListeQuiNeContenaitPasLeGroupeNAPasDeReecriture() {
        final List<modelGroup> groups = Arrays.asList(group("a"), group("b"));

        assertNull(GroupForgetting.withoutGroup(groups, "z"));
        assertNull(GroupForgetting.withoutGroup(groups, null));
        assertNull(GroupForgetting.withoutGroup(null, "a"));
        assertNull(GroupForgetting.withoutGroup(new ArrayList<>(), "a"));
    }

    @Test
    public void uneEntreeSansIdentifiantOuNulleNeFaitPasPlanter() {
        final List<modelGroup> groups = Arrays.asList(null, group(null), group("a"));

        final ArrayList<modelGroup> kept = GroupForgetting.withoutGroup(groups, "a");

        assertNotNull(kept);
        assertEquals(2, kept.size());
    }

    @Test
    public void lesDemandesDuGroupeSupprimeSortentQuelQueSoitLeDemandeur() {
        final List<modelRequestGroup> requests = Arrays.asList(request("g1", "u1"), request("g2", "u1"),
                request("g1", "u2"));

        final ArrayList<modelRequestGroup> kept = GroupForgetting.withoutRequests(requests, "g1");

        assertNotNull(kept);
        assertEquals(1, kept.size());
        assertEquals("g2", kept.get(0).getIdGroup());
        assertNull(GroupForgetting.withoutRequests(requests, "g9"));
    }

    @Test
    public void laCleDuGroupeSupprimeEstEffaceeEtCellesDesAutresRestent() {
        final List<modelKeyGroupUser> keys = Arrays.asList(key("g1"), key("g2"));

        final ArrayList<modelKeyGroupUser> kept = GroupForgetting.withoutKey(keys, "g1");

        assertNotNull(kept);
        assertEquals(1, kept.size());
        assertEquals("g2", kept.get(0).getIdGroup());
        assertNull(GroupForgetting.withoutKey(keys, "g9"));
    }
}

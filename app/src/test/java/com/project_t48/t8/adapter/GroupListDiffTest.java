package com.project_t48.t8.adapter;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelRequestGroup;

import org.junit.Test;

/**
 * Ce que la comparaison de deux publications de la liste des groupes tient pour « la même ligne » et pour
 * « la même ligne, inchangée ».
 */
public class GroupListDiffTest {

    private final GroupListDiff diff = new GroupListDiff();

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
    public void deuxObjetsDeMemeIdentifiantSontLaMemeLigne() {
        assertTrue(diff.areItemsTheSame(group("a"), group("a")));
        assertFalse(diff.areItemsTheSame(group("a"), group("b")));
    }

    @Test
    public void deuxDemandesDuMemeGroupeEtDuMemeDemandeurSontLaMemeLigne() {
        assertTrue(diff.areItemsTheSame(request("g1", "u1"), request("g1", "u1")));
        assertFalse(diff.areItemsTheSame(request("g1", "u1"), request("g1", "u2")));
        assertFalse(diff.areItemsTheSame(request("g1", "u1"), request("g2", "u1")));
    }

    @Test
    public void unGroupeEtUneDemandeNeSontJamaisLaMemeLigne() {
        assertFalse(diff.areItemsTheSame(group("g1"), request("g1", "u1")));
        assertFalse(diff.areItemsTheSame(request("g1", "u1"), group("g1")));
    }

    @Test
    public void lObjetResteLeMemeSonContenuEstTenuPourInchange() {
        final modelGroup group = group("a");
        assertTrue(diff.areContentsTheSame(group, group));
    }

    @Test
    public void unGroupeRelusDuServeurEstRedessine() {
        // même identifiant, autre objet : le contenu a pu changer
        assertFalse(diff.areContentsTheSame(group("a"), group("a")));
    }
}

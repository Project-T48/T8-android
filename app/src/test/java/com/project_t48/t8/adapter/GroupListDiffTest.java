package com.project_t48.t8.adapter;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelRequestGroup;

import org.junit.Test;

import java.util.Collections;
import com.projectt48.T7.chat.GroupRows;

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

    /** A row as T7 makes it: a group or a request filed in its own list, at revision 0. */
    private static GroupRows.Row row(Object item) {
        final GroupRows rows = GroupRows.create();
        if (item instanceof modelGroup group) {
            rows.insertGroups(Collections.singletonList(group), false);
            return rows.groupRows().get(0);
        }
        rows.insertRequests(Collections.singletonList((modelRequestGroup) item), false);
        return rows.requestRows().get(0);
    }

    @Test
    public void deuxObjetsDeMemeIdentifiantSontLaMemeLigne() {
        assertTrue(diff.areItemsTheSame(row(group("a")), row(group("a"))));
        assertFalse(diff.areItemsTheSame(row(group("a")), row(group("b"))));
    }

    @Test
    public void deuxDemandesDuMemeGroupeEtDuMemeDemandeurSontLaMemeLigne() {
        assertTrue(diff.areItemsTheSame(row(request("g1", "u1")), row(request("g1", "u1"))));
        assertFalse(diff.areItemsTheSame(row(request("g1", "u1")), row(request("g1", "u2"))));
        assertFalse(diff.areItemsTheSame(row(request("g1", "u1")), row(request("g2", "u1"))));
    }

    @Test
    public void unGroupeEtUneDemandeNeSontJamaisLaMemeLigne() {
        assertFalse(diff.areItemsTheSame(row(group("g1")), row(request("g1", "u1"))));
        assertFalse(diff.areItemsTheSame(row(request("g1", "u1")), row(group("g1"))));
    }

    @Test
    public void lObjetResteLeMemeALaMemeRevisionSonContenuEstTenuPourInchange() {
        final GroupRows model = GroupRows.create();
        model.insertGroups(Collections.singletonList(group("a")), false);
        for (int i = 0; i < 3; i++) model.touchGroup("a");
        assertTrue(diff.areContentsTheSame(model.groupRows().get(0), model.groupRows().get(0)));
    }

    @Test
    public void unGroupeRelusDuServeurEstRedessine() {
        // même identifiant, autre objet : le contenu a pu changer
        assertFalse(diff.areContentsTheSame(row(group("a")), row(group("a"))));
    }

    @Test
    public void unGroupeMarqueSurPlaceEstRedessineGraceALaRevision() {
        // le flux change le groupe sur l'objet même de la liste : seul le numéro de révision le dit
        final GroupRows model = GroupRows.create();
        model.insertGroups(Collections.singletonList(group("a")), false);
        final GroupRows.Row before = model.groupRows().get(0);

        model.touchGroup("a");

        final GroupRows.Row after = model.groupRows().get(0);
        assertTrue(diff.areItemsTheSame(before, after));
        assertFalse(diff.areContentsTheSame(before, after));
    }

    @Test
    public void unVoisinInsereNeRedessinePasLesLignesQuiNeBougentPas() {
        final GroupRows model = GroupRows.create();
        model.insertGroups(Collections.singletonList(group("a")), false);
        final GroupRows.Row before = model.groupRows().get(0);

        model.insertGroups(Collections.singletonList(group("b")), true);

        final GroupRows.Row after = model.groupRows().get(1);
        assertTrue(diff.areItemsTheSame(before, after));
        assertTrue(diff.areContentsTheSame(before, after));
    }
}

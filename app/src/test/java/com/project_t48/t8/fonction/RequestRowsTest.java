package com.project_t48.t8.fonction;

import static org.junit.Assert.assertEquals;

import com.projectt48.T6.enums.enumRefActionGroupSuivi;
import com.projectt48.T6.model.modelRequestGroup;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

/** Bug of 2026-12-06: following a group wrote the « suivi » rows over every other kept request. */
public class RequestRowsTest {

    private static modelRequestGroup row(String idGroup, enumRefActionGroupSuivi action) {
        final modelRequestGroup row = new modelRequestGroup();
        row.setIdGroup(idGroup);
        row.setRefActionGroupSuivi(action);
        return row;
    }

    @Test
    public void suivreGardeLesDemandesEtNeDoublePas() {
        final List<modelRequestGroup> kept = List.of(row("a", enumRefActionGroupSuivi.request),
                row("b", enumRefActionGroupSuivi.banned), row("c", enumRefActionGroupSuivi.suivi));
        final ArrayList<modelRequestGroup> after = RequestRows.withJoin(kept, row("c", enumRefActionGroupSuivi.suivi));
        assertEquals(3, after.size());
        assertEquals(enumRefActionGroupSuivi.request, after.get(0).getRefActionGroupSuivi());
        assertEquals(enumRefActionGroupSuivi.banned, after.get(1).getRefActionGroupSuivi());
        assertEquals(4, RequestRows.withJoin(after, row("d", enumRefActionGroupSuivi.suivi)).size());
    }

    @Test
    public void uneActionNeChangeQueLeSuiviDeSonGroupe() {
        final List<modelRequestGroup> kept = List.of(row("a", enumRefActionGroupSuivi.request),
                row("p", enumRefActionGroupSuivi.suivi), row("q", enumRefActionGroupSuivi.suivi));
        final ArrayList<modelRequestGroup> after = RequestRows.withAction(kept, "p", enumRefActionGroupSuivi.delete);
        assertEquals(3, after.size());
        assertEquals(enumRefActionGroupSuivi.request, after.get(0).getRefActionGroupSuivi());
        assertEquals(enumRefActionGroupSuivi.delete, after.get(1).getRefActionGroupSuivi());
        assertEquals(enumRefActionGroupSuivi.suivi, after.get(2).getRefActionGroupSuivi());
    }
}

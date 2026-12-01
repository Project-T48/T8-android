package com.project_t48.t8.bubble;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.projectt48.T6.enums.enumRefActionGroupSuivi;

import org.junit.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The followed groups HiF did not connect (bug of 2026-12-01, HiF BUGS-2026-12-01.md §2: « le système de bubble
 * n'affiche qu'un seul groupe »): each refusal is told once, in the order of the answer.
 */
public class GroupRefusalsTest {

    private static Map<String, enumRefActionGroupSuivi> answer(Object... pairs) {
        final Map<String, enumRefActionGroupSuivi> statuses = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) statuses.put((String) pairs[i], (enumRefActionGroupSuivi) pairs[i + 1]);
        return statuses;
    }

    @Test
    public void seulSuiviConnecteLeGroupe() {
        assertFalse(GroupRefusals.refused(enumRefActionGroupSuivi.suivi));
        assertFalse(GroupRefusals.refused(null));
        for (enumRefActionGroupSuivi status : enumRefActionGroupSuivi.values()) {
            if (status != enumRefActionGroupSuivi.suivi) assertTrue(status.name(), GroupRefusals.refused(status));
        }
    }

    @Test
    public void chaqueRefusDUneReponseEstDitDansSonOrdre() {
        final GroupRefusals refusals = new GroupRefusals();
        final List<String> fresh = refusals.fresh(answer("public", enumRefActionGroupSuivi.suivi,
                "prive", enumRefActionGroupSuivi.tooManyUser, "protege", enumRefActionGroupSuivi.lawnLevel));
        assertEquals(List.of("prive", "protege"), fresh);
    }

    @Test
    public void unRefusDejaDitNeSeRepetePasAChaqueReconnexion() {
        final GroupRefusals refusals = new GroupRefusals();
        refusals.fresh(answer("prive", enumRefActionGroupSuivi.tooManyUser));
        assertTrue(refusals.fresh(answer("prive", enumRefActionGroupSuivi.tooManyUser)).isEmpty());
    }

    @Test
    public void unAutreEtatOuUnRefusApresUneConnexionSeRedit() {
        final GroupRefusals refusals = new GroupRefusals();
        refusals.fresh(answer("prive", enumRefActionGroupSuivi.request));
        assertEquals("la demande est devenue un bannissement", List.of("prive"),
                refusals.fresh(answer("prive", enumRefActionGroupSuivi.banned)));
        refusals.fresh(answer("prive", enumRefActionGroupSuivi.suivi));
        assertEquals("connecté entre-temps, le refus suivant se redit", List.of("prive"),
                refusals.fresh(answer("prive", enumRefActionGroupSuivi.banned)));
    }

    @Test
    public void unEtatAbsentEstIgnore() {
        final GroupRefusals refusals = new GroupRefusals();
        final Map<String, enumRefActionGroupSuivi> statuses = new LinkedHashMap<>();
        statuses.put("a", null);
        statuses.put(null, enumRefActionGroupSuivi.banned);
        assertTrue(refusals.fresh(statuses).isEmpty());
    }
}

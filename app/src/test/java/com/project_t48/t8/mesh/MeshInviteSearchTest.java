package com.project_t48.t8.mesh;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import com.project_t48.t8.mesh.MeshInviteSearch.person;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

/** Owner, 2026-12-08: the sheet « Inviter » with 60 known people and more — a search, a list that scrolls. */
public class MeshInviteSearchTest {

    private static final String CLEO = "hif13nda6qski55fnzxc42r2oa2gfsf2jzezovisbhcsc2365qxsvwtq";
    private static final String ALEX = "hif1jjo6m7lrswgczyi6u5d2txvr3kfwskdgzlx73pobztsmy2legvsa";
    private static final String BIG = "hif1ahidovkbwq4ft5o44i7vtbg3uwx2wukvzqnbtgskszx3o2r3htda";

    private static final List<person> PEOPLE = List.of(
            new person(CLEO, "Cleo · hif13nda6q…"),
            new person(ALEX, "Alex De Jong · hif1jjo6m7…"),
            new person("hif1zzz", "Éloïse · hif1zzz"),
            new person("hif1yyy", "Marc-Alexandre · hif1yyy"));

    private static List<String> ids(List<person> people) {
        final List<String> out = new ArrayList<>();
        for (person p : people) out.add(p.id());
        return out;
    }

    @Test
    public void nothingTypedListsEveryoneInTheOrderOfTheirNames() {
        assertEquals(List.of(ALEX, CLEO, "hif1zzz", "hif1yyy"), ids(MeshInviteSearch.filter(PEOPLE, "")));
        assertEquals(4, MeshInviteSearch.filter(PEOPLE, null).size());
    }

    @Test
    public void theNamesThatStartWithItComeFirstThenThoseThatContainIt() {
        assertEquals(List.of(ALEX, "hif1yyy"), ids(MeshInviteSearch.filter(PEOPLE, "alex")));
        assertEquals("accents and case do not count", List.of("hif1zzz"), ids(MeshInviteSearch.filter(PEOPLE, " ELO")));
    }

    @Test
    public void theStartOfAnIdentifierFindsItsPerson() {
        assertEquals(List.of(ALEX), ids(MeshInviteSearch.filter(PEOPLE, "hif1jjo")));
        assertEquals(List.of(), ids(MeshInviteSearch.filter(PEOPLE, "personne")));
    }

    @Test
    public void aWholeUnknownIdentifierIsOfferedAsItIs() {
        assertEquals(BIG, MeshInviteSearch.unknownIdentifier(" " + BIG.toUpperCase() + " ", PEOPLE, List.of(), List.of()));
        assertNull("already in the list", MeshInviteSearch.unknownIdentifier(CLEO, PEOPLE, List.of(), List.of()));
        assertNull("a member", MeshInviteSearch.unknownIdentifier(BIG, PEOPLE, List.of(BIG), List.of()));
        assertNull("the phone's own", MeshInviteSearch.unknownIdentifier(BIG, PEOPLE, List.of(), List.of(BIG)));
        assertNull("only a start", MeshInviteSearch.unknownIdentifier("hif1ahidov", PEOPLE, List.of(), List.of()));
        assertNull(MeshInviteSearch.unknownIdentifier("Cleo", PEOPLE, List.of(), List.of()));
    }
}

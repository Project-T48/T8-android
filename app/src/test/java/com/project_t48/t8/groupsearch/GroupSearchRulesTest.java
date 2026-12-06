package com.project_t48.t8.groupsearch;

import com.project_t48.t8.R;
import com.projectt48.T6.enums.enumTypeGroup;
import com.projectt48.T6.model.modelGroup;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** The group search screen's decisions (HiF APRES-TESTS.md §8). */
public class GroupSearchRulesTest {

    private static com.projectt48.T6.model.modelRequestGroup tie(String idGroup, String idUser,
                                                                 com.projectt48.T6.enums.enumRefActionGroupSuivi status) {
        final com.projectt48.T6.model.modelRequestGroup tie = new com.projectt48.T6.model.modelRequestGroup();
        tie.setIdGroup(idGroup);
        tie.setIdUserRequest(idUser);
        tie.setRefActionGroupSuivi(status);
        return tie;
    }

    private static com.projectt48.T6.model.modelCity city(String name, String country, int groups) {
        final com.projectt48.T6.model.modelCity city = new com.projectt48.T6.model.modelCity();
        city.setCity(name);
        city.setCountry(country);
        city.setGroups(groups);
        return city;
    }

    @org.junit.Test
    public void onlyTheAccountsOwnTiesSayFollowedOrKnown() {
        final GroupSearchRules.Found found = GroupSearchRules.found(java.util.Arrays.asList(null, new com.projectt48.T6.model.modelGroup()),
                "me", java.util.Arrays.asList(
                        tie("g1", "me", com.projectt48.T6.enums.enumRefActionGroupSuivi.suivi),
                        tie("g2", "me", com.projectt48.T6.enums.enumRefActionGroupSuivi.request),
                        // another account's request to one of my groups is not my tie to it
                        tie("g3", "other", com.projectt48.T6.enums.enumRefActionGroupSuivi.suivi),
                        tie(null, "me", com.projectt48.T6.enums.enumRefActionGroupSuivi.suivi),
                        null));
        org.junit.Assert.assertEquals(1, found.groups().size());
        org.junit.Assert.assertEquals(java.util.Set.of("g1"), found.followed());
        org.junit.Assert.assertEquals(java.util.Set.of("g1", "g2"), found.known());

        final GroupSearchRules.Found unread = GroupSearchRules.found(null, "me", null);
        org.junit.Assert.assertTrue(unread.groups().isEmpty() && unread.followed().isEmpty() && unread.known().isEmpty());
    }

    @org.junit.Test
    public void theCitiesOfEveryServerAreOneLineEach() {
        final java.util.List<com.projectt48.T6.model.modelCity> merged = GroupSearchRules.mergeCities(java.util.Arrays.asList(
                java.util.List.of(city("Lyon", "FR", 2), city("Paris", "FR", 1)),
                null,
                java.util.Arrays.asList(city("paris ", "fr", 4), city(" ", "FR", 9), null, city("Lyon", "BE", 1))));
        org.junit.Assert.assertEquals(java.util.List.of("Paris/FR/5", "Lyon/FR/2", "Lyon/BE/1"),
                merged.stream().map(c -> c.getCity() + "/" + c.getCountry() + "/" + c.getGroups()).toList());
    }

    @Test
    public void aQueryLeavesStrippedBetweenTwoAndAHundredCharacters() {
        assertEquals("paris", GroupSearchRules.queryOf("  paris "));
        assertNull(GroupSearchRules.queryOf(" p "));
        assertNull(GroupSearchRules.queryOf(null));
        assertNull(GroupSearchRules.queryOf("x".repeat(101)));
        assertEquals(R.string.group_search_too_short, GroupSearchRules.problemOf(" p "));
        assertEquals(R.string.group_search_too_long, GroupSearchRules.problemOf("x".repeat(101)));
        assertEquals(0, GroupSearchRules.problemOf("pa"));
    }

    @Test
    public void aFoundGroupOffersWhatItsStateAllows() {
        assertEquals(GroupSearchRules.Action.OPEN, GroupSearchRules.actionOf(enumTypeGroup.Private, true, true));
        assertEquals(GroupSearchRules.Action.OPEN, GroupSearchRules.actionOf(enumTypeGroup.Public, true, true));
        assertEquals(GroupSearchRules.Action.REQUEST, GroupSearchRules.actionOf(enumTypeGroup.Private, false, false));
        assertEquals(GroupSearchRules.Action.PENDING, GroupSearchRules.actionOf(enumTypeGroup.Private, false, true));
        assertEquals(GroupSearchRules.Action.SHEET, GroupSearchRules.actionOf(enumTypeGroup.Protected, false, true));
        assertEquals(GroupSearchRules.Action.SHEET, GroupSearchRules.actionOf(null, false, false));
    }

    @Test
    public void tagsAndCreatorsAreReadOnce() {
        assertEquals("#walks  #plants", GroupSearchRules.tagsLine(Arrays.asList(" walks", "", null, "plants")));
        assertEquals("", GroupSearchRules.tagsLine(null));
        // the chips of a result (part 4 of the v2 interface): the same words, one per chip
        assertEquals(Arrays.asList("#walks", "#plants"), GroupSearchRules.tagWords(Arrays.asList(" walks", "", null, "plants")));
        assertTrue(GroupSearchRules.tagWords(null).isEmpty());

        final List<modelGroup> groups = new ArrayList<>();
        for (String creator : new String[]{"ana", "ben", "ana", ""}) {
            final modelGroup group = new modelGroup();
            group.setIdUser(creator);
            groups.add(group);
        }
        assertEquals(List.of("ana", "ben"), List.copyOf(GroupSearchRules.creatorsOf(groups)));
        assertEquals(Set.of(), GroupSearchRules.creatorsOf(List.of()));
    }

    @Test
    public void eachTypeHasItsLabel() {
        assertEquals(R.string.group_search_type_private, GroupSearchRules.typeLabel(enumTypeGroup.Private));
        assertEquals(R.string.group_search_type_protected, GroupSearchRules.typeLabel(enumTypeGroup.Protected));
        assertEquals(R.string.group_search_type_public, GroupSearchRules.typeLabel(enumTypeGroup.Public));
    }

    /** With a city (HiF CARTE.md §3.2), moved from CityRulesTest when the rules of the city went to T7. */
    @Test
    public void withACityTheQueryIsOptionalButOneTypedMustFit() {
        assertEquals(0, GroupSearchRules.problemOf("", true));
        assertEquals(0, GroupSearchRules.problemOf(null, true));
        assertEquals(R.string.group_search_too_short, GroupSearchRules.problemOf("a", true));
        assertEquals(R.string.group_search_too_short, GroupSearchRules.problemOf("", false));
        assertEquals(0, GroupSearchRules.problemOf("vélo", true));
    }
}

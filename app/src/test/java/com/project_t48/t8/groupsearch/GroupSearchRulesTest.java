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

/** The group search screen's decisions (HiF APRES-TESTS.md §8). */
public class GroupSearchRulesTest {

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
}

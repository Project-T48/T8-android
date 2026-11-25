package com.project_t48.t8.adapter;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.projectt48.T6.enums.enumTypeGroup;
import com.projectt48.T6.model.modelGroup;

import org.junit.Test;

/** Defect D18 of the tests of 2026-11-25: the creator of a private group deletes it, he does not leave it. */
public class GroupRowRulesTest {

    private static modelGroup group(enumTypeGroup type, String creator) {
        final modelGroup group = new modelGroup();
        group.setIdGroup("g1");
        group.setTypeGroup(type);
        group.setIdUser(creator);
        return group;
    }

    @Test
    public void theCreatorOfAPrivateGroupIsOfferedTheDeletion() {
        assertTrue(GroupRowRules.creatorOfPrivate(group(enumTypeGroup.Private, "cleo"), "cleo"));
    }

    @Test
    public void aMemberOrAnotherTypeKeepsLeaving() {
        assertFalse(GroupRowRules.creatorOfPrivate(group(enumTypeGroup.Private, "cleo"), "ben"));
        assertFalse(GroupRowRules.creatorOfPrivate(group(enumTypeGroup.Public, "cleo"), "cleo"));
        assertFalse(GroupRowRules.creatorOfPrivate(group(enumTypeGroup.Protected, "cleo"), "cleo"));
        assertFalse(GroupRowRules.creatorOfPrivate(group(enumTypeGroup.Private, "cleo"), null));
        assertFalse(GroupRowRules.creatorOfPrivate(group(enumTypeGroup.Private, "cleo"), ""));
        assertFalse(GroupRowRules.creatorOfPrivate(null, "cleo"));
    }
}

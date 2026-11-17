package com.project_t48.t8.instances;

import com.projectt48.T6.enums.enumRefActionGroupSuivi;
import com.projectt48.T6.enums.enumTypeGroup;
import com.projectt48.T6.model.modelExtraGroupUser;
import com.projectt48.T6.model.modelGroup;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;

/** What a favourite gives the group tabs: its followed groups, and its most followed ones by type. */
public class FavouriteGroupsTest {

    private static modelGroup group(String idGroup, enumTypeGroup type, String idUser, enumRefActionGroupSuivi status) {
        final modelGroup group = new modelGroup();
        group.setIdGroup(idGroup);
        group.setTypeGroup(type);
        if (status != null) {
            final modelExtraGroupUser info = new modelExtraGroupUser();
            info.setUserAndStatus(idUser, status);
            group.setInfoUser(info);
        }
        return group;
    }

    private static List<String> ids(List<modelGroup> groups) {
        return groups.stream().map(modelGroup::getIdGroup).toList();
    }

    @Test
    public void followedAndMostFollowedAreSortedAsTheMainServers() {
        final List<modelGroup> followed = Arrays.asList(
                group("f1", enumTypeGroup.Public, "u-b", enumRefActionGroupSuivi.suivi),
                group("f2", enumTypeGroup.Private, "u-b", enumRefActionGroupSuivi.request),
                group("f3", enumTypeGroup.Protected, "u-b", null),
                null);
        final List<modelGroup> most = Arrays.asList(
                group("p1", enumTypeGroup.Public, "u-b", null),
                group("p2", null, "u-b", null),
                group("r1", enumTypeGroup.Protected, "u-b", null),
                group("s1", enumTypeGroup.Private, "u-b", null),
                group(null, enumTypeGroup.Public, "u-b", null));

        final FavouriteGroups.Lists lists = FavouriteGroups.split("https://B.exemple.org:443/", "u-b", followed, most);

        assertEquals("https://b.exemple.org", lists.server());
        assertEquals("a request is not a group followed", List.of("f1", "f3"), ids(lists.followed()));
        assertEquals(List.of("p1", "p2"), ids(lists.publics()));
        assertEquals(List.of("r1"), ids(lists.protecteds()));
        assertEquals(List.of("s1"), ids(lists.privates()));
    }

    @Test
    public void nothingReadGivesEmptyLists() {
        final FavouriteGroups.Lists lists = FavouriteGroups.split("https://b.exemple.org", "u-b", null, null);
        assertEquals(0, lists.followed().size() + lists.publics().size() + lists.protecteds().size()
                + lists.privates().size());
    }
}

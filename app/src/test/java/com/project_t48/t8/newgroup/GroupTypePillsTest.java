package com.project_t48.t8.newgroup;

import static org.junit.Assert.assertEquals;

import com.projectt48.T6.enums.enumTypeGroup;

import org.junit.Test;

import java.util.List;

/**
 * The group types offered at a creation, in the order of the pills (public, protected, private).
 */
public class GroupTypePillsTest {

    @Test
    public void everyTypeOfTheServerIsOfferedInTheOrderOfTheLabels() {
        assertEquals(List.of(enumTypeGroup.Public, enumTypeGroup.Protected, enumTypeGroup.Private),
                GroupTypePills.offered(true));
        assertEquals(enumTypeGroup.values().length, GroupTypePills.offered(true).size());
    }

    @Test
    public void noProtectedGroupInTheThirteenthCircle() {
        assertEquals(List.of(enumTypeGroup.Public, enumTypeGroup.Private), GroupTypePills.offered(false));
    }
}

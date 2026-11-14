package com.project_t48.t8.groupsearch;

import com.projectt48.T6.enums.enumTypeGroup;
import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelGroupAround;

import org.junit.Test;

import java.util.Locale;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** « Autour de moi »'s decisions (HiF APRES-TESTS.md §1). */
public class AroundRulesTest {

    @Test
    public void aDistanceHasOneDecimalUnderTenKilometres() {
        final Locale before = Locale.getDefault();
        Locale.setDefault(Locale.FRANCE);
        try {
            assertEquals("0,4", AroundRules.distance(0.42));
            assertEquals("9,9", AroundRules.distance(9.94));
            assertEquals("12", AroundRules.distance(12.4));
            assertEquals("0", AroundRules.distance(0));
        } finally {
            Locale.setDefault(before);
        }
    }

    @Test
    public void aGroupAroundOpensTheSheetOfTheSameGroup() {
        final modelGroupAround around = new modelGroupAround();
        around.setIdGroup("g1");
        around.setIdUser("ana");
        around.setTypeGroup(enumTypeGroup.Protected);
        around.setName("Paris");
        around.setDescriptif("d");
        around.setReported(true);
        around.setDate(5L);

        final modelGroup group = AroundRules.asGroup(around);
        assertEquals("g1", group.getIdGroup());
        assertEquals("ana", group.getIdUser());
        assertEquals(enumTypeGroup.Protected, group.getTypeGroup());
        assertEquals("Paris", group.getName());
        assertTrue(group.isReported());
    }
}

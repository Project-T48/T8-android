package com.project_t48.t8.newgroup;

import static org.junit.Assert.assertEquals;

import com.projectt48.T6.enums.enumTypeGroup;

import org.junit.Test;

/**
 * The position chosen in the list designates the group's type, in the order of the labels (public, protected,
 * private).
 */
public class GroupTypePillsTest {

    @Test
    public void lesPositionsSuiventLOrdreDesLibelles() {
        assertEquals(enumTypeGroup.Public, GroupTypePills.typeAt(0));
        assertEquals(enumTypeGroup.Protected, GroupTypePills.typeAt(1));
        assertEquals(enumTypeGroup.Private, GroupTypePills.typeAt(2));
    }

    @Test
    public void horsDeLaListeLeGroupeEstPublic() {
        assertEquals(enumTypeGroup.Public, GroupTypePills.typeAt(-1));
        assertEquals(enumTypeGroup.Public, GroupTypePills.typeAt(GroupTypePills.count()));
    }

    @Test
    public void chaqueTypeDuServeurAUnePlaceDansLaListe() {
        assertEquals(enumTypeGroup.values().length, GroupTypePills.count());
    }
}

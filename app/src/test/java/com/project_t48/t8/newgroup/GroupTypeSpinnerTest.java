package com.project_t48.t8.newgroup;

import static org.junit.Assert.assertEquals;

import com.projectt48.T6.enums.enumTypeGroup;

import org.junit.Test;

/**
 * La position choisie dans la liste désigne le type du groupe, dans l'ordre des libellés (public,
 * protégé, privé).
 */
public class GroupTypeSpinnerTest {

    @Test
    public void lesPositionsSuiventLOrdreDesLibelles() {
        assertEquals(enumTypeGroup.Public, GroupTypeSpinner.typeAt(0));
        assertEquals(enumTypeGroup.Protected, GroupTypeSpinner.typeAt(1));
        assertEquals(enumTypeGroup.Private, GroupTypeSpinner.typeAt(2));
    }

    @Test
    public void horsDeLaListeLeGroupeEstPublic() {
        assertEquals(enumTypeGroup.Public, GroupTypeSpinner.typeAt(-1));
        assertEquals(enumTypeGroup.Public, GroupTypeSpinner.typeAt(GroupTypeSpinner.count()));
    }

    @Test
    public void chaqueTypeDuServeurAUnePlaceDansLaListe() {
        assertEquals(enumTypeGroup.values().length, GroupTypeSpinner.count());
    }
}

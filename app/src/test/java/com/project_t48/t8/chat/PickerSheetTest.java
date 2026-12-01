package com.project_t48.t8.chat;

import static org.junit.Assert.assertEquals;

import android.view.ViewGroup;

import org.junit.Test;

/** How tall the gallery's sheet is in the place it is given (UI v2 part 5, « Panneau du bas en verre »). */
public class PickerSheetTest {

    @Test
    public void dansUneGrandePlaceLePanneauEnCouvreUnePeuPlusDeLaMoitie() {
        assertEquals(Math.round(1600 * PickerSheet.SHARE), PickerSheet.height(1600, 2f));
    }

    @Test
    public void dansUnePetitePlaceIlLaPrendToute() {
        // the 250 dp of the creation of an account, at density 2
        assertEquals(ViewGroup.LayoutParams.MATCH_PARENT, PickerSheet.height(500, 2f));
        assertEquals(ViewGroup.LayoutParams.MATCH_PARENT, PickerSheet.height(0, 2f));
    }
}

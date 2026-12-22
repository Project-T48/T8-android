package com.project_t48.t8.profile;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import com.project_t48.t8.R;
import com.projectt48.T6.enums.enumRefUserUpdate;

import org.junit.Test;

/**
 * The two decisions of the edit window that depend on no view: which server answer is a refusal, and which label
 * names which change.
 */
public class ModifyUserPopupTest {

    @Test
    public void leServeurNommeCeQuIlRefuse() {
        assertTrue(ModifyUserPopup.isRefused("refNoExist"));
        assertTrue(ModifyUserPopup.isRefused("userNoExist"));
        assertTrue(ModifyUserPopup.isRefused("internal"));
    }

    @Test
    public void toutAutreRetourVautAcceptation() {
        // only an accepted change is broadcast to the other sessions: doubt is not broadcast, but an answer the
        // server does not name as a refusal is not one
        assertFalse(ModifyUserPopup.isRefused("ok"));
        assertFalse(ModifyUserPopup.isRefused(""));
        assertFalse(ModifyUserPopup.isRefused(null));
        // case matters: these are protocol words
        assertFalse(ModifyUserPopup.isRefused("Internal"));
    }

    @Test
    public void chaqueModificationProposeeADonneSonLibelle() {
        assertEquals(R.string.change_name, ModifyUserPopup.label(enumRefUserUpdate.name));
        assertEquals(R.string.change_signe, ModifyUserPopup.label(enumRefUserUpdate.signature));
        assertEquals(R.string.change_read13_circle, ModifyUserPopup.label(enumRefUserUpdate.read13Circle));
        assertNotEquals(ModifyUserPopup.label(enumRefUserUpdate.name), ModifyUserPopup.label(enumRefUserUpdate.signature));
    }

    @Test
    public void unePhotoNEstPasModifieeIci() {
        // the window only offers the name, the signature and the reading: for any other field, no label (0), and the
        // window then sets no text instead of looking for resource 0
        assertEquals(0, ModifyUserPopup.label(enumRefUserUpdate.photo));
    }
}

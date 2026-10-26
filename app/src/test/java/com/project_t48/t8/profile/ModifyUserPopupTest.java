package com.project_t48.t8.profile;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import com.project_t48.t8.R;
import com.projectt48.T6.enums.enumRefUserUpdate;

import org.junit.Test;

/**
 * Les deux décisions de la fenêtre de modification qui ne dépendent d'aucune vue : quel retour du
 * serveur est un refus, et quel libellé nomme quelle modification.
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
        // seule une modification acceptée est diffusée aux autres sessions : le doute ne se diffuse pas,
        // mais un retour que le serveur ne nomme pas comme refus n'en est pas un
        assertFalse(ModifyUserPopup.isRefused("ok"));
        assertFalse(ModifyUserPopup.isRefused(""));
        assertFalse(ModifyUserPopup.isRefused(null));
        // la casse compte : ce sont des mots de protocole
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
        // la fenêtre ne propose que le nom, la signature et la lecture : pour tout autre champ, aucun
        // libellé (0), et la fenêtre ne pose alors aucun texte au lieu de chercher la ressource 0
        assertEquals(0, ModifyUserPopup.label(enumRefUserUpdate.photo));
    }
}

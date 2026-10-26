package com.project_t48.t8.fonction;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

import android.view.View;

import org.junit.Test;

/**
 * Le contrat de {@link Views#setVisible} qui se vérifie sans vue : quel état il demande.
 * Qu'il le pose bien sur une vue, et qu'il ignore une vue absente, demande un appareil.
 */
public class ViewsTest {

    @Test
    public void visibleVeutDireVisible() {
        assertEquals(View.VISIBLE, Views.visibilityOf(true));
    }

    @Test
    public void masqueVeutDireGoneEtPasInvisible() {
        // INVISIBLE garde la place : l'ancien code libérait la mise en page
        assertEquals(View.GONE, Views.visibilityOf(false));
        assertNotEquals(View.INVISIBLE, Views.visibilityOf(false));
    }

    @Test
    public void lesDeuxEtatsSontDistincts() {
        // la raison d'être de l'aide : l'état « faux » défait toujours l'état « vrai »
        assertNotEquals(Views.visibilityOf(true), Views.visibilityOf(false));
    }

    @Test
    public void uneVueAbsenteEstIgnoree() {
        Views.setVisible(null, true);
        Views.setVisible(null, false);
    }
}

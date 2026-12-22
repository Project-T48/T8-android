package com.project_t48.t8.fonction;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

import android.view.View;

import org.junit.Test;

/**
 * The contract of {@link Views#setVisible} that can be checked without a view: which state it asks for. That it
 * really sets it on a view, and that it ignores a missing view, requires a device.
 */
public class ViewsTest {

    @Test
    public void visibleVeutDireVisible() {
        assertEquals(View.VISIBLE, Views.visibilityOf(true));
    }

    @Test
    public void masqueVeutDireGoneEtPasInvisible() {
        // INVISIBLE keeps the space: the old code freed the layout
        assertEquals(View.GONE, Views.visibilityOf(false));
        assertNotEquals(View.INVISIBLE, Views.visibilityOf(false));
    }

    @Test
    public void lesDeuxEtatsSontDistincts() {
        // the helper's reason for being: the « false » state always undoes the « true » state
        assertNotEquals(Views.visibilityOf(true), Views.visibilityOf(false));
    }

    @Test
    public void uneVueAbsenteEstIgnoree() {
        Views.setVisible(null, true);
        Views.setVisible(null, false);
    }
}

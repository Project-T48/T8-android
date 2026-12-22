package com.project_t48.t8.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import com.projectt48.T6.model.modelMedia;

import org.junit.Test;

/**
 * The picker's element: it keeps its media and its identifier, and is not chosen when created.
 */
public class PickerItemTest {

    @Test
    public void unElementGardeSonMediaEtSonIdentifiant() {
        final modelMedia media = new modelMedia();
        final PickerItem item = new PickerItem(media, "id1");

        assertSame(media, item.getMedia());
        assertEquals("id1", item.getIdItem());
    }

    @Test
    public void unElementNEstPasChoisiALaCreationEtSeChoisitEtSeDecoche() {
        final PickerItem item = new PickerItem(new modelMedia(), "id1");
        assertFalse(item.isSelected());

        item.setSelected(true);
        assertTrue(item.isSelected());

        item.setSelected(false);
        assertFalse(item.isSelected());
    }
}

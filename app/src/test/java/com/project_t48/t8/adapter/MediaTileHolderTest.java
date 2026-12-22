package com.project_t48.t8.adapter;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;

/**
 * What the media tile gives Glide, which can be checked without a device: a file path becomes a file, the rest does
 * not change. The thumbnail itself requires a device.
 */
public class MediaTileHolderTest {

    @Test
    public void unCheminDeFichierEstDonneCommeFichier() {
        final Object source = MediaTileHolder.localSource("/storage/emulated/0/DCIM/photo.jpg");
        assertTrue(source instanceof File);
        assertEquals(new File("/storage/emulated/0/DCIM/photo.jpg"), source);
    }

    @Test
    public void uneAdresseDeContenuResteUneChaine() {
        final String content = "content://media/external/video/media/42";
        assertEquals(content, MediaTileHolder.localSource(content));
    }

    @Test
    public void unCheminAbsentResteAbsent() {
        assertNull(MediaTileHolder.localSource(null));
    }
}

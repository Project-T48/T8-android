package com.project_t48.t8.design;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * The bubbles of the page follow the drawing of the web (PageBlobs of vaadinUi 3.3.1), and the lit edge of a field
 * turns as the T9 one.
 */
public class BlobLayoutTest {

    @Test
    public void lesBullesSuiventLeTirageDuWeb() {
        for (long seed = 0; seed < 500; seed++) {
            final List<BlobLayout.Blob> blobs = BlobLayout.draw(new Random(seed));
            assertTrue("5 à 12 bulles : " + blobs.size(), blobs.size() >= 5 && blobs.size() <= 12);
            final Set<Integer> cells = new HashSet<>();
            for (int i = 0; i < blobs.size(); i++) {
                final BlobLayout.Blob blob = blobs.get(i);
                final int column = (int) (blob.x() * BlobLayout.COLUMNS);
                final int row = (int) (blob.y() * BlobLayout.ROWS);
                assertTrue("une bulle par case", cells.add(row * BlobLayout.COLUMNS + column));
                // within the middle 70 % of its cell
                final double inX = blob.x() * BlobLayout.COLUMNS - column;
                final double inY = blob.y() * BlobLayout.ROWS - row;
                assertTrue(inX >= .15 && inX <= .85 && inY >= .15 && inY <= .85);
                assertTrue(blob.size() >= 6 && blob.size() <= 16);
                assertTrue(blob.duration() >= 18 && blob.duration() <= 39);
                assertTrue(blob.delay() >= 0 && blob.delay() < blob.duration());
                assertTrue(Math.abs(blob.dx()) <= 8 && Math.abs(blob.dy()) <= 30);
                assertTrue(blob.scale() >= .8 && blob.scale() <= 1.3);
                // the four colours follow each other
                assertEquals((blobs.get(0).color() + i) % 4, blob.color());
            }
        }
    }

    @Test
    public void uneBulleVaEtRevientEnDouceur() {
        final BlobLayout.Blob blob = new BlobLayout.Blob(.5, .5, 10, 0, 20, 0, 5, 10, 1.2);
        assertEquals(0d, BlobLayout.progress(blob, 0), 1e-9);
        assertEquals(.5, BlobLayout.progress(blob, 10), 1e-9);
        assertEquals(1d, BlobLayout.progress(blob, 20), 1e-9);
        assertEquals(.5, BlobLayout.progress(blob, 30), 1e-9);
        assertEquals(0d, BlobLayout.progress(blob, 40), 1e-9);
        // slow at both ends
        assertTrue(BlobLayout.progress(blob, 1) < .05);
    }

    @Test
    public void lesLumieresDuBordFontUnTourComplet() {
        final float[] stops = EdgeDrawable.ringStops();
        assertEquals(EdgeDrawable.ringColors(1, 2).length, stops.length);
        assertEquals(0f, stops[0], 0f);
        assertEquals(1f, stops[stops.length - 1], 1e-6f);
        for (int i = 1; i < stops.length; i++) assertTrue(stops[i] > stops[i - 1]);
        // T9: a light of 100°, a fade of 20°, a gap of 40°, twice
        assertEquals(100f / 360f, stops[1], 1e-6f);
        assertEquals(160f / 360f, stops[3], 1e-6f);
    }
}

package com.project_t48.t8.design;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/**
 * The grain is the same tile everywhere and stays faint; the frozen blur smooths without changing the average colour.
 */
public class GrainAndBlurTest {

    @Test
    public void leGrainEstLeMemeAChaqueFois() {
        assertArrayEquals(Grain.pixels(Grain.SIZE, Grain.SEED, Grain.MAX_ALPHA),
                Grain.pixels(Grain.SIZE, Grain.SEED, Grain.MAX_ALPHA));
    }

    @Test
    public void leGrainEstDiscretEtMeleDesGrainsClairsEtSombres() {
        final int[] pixels = Grain.pixels(Grain.SIZE, Grain.SEED, Grain.MAX_ALPHA);
        assertEquals(Grain.SIZE * Grain.SIZE, pixels.length);
        int light = 0, dark = 0, max = 0;
        long sum = 0;
        for (int pixel : pixels) {
            final int alpha = pixel >>> 24;
            final int rgb = pixel & 0xFFFFFF;
            assertTrue("blanc ou noir seulement", rgb == 0xFFFFFF || rgb == 0);
            if (rgb == 0xFFFFFF) light++;
            else dark++;
            max = Math.max(max, alpha);
            sum += alpha;
        }
        assertTrue("au plus " + Grain.MAX_ALPHA, max <= Grain.MAX_ALPHA);
        assertTrue("des grains clairs et sombres en nombre voisin", Math.abs(light - dark) < pixels.length / 10);
        final double mean = sum / (double) pixels.length;
        assertTrue("moyenne " + mean, mean > Grain.MAX_ALPHA * 0.3 && mean < Grain.MAX_ALPHA * 0.7);
    }

    @Test
    public void unAutreGraineDonneUnAutreGrain() {
        final int[] a = Grain.pixels(16, 1L, Grain.MAX_ALPHA);
        final int[] b = Grain.pixels(16, 2L, Grain.MAX_ALPHA);
        boolean differ = false;
        for (int i = 0; i < a.length; i++) differ |= a[i] != b[i];
        assertTrue(differ);
    }

    @Test
    public void leFlouGardeUneImageUnie() {
        final int[] pixels = new int[20 * 10];
        java.util.Arrays.fill(pixels, 0xFF336699);
        Blur.blur(pixels, 20, 10, 3);
        for (int pixel : pixels) assertEquals(0xFF336699, pixel);
    }

    @Test
    public void leFlouAdoucitUnBordNet() {
        final int width = 40, height = 4;
        final int[] pixels = new int[width * height];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) pixels[y * width + x] = x < width / 2 ? 0xFF000000 : 0xFFFFFFFF;
        }
        Blur.blur(pixels, width, height, 3);
        final int nearEdge = pixels[width / 2 - 1] & 0xFF;
        assertTrue("le bord n'est plus net : " + nearEdge, nearEdge > 40 && nearEdge < 215);
        assertEquals("loin du bord, le noir reste noir", 0, pixels[0] & 0xFF);
        assertEquals("et le blanc, blanc", 255, pixels[width - 1] & 0xFF);
    }

    @Test
    public void unRayonNulNeChangeRien() {
        final int[] pixels = {0xFF000000, 0xFFFFFFFF, 0xFF123456};
        final int[] copy = pixels.clone();
        Blur.blur(pixels, 3, 1, 0);
        assertArrayEquals(copy, pixels);
    }
}

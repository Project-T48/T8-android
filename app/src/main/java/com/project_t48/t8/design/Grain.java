package com.project_t48.t8.design;

import androidx.annotation.NonNull;

/**
 * The grain of the v2 glass (owner, 2026-11-30: frosted glass with a grain texture, to avoid the « blurry mush »
 * look): a square tile of noise, repeated over every glass surface. Light specks and dark specks, both faint, so that it
 * shows on the dark glass and on the light one.
 *
 * <p>The noise comes from a fixed seed: the same tile on every device and at every start. Pure computation, tested
 * without a device; {@link Look} turns it into a bitmap.
 */
public final class Grain {

    /** The side of the tile, in pixels. */
    public static final int SIZE = 96;
    /** The seed of the noise: the tile never changes. */
    public static final long SEED = 48L;
    /** The strongest opacity of a speck (0-255): about 8 %. */
    public static final int MAX_ALPHA = 20;

    private Grain() {
    }

    /**
     * The tile, as ARGB pixels row by row: each pixel is a white or black speck of opacity 0 to {@code maxAlpha}.
     */
    @NonNull
    public static int[] pixels(int size, long seed, int maxAlpha) {
        final int[] pixels = new int[size * size];
        long state = seed;
        for (int i = 0; i < pixels.length; i++) {
            // a linear congruential generator (Knuth's MMIX constants): plain, fast and the same everywhere
            state = state * 6364136223846793005L + 1442695040888963407L;
            final double value = ((state >>> 11) & ((1L << 53) - 1)) / (double) (1L << 53);
            final boolean light = value >= 0.5;
            final int alpha = (int) Math.round(Math.abs(value - 0.5) * 2 * maxAlpha);
            pixels[i] = alpha << 24 | (light ? 0x00FFFFFF : 0x00000000);
        }
        return pixels;
    }
}

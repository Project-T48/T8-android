package com.project_t48.t8.design;

import androidx.annotation.NonNull;

/**
 * The blur of the frozen screen behind a window (owner, 2026-11-30: « flou figé »): three box blurs in a row, which
 * come close to a Gaussian blur, on a small copy of the screen. It runs once, when the window opens; nothing is blurred
 * while lists scroll.
 *
 * <p>Pure computation on ARGB pixels, tested without a device.
 */
public final class Blur {

    /** Three passes of a box blur come within a few percent of a Gaussian blur. */
    static final int PASSES = 3;

    private Blur() {
    }

    /**
     * Blurs {@code pixels} in place.
     *
     * @param pixels ARGB pixels, row by row
     * @param width  the width of the image
     * @param height the height of the image
     * @param radius the radius of each box, in pixels; 0 or less leaves the image as it is
     */
    public static void blur(@NonNull int[] pixels, int width, int height, int radius) {
        if (radius <= 0 || width <= 0 || height <= 0 || pixels.length < width * height) return;
        final int[] buffer = new int[Math.max(width, height)];
        final int[] line = new int[Math.max(width, height)];
        for (int pass = 0; pass < PASSES; pass++) {
            for (int y = 0; y < height; y++) {
                System.arraycopy(pixels, y * width, line, 0, width);
                boxLine(line, buffer, width, radius);
                System.arraycopy(buffer, 0, pixels, y * width, width);
            }
            for (int x = 0; x < width; x++) {
                for (int y = 0; y < height; y++) line[y] = pixels[y * width + x];
                boxLine(line, buffer, height, radius);
                for (int y = 0; y < height; y++) pixels[y * width + x] = buffer[y];
            }
        }
    }

    /**
     * One box blur along a line: each pixel becomes the mean of the {@code 2 × radius + 1} pixels around it, the edge
     * pixels repeated beyond the ends.
     */
    private static void boxLine(@NonNull int[] in, @NonNull int[] out, int length, int radius) {
        final int window = 2 * radius + 1;
        long a = 0, r = 0, g = 0, b = 0;
        for (int i = -radius; i <= radius; i++) {
            final int p = in[clamp(i, length)];
            a += p >>> 24;
            r += (p >> 16) & 0xFF;
            g += (p >> 8) & 0xFF;
            b += p & 0xFF;
        }
        for (int i = 0; i < length; i++) {
            out[i] = (int) (a / window) << 24 | (int) (r / window) << 16 | (int) (g / window) << 8 | (int) (b / window);
            final int leaving = in[clamp(i - radius, length)];
            final int entering = in[clamp(i + radius + 1, length)];
            a += (entering >>> 24) - (leaving >>> 24);
            r += ((entering >> 16) & 0xFF) - ((leaving >> 16) & 0xFF);
            g += ((entering >> 8) & 0xFF) - ((leaving >> 8) & 0xFF);
            b += (entering & 0xFF) - (leaving & 0xFF);
        }
    }

    private static int clamp(int index, int length) {
        return index < 0 ? 0 : Math.min(index, length - 1);
    }
}

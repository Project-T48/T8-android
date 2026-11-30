package com.project_t48.t8.design;

import androidx.annotation.NonNull;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Where the bubbles of the page go (pure, no Android): the drawing of {@code PageBlobs} of the T9 design system
 * (vaadinUi 3.3.1), so that a screen of T8 and a page of the web look alike (owner, 2026-11-30).
 *
 * <p>The page is cut into 4 columns and 3 rows; 5 to 12 cells, taken at random, get one bubble each, somewhere in
 * the middle 70 % of their cell, 6 to 16 vmax wide. The four colours follow each other from a random first one. When
 * the page is animated, each bubble drifts on its own path (a lava lamp): 18 to 39 s one way, up to 8 vw sideways and
 * 30 vh up or down, growing or shrinking between 80 % and 130 %, from a random point of its path.
 */
public final class BlobLayout {

    static final int COLUMNS = 4;
    static final int ROWS = 3;
    static final int MIN_COUNT = 5;
    static final int MAX_COUNT = 12;
    static final int MIN_SIZE = 6;
    static final int MAX_SIZE = 16;
    static final int COLORS = 4;

    private BlobLayout() {
    }

    /**
     * One bubble.
     *
     * @param x        its centre, as a fraction of the page's width
     * @param y        its centre, as a fraction of the page's height
     * @param size     its width, in hundredths of the page's larger side (vmax)
     * @param color    which of the four colours (0 to 3: blue, red, violet, green)
     * @param duration seconds of one way of its drift
     * @param delay    seconds already gone along its path when the page opens
     * @param dx       its drift sideways, in hundredths of the page's width (vw)
     * @param dy       its drift up or down, in hundredths of the page's height (vh)
     * @param scale    its size at the far end of its drift, 1 being its size at rest
     */
    public record Blob(double x, double y, int size, int color, int duration, int delay, int dx, int dy,
                       double scale) {
    }

    /** A new drawing: a screen draws its own each time it opens, as a page of the web at each navigation. */
    @NonNull
    public static List<Blob> draw(@NonNull Random random) {
        final List<Integer> cells = new ArrayList<>();
        for (int i = 0; i < COLUMNS * ROWS; i++) cells.add(i);
        Collections.shuffle(cells, random);
        final int count = MIN_COUNT + random.nextInt(MAX_COUNT - MIN_COUNT + 1);
        final int first = random.nextInt(COLORS);
        final List<Blob> blobs = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            final int cell = cells.get(i);
            final double x = (cell % COLUMNS + between(random, .15, .85)) / COLUMNS;
            final double y = (cell / COLUMNS + between(random, .15, .85)) / ROWS;
            final int size = MIN_SIZE + random.nextInt(MAX_SIZE - MIN_SIZE + 1);
            final int duration = 18 + random.nextInt(22);
            blobs.add(new Blob(x, y, size, (first + i) % COLORS, duration, random.nextInt(duration),
                    -8 + random.nextInt(17), -30 + random.nextInt(61), (80 + random.nextInt(51)) / 100d));
        }
        return blobs;
    }

    private static double between(@NonNull Random random, double low, double high) {
        return low + random.nextDouble() * (high - low);
    }

    /**
     * How far along its drift a bubble is, from 0 (at rest) to 1 (the far end), {@code seconds} after the page opened:
     * there and back again, easing in and out at each end (CSS {@code ease-in-out}, {@code alternate}).
     */
    public static double progress(@NonNull Blob blob, double seconds) {
        final double t = (seconds + blob.delay()) / blob.duration();
        final double turn = t % 2d;
        final double linear = turn <= 1d ? turn : 2d - turn;
        return linear * linear * (3d - 2d * linear);
    }
}

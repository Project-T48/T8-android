package com.project_t48.t8.bubble;

/**
 * Where the closed bubble and its remove target may sit (C4 of HiF BULLE-V2.md): the screen minus the real system bars
 * and display cutout, in the coordinates of the bubble's windows. It replaces a status bar height hardcoded at 25 dp and
 * a screen size that, from Android 11, counted the navigation bar as usable: the bubble and the remove target could
 * slide under the navigation bar, or under a cutout taller than 25 dp.
 *
 * <p>The bubble's windows are laid out in screen coordinates ({@code FLAG_LAYOUT_IN_SCREEN}, no fitted insets), so the
 * frame offset is normally zero; a measured offset (an OEM that still shifts the window) is taken off all the same.
 * Pure: the numbers come from {@link bubbleMainChat}.
 *
 * @param left   first usable x, window coordinates
 * @param top    first usable y, window coordinates
 * @param right  end of the usable area (exclusive), window coordinates
 * @param bottom end of the usable area (exclusive), window coordinates
 */
public record BubbleBounds(int left, int top, int right, int bottom) {

    /** How far the remove zone reaches around the target, in target sizes (the gesture kept its 1.5). */
    static final double REMOVE_REACH = 1.5;

    /**
     * The usable area of a screen.
     *
     * @param screenWidth  full width of the screen, bars included
     * @param screenHeight full height of the screen, bars included
     * @param insetLeft    system bars and cutout on the left
     * @param insetTop     status bar and cutout on the top
     * @param insetRight   system bars and cutout on the right
     * @param insetBottom  navigation bar on the bottom
     * @param offsetX      where the window frame starts on the screen, x (0 when laid out in screen coordinates)
     * @param offsetY      where the window frame starts on the screen, y
     */
    public static BubbleBounds of(int screenWidth, int screenHeight, int insetLeft, int insetTop, int insetRight,
                                  int insetBottom, int offsetX, int offsetY) {
        final int left = Math.max(0, insetLeft) - offsetX;
        final int top = Math.max(0, insetTop) - offsetY;
        final int right = Math.max(left, screenWidth - Math.max(0, insetRight) - offsetX);
        final int bottom = Math.max(top, screenHeight - Math.max(0, insetBottom) - offsetY);
        return new BubbleBounds(left, top, right, bottom);
    }

    public int width() {
        return right - left;
    }

    public int height() {
        return bottom - top;
    }

    public int centerX() {
        return left + width() / 2;
    }

    /** The x of a bubble against the left edge. */
    public int leftX() {
        return left;
    }

    /** The x of a bubble {@code width} wide against the right edge (the left edge when it is wider than the area). */
    public int rightX(int width) {
        return Math.max(left, right - width);
    }

    /** The y of a bubble {@code height} high kept inside the area (its top when it is higher than the area). */
    public int clampY(int y, int height) {
        return Math.max(top, Math.min(y, bottom - height));
    }

    /** Where a bubble {@code height} high stands between the top (0) and the bottom (1) of the area. */
    public float fractionOf(int y, int height) {
        final int span = height() - height;
        if (span <= 0) return 0f;
        return (clampY(y, height) - top) / (float) span;
    }

    /** The y of a bubble {@code height} high at {@code fraction} of the area (0 top, 1 bottom). */
    public int yAt(float fraction, int height) {
        final float kept = Float.isNaN(fraction) ? 0f : Math.max(0f, Math.min(1f, fraction));
        return top + Math.round(kept * Math.max(0, height() - height));
    }

    /** True when {@code x}, a finger's position, is on the right half: the bubble goes to the right edge. */
    public boolean rightSide(int x) {
        return x > centerX();
    }

    /** The x of the remove target, {@code width} wide, centred. */
    public int targetX(int width) {
        return left + (width() - width) / 2;
    }

    /** The y of the remove target, {@code height} high, against the bottom of the area. */
    public int targetY(int height) {
        return bottom - height;
    }

    /**
     * True when a finger at ({@code x}, {@code y}), window coordinates, is over the remove zone of a target image
     * {@code imageWidth} × {@code imageHeight}: around the centre, from the bottom of the area up 1.5 images. A finger
     * on the navigation bar, below the area, still counts.
     */
    public boolean inRemoveZone(int x, int y, int imageWidth, int imageHeight) {
        final int reachX = (int) (imageWidth * REMOVE_REACH);
        final int reachY = (int) (imageHeight * REMOVE_REACH);
        return x >= centerX() - reachX && x <= centerX() + reachX && y >= bottom - reachY;
    }
}

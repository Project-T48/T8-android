package com.project_t48.t8.fonction;

/**
 * The black or white text that reads best on a colour: what the user's bubble needs, since its colour is the accent
 * the user has chosen (48 possible colours, from the lightest to the darkest).
 *
 * <p>The layouts used black text: on 37 of these 48 colours it is under 4.5:1, and down to 2:1 on the darkest. The
 * better of black and white always gives at least 4.58:1 on an opaque colour (it is the point where both are equal:
 * the product of the two contrasts is 21).
 *
 * <p>Pure calculation, without {@code android.graphics.Color}: it is tested without a device.
 */
public final class ReadableText {

    public static final int BLACK = 0xFF000000;
    public static final int WHITE = 0xFFFFFFFF;

    private ReadableText() {
    }

    /**
     * What the eye sees of a translucent colour: {@code color} (its own opacity is ignored) at opacity {@code alpha}
     * (0-255) in front of an opaque background. Returns an opaque colour.
     */
    public static int over(int color, int alpha, int backdrop) {
        return BLACK
                | mix((color >> 16) & 0xFF, (backdrop >> 16) & 0xFF, alpha) << 16
                | mix((color >> 8) & 0xFF, (backdrop >> 8) & 0xFF, alpha) << 8
                | mix(color & 0xFF, backdrop & 0xFF, alpha);
    }

    private static int mix(int front, int back, int alpha) {
        return Math.round((front * alpha + back * (255 - alpha)) / 255f);
    }

    /**
     * The WCAG relative luminance of a colour (its opacity is ignored).
     */
    public static double luminance(int rgb) {
        return 0.2126 * channel((rgb >> 16) & 0xFF) + 0.7152 * channel((rgb >> 8) & 0xFF) + 0.0722 * channel(rgb & 0xFF);
    }

    private static double channel(int value) {
        final double v = value / 255.0;
        return v <= 0.03928 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4);
    }

    /**
     * The WCAG contrast between two colours, from 1 to 21.
     */
    public static double contrast(int first, int second) {
        final double a = luminance(first);
        final double b = luminance(second);
        return (Math.max(a, b) + 0.05) / (Math.min(a, b) + 0.05);
    }

    /**
     * Black or white, whichever contrasts more with {@code background} (black when equal).
     */
    public static int on(int background) {
        return contrast(BLACK, background) >= contrast(WHITE, background) ? BLACK : WHITE;
    }
}

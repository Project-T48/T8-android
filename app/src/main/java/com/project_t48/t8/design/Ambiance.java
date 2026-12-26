package com.project_t48.t8.design;

import androidx.annotation.NonNull;

import com.project_t48.t8.fonction.ReadableText;

/**
 * The ambiance colours of the v2 interface (HiF INTERFACE-V2-PARTIES.md §5 and part 1): from one colour the user chose,
 * the few colours the screens draw with. The colour stays fine (owner, 2026-11-30): a 1 dp hairline, a light tint of
 * the glass, the active accents (tab chosen, option ticked, switch, send button), the wave of a window. Never a flat
 * area that saturates the whole.
 *
 * <p>A free colour must stay readable on the glass (the open point of §5): the hue and the saturation chosen are kept,
 * only the lightness of the accent moves, up on the dark glass and down on the light one, until the accent stands out
 * of the glass at 3:1 at least (the WCAG level for non-text marks), over the coloured bubbles of the page too
 * ({@link #grounds}). A colour already readable is kept as it is.
 *
 * <p>Pure computation, no {@code android.graphics.Color}: it is tested without a device.
 */
public final class Ambiance {

    /** The contrast the accent keeps against the glass it is drawn on (WCAG 1.4.11, non-text marks). */
    public static final double ACCENT_CONTRAST = 3.0;

    /** The opacity of the 1 dp hairline drawn in the ambiance colour. */
    static final int HAIRLINE_ALPHA = 0xA6;
    /** The opacity of the glass tint: a light veil of the ambiance on the dark glass, lighter on the light one. */
    static final int TINT_ALPHA_DARK = 0x24;
    static final int TINT_ALPHA_LIGHT = 0x1A;
    /**
     * The opacity of the ambiance on the bubble of one's own message (part 5): stronger than the glass tint, so the two
     * sides of a discussion tell apart at a glance, light enough for the text of the mode to stay readable on it.
     */
    static final int BUBBLE_ALPHA_DARK = 0x40;
    static final int BUBBLE_ALPHA_LIGHT = 0x30;
    /** The opacities of the wave of a window: strong at its top, fading at its edge. */
    static final int WAVE_TOP_ALPHA = 0xC0;
    static final int WAVE_EDGE_ALPHA = 0x40;

    private Ambiance() {
    }

    /**
     * What the screens draw with, for one mode.
     *
     * @param accent    the active accents, opaque, readable on the glass at {@link #ACCENT_CONTRAST}
     * @param onAccent  black or white, the text that reads best on the accent
     * @param hairline  the 1 dp border in the ambiance (the accent, translucent)
     * @param glassTint the light tint laid over the glass of a selected or ambiance surface
     * @param waveTop   the top of a window's wave
     * @param waveEdge  the curved edge of the wave
     */
    public record Tokens(int accent, int onAccent, int hairline, int glassTint, int waveTop, int waveEdge) {
    }

    /**
     * The tokens of {@code chosen} drawn on {@code glass} (opaque: the glass as the eye sees it on the window's
     * background).
     *
     * @param chosen the colour the user chose (its own opacity is ignored)
     * @param glass  the glass colour the accents are drawn on, opaque
     * @param dark   true for the dark mode: the accent lightens there, it darkens in the light mode
     */
    @NonNull
    public static Tokens derive(int chosen, int glass, boolean dark) {
        return derive(chosen, new int[]{glass | 0xFF000000}, dark);
    }

    /** The same, readable on every one of {@code grounds} (opaque, see {@link #grounds}). */
    @NonNull
    public static Tokens derive(int chosen, @NonNull int[] grounds, boolean dark) {
        final int accent = readable(chosen | 0xFF000000, grounds, dark);
        return new Tokens(accent, ReadableText.on(accent), withAlpha(accent, HAIRLINE_ALPHA),
                withAlpha(accent, dark ? TINT_ALPHA_DARK : TINT_ALPHA_LIGHT), withAlpha(accent, WAVE_TOP_ALPHA),
                withAlpha(accent, WAVE_EDGE_ALPHA));
    }

    /**
     * What an accent can be drawn on, opaque: the strong glass and the glass of a card, each over the bare page and over
     * each bubble of the page.
     *
     * @param page      the page, opaque
     * @param blobAlpha the opacity of the bubbles (0-255)
     * @param blobs     the colours of the bubbles
     */
    @NonNull
    public static int[] grounds(int strongGlass, int glass, int page, int blobAlpha, @NonNull int... blobs) {
        final int[] grounds = new int[2 * (blobs.length + 1)];
        for (int i = 0; i <= blobs.length; i++) {
            final int under = i == 0 ? page : ReadableText.over(blobs[i - 1], blobAlpha, page);
            grounds[2 * i] = ReadableText.over(strongGlass, strongGlass >>> 24, under);
            grounds[2 * i + 1] = ReadableText.over(glass, glass >>> 24, under);
        }
        return grounds;
    }

    private static boolean standsOut(int color, @NonNull int[] grounds) {
        for (int ground : grounds) {
            if (ReadableText.contrast(color, ground) < ACCENT_CONTRAST) return false;
        }
        return true;
    }

    /**
     * {@code color} itself when it stands out of {@code grounds} at {@link #ACCENT_CONTRAST}; otherwise the same hue and
     * saturation, lightened (dark mode) or darkened (light mode) by steps of 1 % until it does. White and black always
     * get there on the glass of T8, so the search ends.
     */
    static int readable(int color, @NonNull int[] grounds, boolean dark) {
        if (standsOut(color, grounds)) return color;
        final float[] hsl = toHsl(color);
        for (int step = 1; step <= 100; step++) {
            final float lightness = Math.max(0f, Math.min(1f, hsl[2] + (dark ? step : -step) / 100f));
            final int candidate = fromHsl(hsl[0], hsl[1], lightness);
            if (standsOut(candidate, grounds)) return candidate;
            if (lightness == 0f || lightness == 1f) return candidate;
        }
        return dark ? ReadableText.WHITE : ReadableText.BLACK;
    }

    /** The tint of the bubble of one's own message: the accent at {@link #BUBBLE_ALPHA_DARK} or the light one. */
    public static int bubbleTint(int accent, boolean dark) {
        return withAlpha(accent, dark ? BUBBLE_ALPHA_DARK : BUBBLE_ALPHA_LIGHT);
    }

    /** {@code color} with the opacity {@code alpha} (0-255), its own opacity replaced. */
    public static int withAlpha(int color, int alpha) {
        return (alpha & 0xFF) << 24 | (color & 0x00FFFFFF);
    }

    /** Hue (0-360), saturation and lightness (0-1) of an RGB colour. */
    @NonNull
    static float[] toHsl(int color) {
        final float r = ((color >> 16) & 0xFF) / 255f;
        final float g = ((color >> 8) & 0xFF) / 255f;
        final float b = (color & 0xFF) / 255f;
        final float max = Math.max(r, Math.max(g, b));
        final float min = Math.min(r, Math.min(g, b));
        final float lightness = (max + min) / 2f;
        final float delta = max - min;
        if (delta == 0f) return new float[]{0f, 0f, lightness};
        final float saturation = delta / (1f - Math.abs(2f * lightness - 1f));
        float hue;
        if (max == r) hue = ((g - b) / delta) % 6f;
        else if (max == g) hue = (b - r) / delta + 2f;
        else hue = (r - g) / delta + 4f;
        hue *= 60f;
        if (hue < 0f) hue += 360f;
        return new float[]{hue, Math.min(1f, saturation), lightness};
    }

    /** The opaque RGB colour of a hue (0-360), saturation and lightness (0-1). */
    static int fromHsl(float hue, float saturation, float lightness) {
        final float chroma = (1f - Math.abs(2f * lightness - 1f)) * saturation;
        final float x = chroma * (1f - Math.abs((hue / 60f) % 2f - 1f));
        final float m = lightness - chroma / 2f;
        final float r, g, b;
        if (hue < 60f) {
            r = chroma; g = x; b = 0f;
        } else if (hue < 120f) {
            r = x; g = chroma; b = 0f;
        } else if (hue < 180f) {
            r = 0f; g = chroma; b = x;
        } else if (hue < 240f) {
            r = 0f; g = x; b = chroma;
        } else if (hue < 300f) {
            r = x; g = 0f; b = chroma;
        } else {
            r = chroma; g = 0f; b = x;
        }
        return 0xFF000000 | channel(r + m) << 16 | channel(g + m) << 8 | channel(b + m);
    }

    private static int channel(float value) {
        return Math.max(0, Math.min(255, Math.round(value * 255f)));
    }
}

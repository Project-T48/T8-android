package com.project_t48.t8.design;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.project_t48.t8.fonction.ReadableText;

import org.junit.Test;

/**
 * The ambiance a user chooses stays readable on the glass (HiF INTERFACE-V2-PARTIES.md §5, open point « comment une
 * couleur libre garde des accents lisibles »): only the lightness moves, the hue stays. The palette and the four
 * suggestions are checked against the real tokens in {@code V2ColorsTest}; here, the computation itself.
 */
public class AmbianceTest {

    private static final int DARK_GLASS = 0xFF1F2536;
    private static final int LIGHT_GLASS = 0xFFFFFFFF;

    @Test
    public void uneCouleurDejaLisibleResteTelleQuelle() {
        // amber on the dark glass of the boards: already far above 3:1
        final Ambiance.Tokens tokens = Ambiance.derive(0xFFF2A541, DARK_GLASS, true);
        assertEquals(0xFFF2A541, tokens.accent());
    }

    @Test
    public void uneCouleurTropSombreSEclaircitSurLeVerreSombre() {
        final int chosen = 0xFF4C4A48;
        final Ambiance.Tokens tokens = Ambiance.derive(chosen, DARK_GLASS, true);
        assertTrue(ReadableText.contrast(tokens.accent(), DARK_GLASS) >= Ambiance.ACCENT_CONTRAST);
        assertTrue("plus clair", ReadableText.luminance(tokens.accent()) > ReadableText.luminance(chosen));
    }

    @Test
    public void uneCouleurTropClaireSAssombritSurLeVerreClair() {
        final int chosen = 0xFFFFB900;
        final Ambiance.Tokens tokens = Ambiance.derive(chosen, LIGHT_GLASS, false);
        assertTrue(ReadableText.contrast(tokens.accent(), LIGHT_GLASS) >= Ambiance.ACCENT_CONTRAST);
        assertTrue("plus sombre", ReadableText.luminance(tokens.accent()) < ReadableText.luminance(chosen));
        final float[] before = Ambiance.toHsl(chosen);
        final float[] after = Ambiance.toHsl(tokens.accent());
        assertEquals("la teinte reste", before[0], after[0], 4f);
    }

    @Test
    public void lOpaciteDeLaCouleurChoisieEstIgnoree() {
        assertEquals(Ambiance.derive(0xFF0078D7, DARK_GLASS, true), Ambiance.derive(0x330078D7, DARK_GLASS, true));
    }

    @Test
    public void lesJetonsDeriventDeLAccent() {
        final Ambiance.Tokens tokens = Ambiance.derive(0xFF7B6CF0, DARK_GLASS, true);
        final int rgb = tokens.accent() & 0xFFFFFF;
        assertEquals(rgb, tokens.hairline() & 0xFFFFFF);
        assertEquals(rgb, tokens.glassTint() & 0xFFFFFF);
        assertEquals(Ambiance.HAIRLINE_ALPHA, tokens.hairline() >>> 24);
        assertEquals(Ambiance.TINT_ALPHA_DARK, tokens.glassTint() >>> 24);
        assertEquals(Ambiance.WAVE_TOP_ALPHA, tokens.waveTop() >>> 24);
        assertEquals(Ambiance.WAVE_EDGE_ALPHA, tokens.waveEdge() >>> 24);
        assertTrue("la vague s'efface vers son bord", tokens.waveTop() >>> 24 > tokens.waveEdge() >>> 24);
        assertTrue(ReadableText.contrast(tokens.onAccent(), tokens.accent()) >= 4.5);
    }

    @Test
    public void laTeinteDuVerreEstPlusLegereEnClair() {
        assertEquals(Ambiance.TINT_ALPHA_LIGHT, Ambiance.derive(0xFF6B7A90, LIGHT_GLASS, false).glassTint() >>> 24);
        assertTrue(Ambiance.TINT_ALPHA_LIGHT < Ambiance.TINT_ALPHA_DARK);
    }

    @Test
    public void leGrisResteGris() {
        final Ambiance.Tokens tokens = Ambiance.derive(0xFF767676, LIGHT_GLASS, false);
        final int accent = tokens.accent();
        assertEquals((accent >> 16) & 0xFF, (accent >> 8) & 0xFF);
        assertEquals((accent >> 8) & 0xFF, accent & 0xFF);
        assertTrue(ReadableText.contrast(accent, LIGHT_GLASS) >= Ambiance.ACCENT_CONTRAST);
    }

    @Test
    public void lesConversionsTSLFontLAllerRetour() {
        for (int color : new int[]{0xFFF2A541, 0xFF6B7A90, 0xFF2EA8D6, 0xFF7B6CF0, 0xFF000000, 0xFFFFFFFF, 0xFFE81123}) {
            final float[] hsl = Ambiance.toHsl(color);
            final int back = Ambiance.fromHsl(hsl[0], hsl[1], hsl[2]);
            for (int shift = 0; shift <= 16; shift += 8) {
                assertEquals(Integer.toHexString(color), (color >> shift) & 0xFF, (back >> shift) & 0xFF, 1);
            }
        }
    }
}

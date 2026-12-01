package com.project_t48.t8.fonction;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Le texte noir ou blanc de la bulle de l'utilisateur, dont la couleur est l'accent qu'il a choisi.
 */
public class ReadableTextTest {

    /** Le fond de la fenêtre, clair et sombre (t8_background, que ThemeColorsTest épingle). */
    private static final int LIGHT_WINDOW = 0xFFFAFAFA;
    private static final int DARK_WINDOW = 0xFF212121;

    /** L'opacité de la bulle (t8_bubble_own : #E6…). */
    private static final int BUBBLE_ALPHA = 0xE6;

    // ---- le calcul ----

    @Test
    public void uneCouleurTranslucideSePoseSurSonFondCommeLOeil() {
        assertEquals(0xFFFFFFFF, ReadableText.over(0xFFFFFFFF, 255, 0xFF000000));
        assertEquals(0xFF000000, ReadableText.over(0xFFFFFFFF, 0, 0xFF000000));
        assertEquals(0xFF808080, ReadableText.over(0xFFFFFFFF, 128, 0xFF000000));
        assertEquals("l'opacité propre de la couleur est ignorée", 0xFF808080, ReadableText.over(0x10FFFFFF, 128, 0xFF000000));
    }

    @Test
    public void leContrasteEstCalculeCommeLeWcag() {
        assertEquals(21.0, ReadableText.contrast(ReadableText.BLACK, ReadableText.WHITE), 0.01);
        assertEquals(1.0, ReadableText.contrast(0xFF777777, 0xFF777777), 0.0001);
    }

    @Test
    public void leNoirSurLeClairEtLeBlancSurLeSombre() {
        assertEquals(ReadableText.BLACK, ReadableText.on(0xFFFFB900));
        assertEquals(ReadableText.BLACK, ReadableText.on(0xFFFFFFFF));
        assertEquals(ReadableText.WHITE, ReadableText.on(0xFF881798));
        assertEquals(ReadableText.WHITE, ReadableText.on(0xFF000000));
    }

    /**
     * Sur n'importe quelle couleur opaque, le meilleur du noir et du blanc garde 4,5:1 : le pire cas est le
     * point où les deux se valent, à 4,58:1.
     */
    @Test
    public void surNImporteQuelleCouleurLeTexteChoisiSeLit() {
        final List<String> weak = new ArrayList<>();
        for (int r = 0; r <= 255; r += 17) {
            for (int g = 0; g <= 255; g += 17) {
                for (int b = 0; b <= 255; b += 17) {
                    final int color = ReadableText.BLACK | r << 16 | g << 8 | b;
                    final double ratio = ReadableText.contrast(ReadableText.on(color), color);
                    if (ratio < 4.5) weak.add(String.format("#%06X : %.2f", color & 0xFFFFFF, ratio));
                }
            }
        }
        if (!weak.isEmpty()) fail(String.join(", ", weak));
    }

    // ---- les accents de l'application ----

    private static List<Integer> accents() throws Exception {
        Path colors = null;
        for (String candidate : new String[]{"src/main/res/values/colors.xml", "app/src/main/res/values/colors.xml"}) {
            if (Files.exists(new File(candidate).toPath())) colors = new File(candidate).toPath();
        }
        if (colors == null) throw new AssertionError("colors.xml introuvable depuis " + new File(".").getAbsolutePath());
        final String text = new String(Files.readAllBytes(colors), StandardCharsets.UTF_8);
        final Matcher array = Pattern.compile("<array name=\"array_color_accent\">(.*?)</array>", Pattern.DOTALL).matcher(text);
        assertTrue("array_color_accent absent", array.find());
        final Matcher item = Pattern.compile("#([0-9A-Fa-f]{6})").matcher(array.group(1));
        final List<Integer> accents = new ArrayList<>();
        while (item.find()) accents.add((int) (0xFF000000L | Long.parseLong(item.group(1), 16)));
        return accents;
    }

    /**
     * Les 48 accents que l'utilisateur peut choisir, tels que la bulle les montre (translucides sur le fond de la
     * fenêtre, clair ou sombre) : le texte choisi garde 4,5:1. Le texte noir d'avant, non.
     */
    @Test
    public void surChaqueAccentDeLaPaletteLeTexteChoisiSeLit() throws Exception {
        final List<Integer> accents = accents();
        assertEquals(48, accents.size());

        final List<String> weak = new ArrayList<>();
        int blackFails = 0;
        for (int accent : accents) {
            for (int window : new int[]{LIGHT_WINDOW, DARK_WINDOW}) {
                final int shown = ReadableText.over(accent, BUBBLE_ALPHA, window);
                final double ratio = ReadableText.contrast(ReadableText.on(shown), shown);
                if (ratio < 4.5) weak.add(String.format("#%06X devant #%06X : %.2f", accent & 0xFFFFFF, window & 0xFFFFFF, ratio));
                if (ReadableText.contrast(ReadableText.BLACK, shown) < 4.5) blackFails++;
            }
        }
        if (!weak.isEmpty()) fail(String.join("\n", weak));
        assertTrue("le texte noir d'avant échouait sur la palette (" + blackFails + " cas), sans quoi ce choix serait inutile",
                blackFails > 0);
    }

    // ---- le câblage ----

    /**
     * UI v2 part 5: one's own bubble is the glass lightly touched by the ambiance (Look.bubble), not a fill of the accent
     * any more; the text of the mode reads on it for every colour (V2ResourcesTest
     * leTexteSeLitSurLaBulleTeinteeDeChaqueAmbiance), so the line no longer picks black or white per accent.
     */
    @Test
    public void laBulleDeLUtilisateurGardeLeTexteDuModeSurSonVerreTeinte() throws Exception {
        Path holder = null;
        for (String candidate : new String[]{"src/main/java", "app/src/main/java"}) {
            final Path path = new File(candidate, "com/project_t48/t8/adapterFragment/MessageRowHolder.java").toPath();
            if (Files.exists(path)) holder = path;
        }
        if (holder == null) throw new AssertionError("MessageRowHolder.java introuvable");
        final String source = new String(Files.readAllBytes(holder), StandardCharsets.UTF_8);

        assertTrue(source.contains("bubbleView.setBackground(look.bubble(mine));"));
        assertFalse(source.contains("textView.setTextColor("));
    }
}

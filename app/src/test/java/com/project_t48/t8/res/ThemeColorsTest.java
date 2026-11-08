package com.project_t48.t8.res;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import javax.xml.parsers.DocumentBuilderFactory;

/**
 * Les couleurs sémantiques du thème (colors.xml en clair, values-night/colors.xml en sombre) : elles
 * existent des deux côtés, elles valent ce que l'ancien thème clair, l'ancien thème sombre et
 * {@code ApplyThemeForView} posaient, et tout ce que les layouts, les styles et le code en lisent est défini.
 *
 * <p>Ce sont des fichiers lus tels quels : le test ne dit rien de l'aspect à l'écran, seulement que les
 * deux thèmes ne se désaccordent pas sur les noms et que les valeurs d'origine n'ont pas glissé.
 */
public class ThemeColorsTest {

    /** Le préfixe des couleurs qui changent avec le thème. */
    private static final String PREFIX = "t8_";

    /**
     * Les valeurs d'origine : {clair, sombre}. Le clair est celui de l'ancien thème « theme » (blanc des
     * panneaux, texte #212121, bleus du thème) ; le sombre celui de « theme.dark » et des branches
     * isDarkTheme() d'ApplyThemeForView et du tiroir.
     */
    private static final Map<String, String[]> EXPECTED = new LinkedHashMap<>();

    static {
        EXPECTED.put("t8_surface", new String[]{"#FFFFFF", "#37474F"});
        EXPECTED.put("t8_on_surface", new String[]{"#212121", "#FFFFFF"});
        EXPECTED.put("t8_background", new String[]{"#FAFAFA", "#212121"});
        EXPECTED.put("t8_primary", new String[]{"#2196F3", "#424242"});
        EXPECTED.put("t8_primary_dark", new String[]{"#2962FF", "#212121"});
        EXPECTED.put("t8_menu_background", new String[]{"#FFFFFF", "#434650"});
        // les rôles ajoutés avec le vrai thème sombre : le clair est ce que les layouts posaient en dur, le
        // sombre une teinte claire qui se lit sur la surface sombre
        EXPECTED.put("t8_accent", new String[]{"#EF5350", "#FF9A94"});
        EXPECTED.put("t8_text_secondary", new String[]{"#455A64", "#B0BEC5"});
        EXPECTED.put("t8_text_info", new String[]{"#263238", "#FFFFFF"});
        EXPECTED.put("t8_text_message", new String[]{"#37474F", "#FFFFFF"});
        EXPECTED.put("t8_tab_bar", new String[]{"#F5F5FF", "#37474F"});
        EXPECTED.put("t8_tab_accent", new String[]{"#2196F3", "#90CAF9"});
        EXPECTED.put("t8_tab_accent_strong", new String[]{"#2962FF", "#BBDEFB"});
        // le verre léger (sans flou) : des surfaces translucides, #AARRGGBB. Le clair est le blanc (et le bleu pâle
        // des onglets) à 80 %, le sombre la surface #37474F à 80 % ; la bulle flottante est à 92 %, les bulles de
        // message à 90 %
        EXPECTED.put("t8_glass", new String[]{"#CCFFFFFF", "#CC37474F"});
        EXPECTED.put("t8_glass_bar", new String[]{"#CCF5F5FF", "#CC37474F"});
        EXPECTED.put("t8_glass_overlay", new String[]{"#EBFFFFFF", "#EB37474F"});
        // refonte du 2026-11-06 : liseré blanc à 30 % en clair, et les deux rôles de la bulle flottante
        EXPECTED.put("t8_glass_stroke", new String[]{"#4DFFFFFF", "#33FFFFFF"});
        EXPECTED.put("t8_glass_bar_overlay", new String[]{"#99FFFFFF", "#CC37474F"});
        EXPECTED.put("t8_glass_stroke_overlay", new String[]{"#80FFFFFF", "#4DFFFFFF"});
        EXPECTED.put("t8_bubble_own", new String[]{"#E6EF5350", "#E6FF9A94"});
        EXPECTED.put("t8_bubble_other", new String[]{"#E6FF5252", "#E6FF5252"});
        EXPECTED.put("t8_bubble_stroke", new String[]{"#4DFFFFFF", "#4DFFFFFF"});
    }

    /** Les trois fonds de verre, du plus translucide au plus opaque : les écrans, les barres, la bulle flottante. */
    private static final String[] GLASS = {"t8_glass", "t8_glass_bar", "t8_glass_overlay", "t8_glass_bar_overlay"};

    /**
     * Les textes posés sur un verre qui n'en porte pas d'autres : la barre de la bulle flottante (60 %) ne
     * montre que les noms de groupe, dans la couleur de texte du thème.
     */
    private static final Map<String, String[]> TEXT_ON = Map.of("t8_glass_bar_overlay", new String[]{"t8_on_surface"});

    /** Ce que peut y avoir derrière un verre : le pire pour un texte sombre, le pire pour un texte clair. */
    private static final String[] BACKDROPS = {"#FFFFFF", "#000000"};

    /** Le texte posé sur une surface, dans les deux thèmes. */
    private static final String[] TEXT_BOTH = {"t8_on_surface", "t8_text_info", "t8_text_message"};

    private static Path res() {
        // Gradle lance les tests dans le dossier du module ; un IDE peut les lancer à la racine
        for (String candidate : new String[]{"src/main/res", "app/src/main/res"}) {
            final Path path = new File(candidate).toPath();
            if (Files.isDirectory(path)) return path;
        }
        throw new AssertionError("res/ introuvable depuis " + new File(".").getAbsolutePath());
    }

    private static Map<String, String> colors(Path file) throws Exception {
        final Document document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file.toFile());
        final NodeList nodes = document.getElementsByTagName("color");
        final Map<String, String> colors = new LinkedHashMap<>();
        for (int i = 0; i < nodes.getLength(); i++) {
            final Element color = (Element) nodes.item(i);
            colors.put(color.getAttribute("name"), color.getTextContent().trim());
        }
        return colors;
    }

    /** Une couleur sous forme #RRGGBB, ses renvois à @color/… suivis dans la palette de values/. */
    private static String resolve(String name, Map<String, String> own, Map<String, String> palette) {
        String value = own.get(name);
        for (int depth = 0; value != null && value.startsWith("@color/"); depth++) {
            assertTrue("renvoi circulaire à partir de " + name, depth < 10);
            final String target = value.substring("@color/".length());
            value = own.containsKey(target) ? own.get(target) : palette.get(target);
        }
        assertNotNull(name + " : renvoi sans cible", value);
        // #AARRGGBB opaque ou #RRGGBB : on compare la couleur, pas l'écriture
        final String hex = value.substring(1).toUpperCase();
        return "#" + (hex.length() == 8 && hex.startsWith("FF") ? hex.substring(2) : hex);
    }

    private static Map<String, String> semantic(Map<String, String> all) {
        final Map<String, String> only = new LinkedHashMap<>();
        for (Map.Entry<String, String> entry : all.entrySet()) {
            if (entry.getKey().startsWith(PREFIX)) only.put(entry.getKey(), entry.getValue());
        }
        return only;
    }

    @Test
    public void chaqueCouleurSemantiqueExisteDansLesDeuxThemes() throws Exception {
        final Map<String, String> light = semantic(colors(res().resolve("values/colors.xml")));
        final Map<String, String> night = semantic(colors(res().resolve("values-night/colors.xml")));

        assertEquals("noms du thème clair et du thème sombre", new TreeSet<>(light.keySet()), new TreeSet<>(night.keySet()));
        assertEquals("rôles attendus", new TreeSet<>(EXPECTED.keySet()), new TreeSet<>(light.keySet()));
    }

    @Test
    public void lesValeursSontCellesDesAnciensThemes() throws Exception {
        final Map<String, String> palette = colors(res().resolve("values/colors.xml"));
        final Map<String, String> night = colors(res().resolve("values-night/colors.xml"));

        for (Map.Entry<String, String[]> entry : EXPECTED.entrySet()) {
            assertEquals(entry.getKey() + " (clair)", entry.getValue()[0], resolve(entry.getKey(), palette, palette));
            assertEquals(entry.getKey() + " (sombre)", entry.getValue()[1], resolve(entry.getKey(), night, palette));
        }
    }

    @Test
    public void toutCeQueLesRessourcesEtLeCodeLisentEstDefini() throws Exception {
        final Map<String, String> light = colors(res().resolve("values/colors.xml"));
        final Map<String, String> night = colors(res().resolve("values-night/colors.xml"));
        final Pattern reference = Pattern.compile("(?:@color/|R\\.color\\.)(" + PREFIX + "[A-Za-z0-9_]+)");

        final List<String> missing = new ArrayList<>();
        for (Path file : sources()) {
            final Matcher matcher = reference.matcher(new String(Files.readAllBytes(file), StandardCharsets.UTF_8));
            while (matcher.find()) {
                final String name = matcher.group(1);
                if (!light.containsKey(name)) missing.add(file.getFileName() + " : " + name + " absente de values/");
                if (!night.containsKey(name)) missing.add(file.getFileName() + " : " + name + " absente de values-night/");
            }
        }
        if (!missing.isEmpty()) fail(String.join("\n", missing));
    }

    @Test
    public void leThemeEstDefiniPourLeClairEtPourLeSombre() throws Exception {
        for (String folder : new String[]{"values", "values-night"}) {
            final Document document = DocumentBuilderFactory.newInstance().newDocumentBuilder()
                    .parse(res().resolve(folder + "/themes.xml").toFile());
            final NodeList styles = document.getElementsByTagName("style");
            boolean found = false;
            for (int i = 0; i < styles.getLength(); i++) {
                final Element style = (Element) styles.item(i);
                if ("Theme.T8".equals(style.getAttribute("name"))) {
                    found = true;
                    assertEquals(folder, "Theme.T8.Base", style.getAttribute("parent"));
                }
            }
            assertTrue("Theme.T8 absent de " + folder, found);
        }
    }

    /** Le contraste WCAG entre deux couleurs #RRGGBB. */
    static double contrast(String first, String second) {
        final double a = luminance(first);
        final double b = luminance(second);
        return (Math.max(a, b) + 0.05) / (Math.min(a, b) + 0.05);
    }

    private static double luminance(String hex) {
        final double[] channel = new double[3];
        for (int i = 0; i < 3; i++) {
            final double v = Integer.parseInt(hex.substring(1 + 2 * i, 3 + 2 * i), 16) / 255.0;
            channel[i] = v <= 0.03928 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4);
        }
        return 0.2126 * channel[0] + 0.7152 * channel[1] + 0.0722 * channel[2];
    }

    @Test
    public void lesTextesDuSombreSeLisentSurLeursFonds() throws Exception {
        final Map<String, String> palette = colors(res().resolve("values/colors.xml"));
        final Map<String, String> night = colors(res().resolve("values-night/colors.xml"));
        final String surface = resolve("t8_surface", night, palette);
        final String background = resolve("t8_background", night, palette);
        final String menu = resolve("t8_menu_background", night, palette);

        final List<String> weak = new ArrayList<>();
        for (String text : new String[]{"t8_on_surface", "t8_text_secondary", "t8_text_info", "t8_text_message",
                "t8_accent", "t8_tab_accent", "t8_tab_accent_strong"}) {
            final String color = resolve(text, night, palette);
            for (String[] ground : new String[][]{{"t8_surface", surface}, {"t8_background", background}}) {
                if (contrast(color, ground[1]) < 4.5) weak.add(text + " sur " + ground[0] + " : " + contrast(color, ground[1]));
            }
        }
        // le texte du tiroir
        if (contrast(resolve("t8_on_surface", night, palette), menu) < 4.5) weak.add("t8_on_surface sur t8_menu_background");
        if (!weak.isEmpty()) fail(String.join(", ", weak));
    }

    /** Une couleur #AARRGGBB (ou #RRGGBB) posée sur un fond opaque #RRGGBB : ce que l'œil en voit, en #RRGGBB. */
    static String over(String color, String backdrop) {
        final String hex = color.substring(1);
        final double alpha = alphaOf(color) / 255.0;
        final String rgb = hex.substring(hex.length() - 6);
        final StringBuilder out = new StringBuilder("#");
        for (int i = 0; i < 3; i++) {
            final int front = Integer.parseInt(rgb.substring(2 * i, 2 * i + 2), 16);
            final int back = Integer.parseInt(backdrop.substring(1 + 2 * i, 3 + 2 * i), 16);
            out.append(String.format("%02X", (int) Math.round(front * alpha + back * (1 - alpha))));
        }
        return out.toString();
    }

    /** L'opacité (0-255) d'une couleur #AARRGGBB ; #RRGGBB est opaque. */
    static int alphaOf(String color) {
        return color.length() == 9 ? Integer.parseInt(color.substring(1, 3), 16) : 255;
    }

    @Test
    public void laSuperpositionEstCalculeeCommeLOeil() {
        assertEquals("#FFFFFF", over("#FFFFFF", "#000000"));
        assertEquals("#000000", over("#00FFFFFF", "#000000"));
        assertEquals("#808080", over("#80FFFFFF", "#000000"));
        assertEquals(204, alphaOf("#CCFFFFFF"));
        assertEquals(255, alphaOf("#FFFFFF"));
    }

    /**
     * Le texte principal garde 4,5:1 sur le verre quoi qu'il y ait derrière, un fond blanc comme un fond noir.
     * Le pire cas dépend du thème (un texte sombre craint le noir, un texte clair le blanc) ; les deux sont
     * essayés dans les deux thèmes.
     */
    @Test
    public void leTextePrincipalSeLitSurLeVerreSurFondBlancOuNoir() throws Exception {
        final Map<String, String> palette = colors(res().resolve("values/colors.xml"));
        final Map<String, String> night = colors(res().resolve("values-night/colors.xml"));
        final List<String> weak = new ArrayList<>();

        for (Object[] theme : new Object[][]{{"clair", palette}, {"sombre", night}}) {
            @SuppressWarnings("unchecked") final Map<String, String> own = (Map<String, String>) theme[1];
            for (String glass : GLASS) {
                for (String backdrop : BACKDROPS) {
                    final String surface = over(resolve(glass, own, palette), backdrop);
                    for (String text : TEXT_ON.getOrDefault(glass, TEXT_BOTH)) {
                        final double ratio = contrast(resolve(text, own, palette), surface);
                        if (ratio < 4.5) weak.add(theme[0] + " : " + text + " sur " + glass + " devant " + backdrop + " : " + ratio);
                    }
                }
            }
        }
        if (!weak.isEmpty()) fail(String.join("\n", weak));
    }

    /**
     * Tous les rôles de texte (le secondaire, les accents, les onglets) sur le verre posé sur le fond de la
     * fenêtre. Pas sur un fond blanc sous un verre sombre : la fenêtre est unie, ce cas n'existe pas.
     */
    @Test
    public void tousLesTextesSeLisentSurLeVerreSurLeFondDeLaFenetre() throws Exception {
        final Map<String, String> palette = colors(res().resolve("values/colors.xml"));
        final Map<String, String> night = colors(res().resolve("values-night/colors.xml"));
        final List<String> weak = new ArrayList<>();

        final String[] lightText = {"t8_on_surface", "t8_text_secondary", "t8_text_info", "t8_text_message"};
        final String[] nightText = {"t8_on_surface", "t8_text_secondary", "t8_text_info", "t8_text_message",
                "t8_accent", "t8_tab_accent", "t8_tab_accent_strong"};
        for (Object[] theme : new Object[][]{{"clair", palette, lightText}, {"sombre", night, nightText}}) {
            @SuppressWarnings("unchecked") final Map<String, String> own = (Map<String, String>) theme[1];
            final String ground = resolve("t8_background", own, palette);
            for (String glass : GLASS) {
                final String surface = over(resolve(glass, own, palette), ground);
                for (String text : (String[]) theme[2]) {
                    final double ratio = contrast(resolve(text, own, palette), surface);
                    if (ratio < 4.5) weak.add(theme[0] + " : " + text + " sur " + glass + " : " + ratio);
                }
            }
        }
        if (!weak.isEmpty()) fail(String.join("\n", weak));
    }

    /** Le texte des bulles de message est noir (item_message_in / item_message_out) : il se lit sur leur rouge. */
    @Test
    public void leTexteNoirSeLitSurLesBullesSurFondBlancOuNoir() throws Exception {
        final Map<String, String> palette = colors(res().resolve("values/colors.xml"));
        final Map<String, String> night = colors(res().resolve("values-night/colors.xml"));
        final List<String> weak = new ArrayList<>();

        for (Object[] theme : new Object[][]{{"clair", palette}, {"sombre", night}}) {
            @SuppressWarnings("unchecked") final Map<String, String> own = (Map<String, String>) theme[1];
            for (String bubble : new String[]{"t8_bubble_own", "t8_bubble_other"}) {
                for (String backdrop : BACKDROPS) {
                    final double ratio = contrast("#000000", over(resolve(bubble, own, palette), backdrop));
                    if (ratio < 4.5) weak.add(theme[0] + " : texte noir sur " + bubble + " devant " + backdrop + " : " + ratio);
                }
            }
        }
        if (!weak.isEmpty()) fail(String.join("\n", weak));
    }

    /** Du verre : translucide ; la bulle flottante, qui se pose sur d'autres applications, presque opaque (92 %). */
    @Test
    public void leVerreEstTranslucideEtLaBulleFlottantePresqueOpaque() throws Exception {
        final Map<String, String> palette = colors(res().resolve("values/colors.xml"));
        final Map<String, String> night = colors(res().resolve("values-night/colors.xml"));

        for (Map<String, String> own : java.util.Arrays.asList(palette, night)) {
            final int screens = alphaOf(resolve("t8_glass", own, palette));
            final int bar = alphaOf(resolve("t8_glass_bar", own, palette));
            final int overlay = alphaOf(resolve("t8_glass_overlay", own, palette));
            assertTrue("les écrans sont translucides", screens < 255 && bar < 255);
            assertEquals("à 80 %", 0xCC, screens);
            assertEquals("à 80 %", 0xCC, bar);
            assertEquals("la bulle flottante à 92 %", 0xEB, overlay);
            assertTrue("la bulle est moins translucide que les écrans", overlay > screens);
            for (String bubble : new String[]{"t8_bubble_own", "t8_bubble_other"}) {
                assertEquals(bubble + " à 90 %", 0xE6, alphaOf(resolve(bubble, own, palette)));
            }
        }
    }

    @Test
    public void leContrasteEstCalculeCommeLeWcag() {
        assertEquals(21.0, contrast("#000000", "#FFFFFF"), 0.01);
        assertEquals(1.0, contrast("#777777", "#777777"), 0.0001);
    }

    @Test
    public void leThemeParentEstUnVraiDayNight() throws Exception {
        final Document document = DocumentBuilderFactory.newInstance().newDocumentBuilder()
                .parse(res().resolve("values/themes.xml").toFile());
        final NodeList styles = document.getElementsByTagName("style");
        for (int i = 0; i < styles.getLength(); i++) {
            final Element style = (Element) styles.item(i);
            if ("Theme.T8.Base".equals(style.getAttribute("name"))) {
                assertEquals("Theme.MaterialComponents.DayNight.NoActionBar.Bridge", style.getAttribute("parent"));
                return;
            }
        }
        fail("Theme.T8.Base absent");
    }

    @Test
    public void aucunDrawableNePoseUnBlancEnDurSousUnTexteDuTheme() throws Exception {
        final Pattern solid = Pattern.compile("<solid\\s+android:color=\"(#[fF]{3,4}|#[fF]{6,8}|@android:color/white|@color/color_White)\"");
        final List<String> found = new ArrayList<>();
        try (Stream<Path> walk = Files.walk(res().resolve("drawable"))) {
            for (Path file : (Iterable<Path>) walk.filter(path -> path.toString().endsWith(".xml"))::iterator) {
                if (solid.matcher(new String(Files.readAllBytes(file), StandardCharsets.UTF_8)).find()) {
                    found.add(file.getFileName().toString());
                }
            }
        }
        // un fond plein blanc reste blanc en sombre ; la surface du thème (t8_surface) est faite pour ça
        if (!found.isEmpty()) fail("fonds blancs en dur : " + found);
    }

    /** Les layouts, les styles, les drawables et les menus (res/) et les sources Java (java/). */
    private static List<Path> sources() throws IOException {
        final List<Path> files = new ArrayList<>();
        final Path main = res().getParent();
        try (Stream<Path> walk = Files.walk(main)) {
            walk.filter(Files::isRegularFile)
                    .filter(path -> path.toString().endsWith(".xml") || path.toString().endsWith(".java"))
                    .forEach(files::add);
        }
        return files;
    }
}

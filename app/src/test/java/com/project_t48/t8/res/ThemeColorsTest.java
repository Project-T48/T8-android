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
    }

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

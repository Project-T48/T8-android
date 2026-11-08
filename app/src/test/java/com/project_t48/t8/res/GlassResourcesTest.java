package com.project_t48.t8.res;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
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
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import javax.xml.parsers.DocumentBuilderFactory;

/**
 * Le verre léger (sans flou) tient à peu de choses : un fond translucide, un liseré, des angles et une élévation
 * qui viennent de jetons. Ce qui le défait est discret : une teinte de layout (backgroundTint) donne sa couleur
 * pleine au fond <em>et</em> au liseré ; un rayon ou une élévation écrits en dur remettent douze valeurs là où il
 * y en a trois. Ces tests lisent les fichiers tels quels ; ils ne disent rien de l'aspect à l'écran.
 */
public class GlassResourcesTest {

    /** Les fonds qui portent eux-mêmes leur couleur translucide et leur liseré. */
    private static final List<String> GLASS = List.of("shadow_type1", "shadow_type2", "shadow_type3", "bg_panel", "bg_bar",
            "bg_panel_overlay", "bg_bar_overlay", "message_friend", "message_creator");

    /** Les formes de verre, dont les angles et le liseré passent par les jetons. */
    private static final List<String> SHAPES = List.of("shadow_type1.xml", "shadow_type2.xml", "shadow_type3.xml",
            "bg_panel.xml", "bg_bar.xml", "bg_panel_overlay.xml", "bg_bar_overlay.xml", "bg_solid.xml",
            "bg_solid_type1.xml", "bg_solid_pill.xml", "message_friend.xml", "message_creator.xml",
            "border_div_action_user_chat.xml");

    private static Path res() {
        for (String candidate : new String[]{"src/main/res", "app/src/main/res"}) {
            final Path path = new File(candidate).toPath();
            if (Files.isDirectory(path)) return path;
        }
        throw new AssertionError("res/ introuvable depuis " + new File(".").getAbsolutePath());
    }

    private static String read(Path file) throws IOException {
        return new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
    }

    private static List<Path> layouts() throws IOException {
        final List<Path> files = new ArrayList<>();
        try (Stream<Path> dirs = Files.list(res())) {
            for (Path dir : (Iterable<Path>) dirs.filter(p -> p.getFileName().toString().startsWith("layout"))::iterator) {
                try (Stream<Path> walk = Files.list(dir)) {
                    walk.filter(p -> p.toString().endsWith(".xml")).forEach(files::add);
                }
            }
        }
        return files;
    }

    // ---- les teintes ----

    /**
     * Une teinte pleine sur un fond de verre en efface la translucidité et le liseré. Reste permise la teinte
     * transparente (un fond que le layout cache). Une couleur pleine voulue se pose sur un fond plein
     * (bg_solid, bg_solid_type1, bg_solid_pill).
     */
    @Test
    public void aucuneTeinteDeLayoutNeRecouvreUnFondDeVerre() throws IOException {
        final Pattern tag = Pattern.compile("<[A-Za-z][^<>]*>", Pattern.DOTALL);
        final Pattern background = Pattern.compile("android:background=\"@drawable/([a-z_0-9]+)\"");
        final Pattern tint = Pattern.compile("android:backgroundTint=\"([^\"]+)\"");
        final List<String> found = new ArrayList<>();

        for (Path file : layouts()) {
            final Matcher tags = tag.matcher(read(file));
            while (tags.find()) {
                final String text = tags.group();
                final Matcher bg = background.matcher(text);
                final Matcher tinted = tint.matcher(text);
                if (!tinted.find()) continue;
                final boolean explicit = bg.find();
                final boolean glass = explicit && GLASS.contains(bg.group(1));
                // le style Widget.T8.Panel pose un fond de verre, sauf si la vue pose le sien (un fond plein)
                final boolean panelStyle = !explicit && text.contains("style=\"@style/Widget.T8.Panel\"");
                if ((glass || panelStyle) && !"@android:color/transparent".equals(tinted.group(1))) {
                    found.add(file.getFileName() + " : " + (glass ? bg.group(1) : "Widget.T8.Panel") + " teinté " + tinted.group(1));
                }
            }
        }
        if (!found.isEmpty()) fail("teintes qui recouvrent un verre :\n" + String.join("\n", found));
    }

    // ---- les jetons ----

    @Test
    public void lesJetonsDeRayonEtDElevationOntLesValeursDecidees() throws Exception {
        final Document document = DocumentBuilderFactory.newInstance().newDocumentBuilder()
                .parse(res().resolve("values/dimens.xml").toFile());
        final NodeList nodes = document.getElementsByTagName("dimen");
        final Map<String, String> dimens = new LinkedHashMap<>();
        for (int i = 0; i < nodes.getLength(); i++) {
            final Element dimen = (Element) nodes.item(i);
            dimens.put(dimen.getAttribute("name"), dimen.getTextContent().trim());
        }

        assertEquals("16dp", dimens.get("radius_card"));
        assertEquals("12dp", dimens.get("radius_panel"));
        assertEquals("16dp", dimens.get("radius_bubble"));
        assertEquals("4dp", dimens.get("radius_bubble_tail"));
        assertEquals("4dp", dimens.get("elevation_card"));
        assertEquals("1dp", dimens.get("stroke_glass"));
    }

    /** Les angles et le liseré des formes de verre viennent des jetons, pas de valeurs écrites en dur. */
    @Test
    public void lesFormesDeVerreLisentLeursAnglesEtLeurLisereDansLesJetons() throws IOException {
        // 300 dp : la pastille, dont l'angle est « tout le rayon possible », pas une valeur de design
        final Pattern literal = Pattern.compile("android:(?:radius|topLeftRadius|topRightRadius|bottomLeftRadius|bottomRightRadius)=\"(?!300dp\")[0-9.]+dp\"");
        final Pattern strokeWidth = Pattern.compile("<stroke[^>]*android:width=\"(?!@dimen/stroke_glass(?:_overlay)?\")[^\"]*\"", Pattern.DOTALL);
        final List<String> found = new ArrayList<>();

        for (String name : SHAPES) {
            final String text = read(res().resolve("drawable").resolve(name));
            if (literal.matcher(text).find()) found.add(name + " : un angle écrit en dur");
            if (strokeWidth.matcher(text).find()) found.add(name + " : un liseré qui n'est pas @dimen/stroke_glass");
        }
        if (!found.isEmpty()) fail(String.join("\n", found));
    }

    /** Une carte n'a qu'une élévation (le 0 d'une carte posée à plat reste permis). */
    @Test
    public void lesCartesNeLisentQueLElevationDuJeton() throws IOException {
        final Pattern literal = Pattern.compile("[a-z_]+:card(?:Max)?Elevation=\"(?!0dp\")[0-9.]+dp\"");
        final List<String> found = new ArrayList<>();
        for (Path file : layouts()) {
            final Matcher matcher = literal.matcher(read(file));
            while (matcher.find()) found.add(file.getFileName() + " : " + matcher.group());
        }
        if (!found.isEmpty()) fail("élévations de carte écrites en dur :\n" + String.join("\n", found));
    }

    // ---- les noms ----

    @Test
    public void lesFondsRenommesOntLeurNouveauNomPartout() throws IOException {
        assertTrue(Files.exists(res().resolve("drawable/bg_panel.xml")));
        assertTrue(Files.exists(res().resolve("drawable/bg_bar.xml")));
        assertFalse(Files.exists(res().resolve("drawable/backround_round.xml")));
        assertFalse(Files.exists(res().resolve("drawable/bar_backround.xml")));

        final List<String> found = new ArrayList<>();
        final Path main = res().getParent();
        try (Stream<Path> walk = Files.walk(main)) {
            for (Path file : (Iterable<Path>) walk.filter(Files::isRegularFile)
                    .filter(p -> p.toString().endsWith(".xml") || p.toString().endsWith(".java"))::iterator) {
                final String text = read(file);
                if (text.contains("@drawable/backround_round") || text.contains("@drawable/bar_backround")
                        || text.contains("R.drawable.backround_round") || text.contains("R.drawable.bar_backround")) {
                    found.add(file.getFileName().toString());
                }
            }
        }
        if (!found.isEmpty()) fail("anciens noms encore référencés : " + found);
    }

    /** Les fonds de verre par leur nom : ce qui est translucide l'est par la couleur, pas par une teinte. */
    @Test
    public void lesFondsDeVerreRemplissentAvecUneCouleurDuTheme() throws IOException {
        for (String name : new String[]{"shadow_type1", "shadow_type2", "shadow_type3", "bg_panel", "bg_bar",
                "bg_panel_overlay", "bg_bar_overlay"}) {
            final String text = read(res().resolve("drawable").resolve(name + ".xml"));
            assertTrue(name + " remplit avec t8_glass*", Pattern.compile("<solid android:color=\"@color/t8_glass(?:_bar|_overlay|_bar_overlay)?\"").matcher(text).find());
            assertTrue(name + " a un liseré", text.contains("@color/t8_glass_stroke"));
        }
    }
}

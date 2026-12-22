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
 * The light glass (without blur) comes down to little: a translucent background, an edge line, corners and an
 * elevation that come from tokens. What undoes it is discreet: a layout tint (backgroundTint) gives its solid colour
 * to the background <em>and</em> to the edge line; a hard-coded radius or elevation brings back twelve values where
 * there are three. These tests read the files as they are; they say nothing of the look on the screen.
 */
public class GlassResourcesTest {

    /** The backgrounds that carry their translucent colour and their edge line themselves. */
    private static final List<String> GLASS = List.of("shadow_type1", "shadow_type2", "bg_panel", "bg_bar",
            "message_friend");

    /** The glass shapes, whose corners and edge line go through the tokens. */
    private static final List<String> SHAPES = List.of("shadow_type1.xml", "shadow_type2.xml",
            "bg_panel.xml", "bg_bar.xml", "bg_solid.xml",
            "bg_solid_type1.xml", "message_friend.xml",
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

    // ---- the tints ----

    /**
     * A solid tint on a glass background erases its translucency and its edge line. The transparent tint stays
     * allowed (a background the layout hides). A solid colour that is wanted is set on a solid background (bg_solid,
     * bg_solid_type1).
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
                // the Widget.T8.Panel style sets a glass background, unless the view sets its own (a solid
                // background)
                final boolean panelStyle = !explicit && text.contains("style=\"@style/Widget.T8.Panel\"");
                if ((glass || panelStyle) && !"@android:color/transparent".equals(tinted.group(1))) {
                    found.add(file.getFileName() + " : " + (glass ? bg.group(1) : "Widget.T8.Panel") + " teinté " + tinted.group(1));
                }
            }
        }
        if (!found.isEmpty()) fail("teintes qui recouvrent un verre :\n" + String.join("\n", found));
    }

    // ---- the tokens ----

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

    /** The corners and the edge line of the glass shapes come from the tokens, not from hard-coded values. */
    @Test
    public void lesFormesDeVerreLisentLeursAnglesEtLeurLisereDansLesJetons() throws IOException {
        // 300 dp: the dot, whose corner is « all the radius possible », not a design value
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

    /** A card has only one elevation (the 0 of a card laid flat stays allowed). */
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

    // ---- the names ----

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

    /** The glass backgrounds by their name: what is translucent is so through the colour, not through a tint. */
    @Test
    public void lesFondsDeVerreRemplissentAvecUneCouleurDuTheme() throws IOException {
        for (String name : new String[]{"shadow_type1", "shadow_type2", "bg_panel", "bg_bar"}) {
            final String text = read(res().resolve("drawable").resolve(name + ".xml"));
            assertTrue(name + " remplit avec t8_glass*", Pattern.compile("<solid android:color=\"@color/t8_glass(?:_bar|_overlay|_bar_overlay)?\"").matcher(text).find());
            assertTrue(name + " a un liseré", text.contains("@color/t8_glass_stroke"));
        }
    }
}

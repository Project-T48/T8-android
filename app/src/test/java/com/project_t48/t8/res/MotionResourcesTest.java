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
 * Les animations de vue (res/anim) : des durées qui viennent de jetons (integers.xml), pas de 700 ou 2000 ms écrits
 * partout ; aucune ne laisse la vue dans un état écrasé ; et aucune ne se charge hors de {@code Motion.load},
 * qui les coupe quand le système a coupé les animations.
 */
public class MotionResourcesTest {

    /** Une durée écrite en dur reste permise en dessous de ce seuil (ms) : le rythme d'une secousse, pas un déplacement. */
    private static final int SHORT_LITERAL_MS = 150;

    /** Les secousses sont une chorégraphie de petites durées et de décalages : elles gardent leurs valeurs. */
    private static boolean choreography(Path file) {
        return file.getFileName().toString().startsWith("vibration_");
    }

    private static Path main() {
        for (String candidate : new String[]{"src/main", "app/src/main"}) {
            final Path path = new File(candidate).toPath();
            if (Files.isDirectory(path.resolve("res"))) return path;
        }
        throw new AssertionError("src/main introuvable depuis " + new File(".").getAbsolutePath());
    }

    private static String read(Path file) throws IOException {
        return new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
    }

    private static List<Path> animations() throws IOException {
        final List<Path> files = new ArrayList<>();
        try (Stream<Path> walk = Files.list(main().resolve("res/anim"))) {
            walk.filter(p -> p.toString().endsWith(".xml")).forEach(files::add);
        }
        return files;
    }

    private static Map<String, Integer> motionTokens() throws Exception {
        final Document document = DocumentBuilderFactory.newInstance().newDocumentBuilder()
                .parse(main().resolve("res/values/integers.xml").toFile());
        final NodeList nodes = document.getElementsByTagName("integer");
        final Map<String, Integer> tokens = new LinkedHashMap<>();
        for (int i = 0; i < nodes.getLength(); i++) {
            final Element integer = (Element) nodes.item(i);
            if (integer.getAttribute("name").startsWith("motion_")) {
                tokens.put(integer.getAttribute("name"), Integer.parseInt(integer.getTextContent().trim()));
            }
        }
        return tokens;
    }

    @Test
    public void lesJetonsDeDureeSontOrdonnesEtLIntroductionDureUneSeconde() throws Exception {
        final Map<String, Integer> tokens = motionTokens();

        assertEquals(150, (int) tokens.get("motion_short"));
        assertEquals(250, (int) tokens.get("motion_medium"));
        assertEquals(350, (int) tokens.get("motion_long"));
        assertTrue(tokens.get("motion_short") < tokens.get("motion_medium") && tokens.get("motion_medium") < tokens.get("motion_long"));
        assertEquals("l'introduction du démarrage, divisée par deux (2 s avant)", 1000, (int) tokens.get("motion_intro"));
    }

    @Test
    public void aucuneAnimationNEcritUneLongueDureeEnDur() throws Exception {
        final Pattern literal = Pattern.compile("android:(duration|startOffset)=\"([0-9]+)\"");
        final List<String> found = new ArrayList<>();

        for (Path file : animations()) {
            if (choreography(file)) continue;
            final Matcher matcher = literal.matcher(read(file));
            while (matcher.find()) {
                if (Integer.parseInt(matcher.group(2)) > SHORT_LITERAL_MS) {
                    found.add(file.getFileName() + " : " + matcher.group());
                }
            }
        }
        if (!found.isEmpty()) fail("durées écrites en dur (utiliser @integer/motion_*) :\n" + String.join("\n", found));
    }

    @Test
    public void aucuneAnimationNeDureAuDelaDUnQuartDeSecondeSaufLIntroduction() throws Exception {
        final Map<String, Integer> tokens = motionTokens();
        final Pattern reference = Pattern.compile("android:(?:duration|startOffset)=\"@integer/(motion_[a-z]+)\"");
        final List<String> found = new ArrayList<>();

        for (Path file : animations()) {
            final Matcher matcher = reference.matcher(read(file));
            while (matcher.find()) {
                final String token = matcher.group(1);
                assertTrue(file.getFileName() + " : " + token + " n'existe pas", tokens.containsKey(token));
                final boolean intro = file.getFileName().toString().equals("fromtop.xml");
                if (tokens.get(token) > 350 && !intro) found.add(file.getFileName() + " : " + token);
            }
        }
        if (!found.isEmpty()) fail("animations trop longues : " + found);
    }

    /** {@code fillAfter} laisse la vue dans l'état d'arrivée : sur un repli, elle restait écrasée. */
    @Test
    public void aucuneAnimationNeGardeLEtatFinalSaufLaSecousseQuiRevientAZero() throws Exception {
        final List<String> found = new ArrayList<>();
        for (Path file : animations()) {
            if (file.getFileName().toString().equals("vibration_ecran.xml")) continue;
            if (read(file).contains("fillAfter=\"true\"")) found.add(file.getFileName().toString());
        }
        if (!found.isEmpty()) fail("fillAfter : " + found);
    }

    /** Les déplacements d'écran et les fondus ont une courbe : ni linéaire par défaut, ni à-coup. */
    @Test
    public void lesDeplacementsEtLesFonduxOntUneCourbe() throws Exception {
        final List<String> found = new ArrayList<>();
        for (String name : new String[]{"enter_by_left", "enter_by_right", "appearance", "fromtop", "slide_down", "slide_up",
                "slide_start", "slide_end"}) {
            if (!read(main().resolve("res/anim/" + name + ".xml")).contains("android:interpolator=\"@android:interpolator/fast_out_")) {
                found.add(name);
            }
        }
        if (!found.isEmpty()) fail("sans courbe Material : " + found);
    }

    /** L'avatar apparaît, il ne disparaît pas ensuite : l'ancienne animation refaisait le fondu à l'envers à 2 s. */
    @Test
    public void lAvatarApparaitSansDisparaitreEnsuite() throws IOException {
        final String text = read(main().resolve("res/anim/appearance.xml"));
        assertEquals("un seul fondu", 1, Pattern.compile("<alpha\\b").matcher(text).results().count());
        assertTrue(text.contains("android:fromAlpha=\"0\""));
        assertTrue(text.contains("android:toAlpha=\"1\""));
        assertFalse(text.contains("startOffset"));
    }

    @Test
    public void laSecousseDEcranNeDeplacePasToutLEcran() throws IOException {
        final Matcher matcher = Pattern.compile("android:toXDelta=\"(-?[0-9.]+)%p\"")
                .matcher(read(main().resolve("res/anim/vibration_ecran.xml")));
        double sum = 0;
        int count = 0;
        while (matcher.find()) {
            final double amplitude = Double.parseDouble(matcher.group(1));
            assertTrue("amplitude " + amplitude + " % : au plus 6 %", Math.abs(amplitude) <= 6);
            sum += amplitude;
            count++;
        }
        assertEquals(5, count);
        assertEquals("la secousse revient à zéro", 0.0, sum, 0.0001);
    }

    // ---- le code ----

    /** Toute animation de vue passe par Motion.load, qui la coupe quand le système a coupé les animations. */
    @Test
    public void toutChargementDAnimationPasseParMotion() throws IOException {
        final List<String> found = new ArrayList<>();
        try (Stream<Path> walk = Files.walk(main().resolve("java"))) {
            for (Path file : (Iterable<Path>) walk.filter(p -> p.toString().endsWith(".java"))::iterator) {
                if (file.getFileName().toString().equals("Motion.java")) continue;
                if (Pattern.compile("(?<![A-Za-z])AnimationUtils\\.loadAnimation\\(").matcher(read(file)).find()) {
                    found.add(file.getFileName().toString());
                }
            }
        }
        if (!found.isEmpty()) fail("AnimationUtils.loadAnimation hors de Motion : " + found);
    }

    /**
     * Every window is a wave window and opens with the fade of the v2 theme (themes_v2.xml): the glass zoom of the
     * dialogs built by hand went with the last of them, the report window (UI v2 part 9).
     */
    @Test
    public void lesFenetresOuvrentEnFonduDuThemeV2() throws IOException {
        final String styles = read(main().resolve("res/values/styles.xml"));
        assertFalse("l'ancien glissement n'est plus utilisé", styles.contains("WindowAnimation.Slide"));
        assertFalse("le zoom de verre des boîtes à la main non plus", styles.contains("WindowAnimation.Glass"));
        assertFalse(Files.exists(main().resolve("res/anim/glass_enter.xml")));
        assertFalse(Files.exists(main().resolve("res/anim/glass_exit.xml")));

        final String dialogs = read(main().resolve("java/com/project_t48/t8/fonction/fonctionT8Dialog.java"));
        assertFalse(dialogs.contains("WindowAnimation_Slide") || dialogs.contains("WindowAnimation_Glass"));
        assertTrue(read(main().resolve("res/values/themes_v2.xml")).contains("@style/WindowAnimation.V2.Fade"));
    }
}

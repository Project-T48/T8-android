package com.project_t48.t8.fonction;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.project_t48.t8.res.TestStrings;

import org.junit.BeforeClass;
import org.junit.Test;

/**
 * Ce qu'on dit à quelqu'un qui vient d'être signalé : le message choisi selon son nombre de
 * signalements, le temps restant accordé, la durée du mode 13ème cercle. Les textes sont ceux de
 * {@code strings.xml} (voir {@link TestStrings}).
 */
public class ReportedTextTest {

    private static StringSource texts;

    private static final String REASON = "En raison d'un possible manquemant au régles de bonne conduite un membre de T8 vous a signalez .";

    @BeforeClass
    public static void load() {
        texts = TestStrings.french();
    }

    @Test
    public void unOuDeuxSignalementsDisentCombienDHeuresIlResteAAttendre() {
        assertEquals(REASON + "\nCeci est votre 1 Signalement\n"
                        + "Pas de souci une erreur peut arriver vous retrouverai tous vos droits dans 23 heures",
                ReportedText.ban(texts, 1, 23));
        assertEquals(REASON + "\nCeci est votre 2 Signalement\n"
                        + "Pas de souci une erreur peut arriver vous retrouverai tous vos droits dans 71 heures",
                ReportedText.ban(texts, 2, 71));
    }

    @Test
    public void leTroisiemeSignalementRappelleQueLeQuatriemeEstDefinitif() {
        assertEquals(REASON + "\nCeci est votre 3 Signalement\n"
                        + "Attention nous vous rappelons que 4 signalement conduis a une inscription definitive dans le 13ème cercle ,"
                        + "vous retrouverai tous vos droits dans 167 heures",
                ReportedText.ban(texts, 3, 167));
    }

    @Test
    public void leQuatriemeSignalementEstDefinitif() {
        final String expected = REASON + "\nTrop tard vous avez obtenue 4 avertissement , vous appartenai desormés au 13ème cercle .";
        assertEquals(expected, ReportedText.ban(texts, 4, 0));
        // au-delà de quatre rien ne change, et le temps restant n'a plus de sens
        assertEquals(expected, ReportedText.ban(texts, 7, 123));
    }

    @Test
    public void leTempsRestantEstAccorde() {
        assertEquals("moins d'une heure", ReportedText.hoursLeft(texts, 0));
        assertEquals("1 heure", ReportedText.hoursLeft(texts, 1));
        assertEquals("2 heures", ReportedText.hoursLeft(texts, 2));
        assertEquals("168 heures", ReportedText.hoursLeft(texts, 168));
    }

    @Test
    public void uneDureeNegativeOuAbsurdeNePlantePas() {
        assertEquals("moins d'une heure", ReportedText.hoursLeft(texts, -5));
        assertEquals("2147483647 heures", ReportedText.hoursLeft(texts, Long.MAX_VALUE));
    }

    @Test
    public void ilFauteMoinsDuneHeureDansLeMessageDeBlocage() {
        assertTrue(ReportedText.ban(texts, 1, 0).endsWith("dans moins d'une heure"));
        assertFalse(ReportedText.ban(texts, 1, 0).contains("0 heure"));
    }

    @Test
    public void laFermetureDitLaDureeDuModeEnJours() {
        assertEquals(REASON + "\nDans 10 secondes l'application redémarrera dans le mode 13ème cercles pour une durée de 1 jour .",
                ReportedText.exit(texts, 24));
        assertEquals(REASON + "\nDans 10 secondes l'application redémarrera dans le mode 13ème cercles pour une durée de 7 jours .",
                ReportedText.exit(texts, 168));
    }

    @Test
    public void laFermetureDefinitiveNeDonnePasDeDuree() {
        assertEquals(REASON + "\nDans 10 secondes l'application redémarrera dans le mode 13ème cercles pour une durée de à vie .",
                ReportedText.exit(texts, -1));
    }
}

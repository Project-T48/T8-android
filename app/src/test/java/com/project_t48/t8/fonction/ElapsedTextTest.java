package com.project_t48.t8.fonction;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.project_t48.t8.res.TestStrings;

import org.junit.BeforeClass;
import org.junit.Test;

/**
 * Le temps écrit en toutes lettres. L'ancien code de {@code fonctionDate} a été comparé à celui-ci
 * sur plus de cinq millions d'instants (chaque seconde sur six jours, puis des pas de sept minutes
 * jusqu'à cinq ans, puis le hasard) : mêmes textes, aux accords (« ans », « jours ») et aux deux fautes
 * (« une heures », « mimute ») près. Les cas ci-dessous gardent les formes qui comptent. Les textes
 * sont ceux de {@code strings.xml} (voir {@link TestStrings}).
 */
public class ElapsedTextTest {

    private static final long NOW = 1_730_000_000_000L;

    private static StringSource texts;

    @BeforeClass
    public static void load() {
        texts = TestStrings.french();
    }

    /** Ce qui s'est écoulé il y a {@code seconds} secondes. */
    private static String ago(long seconds) {
        return ElapsedText.elapsed(texts, NOW - seconds * 1000, false, NOW);
    }

    private static String bucket(long seconds) {
        return ElapsedText.bucket(texts, NOW - seconds * 1000, NOW);
    }

    @Test
    public void moinsDeTrenteSecondesDitQuelquesSecondes() {
        assertEquals("Il y a quelques secondes", ago(0));
        assertEquals("Il y a quelques secondes", ago(29));
    }

    @Test
    public void lesSecondesSeulesPortentLeurUnite() {
        assertEquals("40 sec", ago(40));
    }

    @Test
    public void presDUneMinuteDitUneMinuteEnviron() {
        assertEquals("Il y a 1 minute environ", ago(57));
    }

    @Test
    public void minutesEtSecondes() {
        assertEquals("2 min 05 sec", ago(125));
        assertEquals("12 min 30 sec", ago(12 * 60 + 30));
    }

    @Test
    public void heuresMinutesEtSecondes() {
        assertEquals("2 h 05 min 03 sec", ago(2 * 3600 + 5 * 60 + 3));
        assertEquals("2 h 15 min 30 sec", ago(2 * 3600 + 15 * 60 + 30));
        // heure pleine à la seconde près : les minutes sont écrites seules, comme avant
        assertEquals("2 h 05 ", ago(2 * 3600 + 5 * 60));
    }

    @Test
    public void presDUneHeureEtPresDUnJourSeDisentEnToutesLettres() {
        // les espaces de fin sont ceux de l'ancien code
        assertEquals("Il y a moins d'une heure", ago(55 * 60).trim());
        assertEquals("Il y a moins d'un jour", ago(23 * 3600).trim());
    }

    @Test
    public void lesAnsEtLesJoursSAccordent() {
        assertTrue(ago(86400 + 4 * 3600).startsWith("1 jour4 h"));
        assertTrue(ago(2 * 86400 + 4 * 3600).startsWith("2 jours4 h"));
        assertTrue(ago(31536000L + 4 * 3600).startsWith("1 an"));
        assertTrue(ago(2 * 31536000L + 4 * 3600).startsWith("2 ans"));
    }

    @Test
    public void lesMorceauxSontAccolesCommeAvant() {
        // pas d'espace entre les jours et les heures (ni entre les années et les jours) : l'ancien
        // texte était déjà ainsi ; ce test le dit, pour qu'un changement soit voulu
        assertEquals("3 jours4 h 05 min 06 sec", ago(3 * 86400 + 4 * 3600 + 5 * 60 + 6));
    }

    @Test
    public void unCompteAReboursCompteVersLeFutur() {
        assertEquals("1 min 30 sec", ElapsedText.elapsed(texts, NOW + 90 * 1000, true, NOW));
        assertEquals("40 sec", ElapsedText.elapsed(texts, NOW + 40 * 1000, true, NOW));
    }

    @Test
    public void sansCompteAReboursLePasseEtLeFuturSeDisentPareil() {
        assertEquals(ago(7000), ElapsedText.elapsed(texts, NOW + 7000 * 1000, false, NOW));
    }

    @Test
    public void lesTranchesDisentOuTombeUnInstant() {
        assertEquals("Il y a quelques secondes", bucket(10));
        assertEquals("Il y a 1 minute environ", bucket(57));
        assertEquals("Il y a moins d'une heure", bucket(5 * 60));
        assertEquals("Il y a moins d'un jour", bucket(3 * 3600));
        assertEquals("Il y a moins d'un mois", bucket(3 * 86400));
    }

    /** Bug of 2026-12-01 (« l'erreur temps inconnu »): the holes of the slices said « Temps non spécifié ». */
    @Test
    public void chaqueInstantTombeDansUneTranche() {
        assertEquals("Il y a moins d'un mois", bucket(86400 + 3600));
        assertEquals("Il y a moins d'un jour", bucket(3600 + 60));
        assertEquals("Il y a moins d'une heure", bucket(90));
        assertEquals("Il y a 1 minute environ", bucket(55));
        assertEquals("Il y a plus d'un mois", bucket(40L * 86400));
        for (long seconds = 0; seconds < 3L * 86400; seconds += 7) {
            assertTrue(seconds + " s", !"Temps non spécifié".equals(bucket(seconds)));
        }
        for (long days = 0; days < 4000; days++) {
            assertTrue(days + " j", !"Temps non spécifié".equals(bucket(days * 86400)));
        }
    }

    @Test
    public void seuleUneDateInconnueResteNonSpecifiee() {
        assertEquals("Temps non spécifié", ElapsedText.bucket(texts, 0, NOW));
    }

    @Test
    public void deuxInstantsDeLaMemeTrancheDonnentLaMemeCle() {
        // MessageRowHolder compare ces textes pour savoir si un séparateur de date s'impose
        assertEquals(bucket(3 * 3600), bucket(20 * 3600));
        assertEquals(bucket(3 * 86400), bucket(20 * 86400));
    }

    @Test
    public void laTrancheEtLeTempsEcouleSeDisentPareilQuandCEstLeMemeSens() {
        // la même phrase (« Il y a quelques secondes ») sort des deux, sans faute de frappe
        assertEquals(bucket(10), ago(10));
        assertEquals(bucket(57), ago(57));
    }
}

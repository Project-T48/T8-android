package com.project_t48.t8.fonction;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.project_t48.t8.res.TestStrings;

import org.junit.BeforeClass;
import org.junit.Test;

/**
 * Le temps écrit en toutes lettres. Owner, 2026-12-06: the forms of the old code (glued pieces, trailing spaces,
 * approximate phrases inside a duration, negative countdowns) are gone; the two largest units, « Il y a » or « Dans ».
 * Les textes sont ceux de {@code strings.xml} (voir {@link TestStrings}).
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

    /** Owner, 2026-12-06: « le système de dynamique time est extrêmement buggé ». */
    @Test
    public void theTwoLargestUnitsSpacedWithIlYA() {
        assertEquals("Il y a 40 sec", ago(40));
        assertEquals("Il y a 57 sec", ago(57));
        assertEquals("Il y a 2 min 05 sec", ago(125));
        assertEquals("Il y a 12 min", ago(12 * 60));
        assertEquals("Il y a 2 h 05 min", ago(2 * 3600 + 5 * 60 + 3));
        assertEquals("Il y a 2 h", ago(2 * 3600 + 30));
        assertEquals("Il y a 23 h", ago(23 * 3600));
        assertEquals("Il y a 1 jour 4 h", ago(86400 + 4 * 3600));
        assertEquals("Il y a 3 jours 4 h", ago(3 * 86400 + 4 * 3600 + 5 * 60 + 6));
        assertEquals("Il y a 1 an", ago(31536000L + 4 * 3600));
        assertEquals("Il y a 2 ans 3 jours", ago(2 * 31536000L + 3 * 86400));
    }

    @Test
    public void neverAGluedPieceNorATrailingSpace() {
        for (long seconds = 0; seconds < 3L * 86400; seconds += 37) {
            final String text = ago(seconds);
            assertEquals(seconds + " s", text.trim(), text);
            assertTrue(seconds + " s : " + text, !text.contains("  ") && !text.matches(".*[a-z][0-9].*"));
        }
    }

    @Test
    public void unCompteAReboursCompteVersLeFutur() {
        assertEquals("Dans 1 min 30 sec", ElapsedText.elapsed(texts, NOW + 90 * 1000, true, NOW));
        assertEquals("Dans 40 sec", ElapsedText.elapsed(texts, NOW + 40 * 1000, true, NOW));
        assertEquals("Dans 23 h", ElapsedText.elapsed(texts, NOW + 23 * 3600 * 1000L, true, NOW));
        assertEquals("Dans quelques secondes", ElapsedText.elapsed(texts, NOW + 10 * 1000, true, NOW));
        // passed: never negative numbers
        assertEquals("Maintenant", ElapsedText.elapsed(texts, NOW - 90 * 1000, true, NOW));
    }

    @Test
    public void aDateALittleAheadIsNowAndAnUnknownDateSaysSo() {
        assertEquals("Il y a quelques secondes", ElapsedText.elapsed(texts, NOW + 7000 * 1000, false, NOW));
        assertEquals("Temps non spécifié", ElapsedText.elapsed(texts, 0, false, NOW));
    }

    @Test
    public void theTextIsReadAgainAsOftenAsItChanges() {
        assertEquals(1000, ElapsedText.refreshMs(NOW - 50 * 1000, false, NOW));
        assertEquals(60_000, ElapsedText.refreshMs(NOW - 2 * 3600 * 1000L, false, NOW));
        assertEquals(600_000, ElapsedText.refreshMs(NOW - 3 * 86400 * 1000L, false, NOW));
    }

    @Test
    public void anAgeIsABareDuration() {
        assertEquals("24 ans 120 jours", ElapsedText.duration(texts, 24 * 31536000L + 120 * 86400L + 3600));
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
    }
}

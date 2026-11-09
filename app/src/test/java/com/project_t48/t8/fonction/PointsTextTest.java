package com.project_t48.t8.fonction;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.math.BigDecimal;
import java.util.Locale;

/**
 * Ce qui, dans {@link PointsText}, ne dépend pas des ressources : l'arrondi, le choix du
 * singulier ou du pluriel, et l'écriture du nombre. La phrase elle-même (le {@code <plurals>}) se
 * vérifie à l'écran.
 */
public class PointsTextTest {

    private static String number(float points, Locale locale) {
        return PointsText.number(PointsText.rounded(points), locale);
    }

    private static int quantity(float points) {
        return PointsText.quantity(PointsText.rounded(points));
    }

    @Test
    public void unNombreEntierSEcritSansDecimales() {
        // %s sur un Float donnait « 3.0 »
        assertEquals("3", number(3f, Locale.US));
        assertEquals("0", number(0f, Locale.US));
        assertEquals("12", number(12f, Locale.FRANCE));
    }

    @Test
    public void laVirguleSuitLaLangue() {
        assertEquals("12,5", number(12.5f, Locale.FRANCE));
        assertEquals("12.5", number(12.5f, Locale.US));
    }

    @Test
    public void lesDecimalesSontBornees() {
        // une somme de flottants ne tombe pas toujours juste : 0.1 + 0.2 en double donne 0.30000000000000004
        assertEquals("0.3", number((float) (0.1d + 0.2d), Locale.US));
        assertEquals("1.23", number(1.2345f, Locale.US));
        assertEquals("1.24", number(1.235f, Locale.US));
    }

    @Test
    public void lesMilliersSontGroupesSelonLaLangue() {
        assertEquals("1,234.5", number(1234.5f, Locale.US));
    }

    @Test
    public void unFlottantSeLitComme_ilSEcrit() {
        // 0.1f est stocké 0.100000001490116… ; on écrit ce que l'utilisateur a vu, pas le stockage
        assertEquals(new BigDecimal("0.10"), PointsText.rounded(0.1f));
    }

    @Test
    public void quantiteEstLaPartieEntiere() {
        assertEquals(0, quantity(0f));
        assertEquals(0, quantity(0.5f));
        assertEquals(1, quantity(1f));
        assertEquals(1, quantity(1.5f));
        assertEquals(2, quantity(2f));
        assertEquals(12, quantity(12.5f));
    }

    @Test
    public void lePluriel_seDecideSurLeNombreTelQuIlSEcrit() {
        // 1.999 s'écrit « 2 » : il doit prendre le pluriel de « 2 », pas le singulier de « 1 »
        assertEquals("2", number(1.999f, Locale.US));
        assertEquals(2, quantity(1.999f));
        // et 0.999 s'écrit « 1 »
        assertEquals("1", number(0.999f, Locale.US));
        assertEquals(1, quantity(0.999f));
    }

    @Test
    public void unSoldeNegatifGardeSonSigneEtUneQuantiteEnPositif() {
        assertEquals("-3", number(-3f, Locale.US));
        assertEquals(3, quantity(-3f));
    }

    @Test
    public void unNombreImpossibleComptePourZero() {
        assertEquals("0", number(Float.NaN, Locale.US));
        assertEquals("0", number(Float.POSITIVE_INFINITY, Locale.US));
        assertEquals("0", number(Float.NEGATIVE_INFINITY, Locale.US));
        assertEquals(0, quantity(Float.NaN));
    }

    @Test
    public void unTresGrandNombreNeDepassePasLEntier() {
        assertEquals(Integer.MAX_VALUE, quantity(3.0e20f));
    }

    @Test
    public void theDecimalPointsOfTheServerAreWrittenWithTwoDecimalsAtMost() {
        assertEquals("0.95", PointsText.number(PointsText.rounded(0.95d), Locale.US));
        assertEquals("3.46", PointsText.number(PointsText.rounded(3.456d), Locale.US));
        assertEquals("0,3", PointsText.number(PointsText.rounded(0.1d + 0.2d), Locale.FRANCE));
        assertEquals("-3,5", PointsText.number(PointsText.rounded(-3.5d), Locale.FRANCE));
        assertEquals("0", PointsText.number(PointsText.rounded(Double.NaN), Locale.US));
    }
}

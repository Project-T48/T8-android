package com.project_t48.t8.fonction;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.math.BigDecimal;
import java.util.Locale;

/**
 * What, in {@link PointsText}, does not depend on the resources: the rounding, the choice of the singular or the
 * plural, and the writing of the number. The sentence itself (the {@code <plurals>}) is checked on the screen.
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
        // %s on a Float gave « 3.0 »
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
        // a sum of floats does not always come out right: 0.1 + 0.2 in double gives 0.30000000000000004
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
        // 0.1f is stored as 0.100000001490116…; what the user saw is written, not the storage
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
        // 1.999 is written « 2 »: it must take the plural of « 2 », not the singular of « 1 »
        assertEquals("2", number(1.999f, Locale.US));
        assertEquals(2, quantity(1.999f));
        // and 0.999 is written « 1 »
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

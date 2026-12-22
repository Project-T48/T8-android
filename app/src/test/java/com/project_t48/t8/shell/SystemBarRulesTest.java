package com.project_t48.t8.shell;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import androidx.core.graphics.Insets;

import org.junit.Test;

/**
 * The main screen's rules regarding the system bars: what the content keeps clear of, when, and the colour of the
 * icons.
 */
public class SystemBarRulesTest {

    private static final Insets NONE = Insets.NONE;

    private static void assertPadding(int left, int top, int right, int bottom, Insets actual) {
        assertEquals("left", left, actual.left);
        assertEquals("top", top, actual.top);
        assertEquals("right", right, actual.right);
        assertEquals("bottom", bottom, actual.bottom);
    }

    @Test
    public void sansBarreNiEncocheLeContenuNeBougePas() {
        assertPadding(0, 0, 0, 0, SystemBarRules.contentPadding(NONE, NONE, NONE));
    }

    @Test
    public void leContenuSEcarteDesBarres() {
        // portrait: status bar at the top, gesture bar at the bottom
        final Insets bars = Insets.of(0, 66, 0, 48);
        assertPadding(0, 66, 0, 48, SystemBarRules.contentPadding(bars, NONE, NONE));
    }

    @Test
    public void lesBarresLateralesDuPaysageSontRespectees() {
        // landscape, three-button navigation on the right
        final Insets bars = Insets.of(0, 24, 144, 0);
        assertPadding(0, 24, 144, 0, SystemBarRules.contentPadding(bars, NONE, NONE));
    }

    @Test
    public void lEncocheEtLaBarreDEtatNeSAdditionnentPas() {
        final Insets bars = Insets.of(0, 66, 0, 0);
        // the cutout goes lower than the bar: the cutout counts
        assertPadding(0, 96, 0, 0, SystemBarRules.contentPadding(bars, Insets.of(0, 96, 0, 0), NONE));
        // it fits in the bar: the bar counts
        assertPadding(0, 66, 0, 0, SystemBarRules.contentPadding(bars, Insets.of(0, 40, 0, 0), NONE));
    }

    @Test
    public void lEncocheDuPaysageEcarteLeCote() {
        assertPadding(88, 0, 0, 0, SystemBarRules.contentPadding(NONE, Insets.of(88, 0, 0, 0), NONE));
    }

    @Test
    public void leClavierRecouvreLaBarreDeNavigation() {
        // the keyboard (900) is drawn on top of the gesture bar (48): 900 and not 948
        final Insets bars = Insets.of(0, 66, 0, 48);
        assertPadding(0, 66, 0, 900, SystemBarRules.contentPadding(bars, NONE, Insets.of(0, 0, 0, 900)));
    }

    @Test
    public void unClavierFermeLaisseLaBarreDeNavigation() {
        final Insets bars = Insets.of(0, 66, 0, 48);
        assertPadding(0, 66, 0, 48, SystemBarRules.contentPadding(bars, NONE, NONE));
    }

    @Test
    public void leClavierNEcarteQueLeBas() {
        assertPadding(0, 0, 0, 700, SystemBarRules.contentPadding(NONE, NONE, Insets.of(12, 34, 56, 700)));
    }

    @Test
    public void leBordABordEstImposeAPartirDAndroid15() {
        assertFalse(SystemBarRules.isEdgeToEdgeEnforced(26));
        assertFalse(SystemBarRules.isEdgeToEdgeEnforced(34));
        assertTrue(SystemBarRules.isEdgeToEdgeEnforced(35));
        assertTrue(SystemBarRules.isEdgeToEdgeEnforced(36));
        assertTrue(SystemBarRules.isEdgeToEdgeEnforced(37));
    }
}

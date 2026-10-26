package com.project_t48.t8.shell;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import androidx.core.graphics.Insets;

import org.junit.Test;

/**
 * Les règles de l'écran principal face aux barres système : ce dont le contenu s'écarte, quand, et la
 * couleur des icônes.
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
        // portrait : barre d'état en haut, barre de gestes en bas
        final Insets bars = Insets.of(0, 66, 0, 48);
        assertPadding(0, 66, 0, 48, SystemBarRules.contentPadding(bars, NONE, NONE));
    }

    @Test
    public void lesBarresLateralesDuPaysageSontRespectees() {
        // paysage, navigation à trois boutons à droite
        final Insets bars = Insets.of(0, 24, 144, 0);
        assertPadding(0, 24, 144, 0, SystemBarRules.contentPadding(bars, NONE, NONE));
    }

    @Test
    public void lEncocheEtLaBarreDEtatNeSAdditionnentPas() {
        final Insets bars = Insets.of(0, 66, 0, 0);
        // l'encoche descend plus bas que la barre : c'est elle
        assertPadding(0, 96, 0, 0, SystemBarRules.contentPadding(bars, Insets.of(0, 96, 0, 0), NONE));
        // elle tient dans la barre : c'est la barre
        assertPadding(0, 66, 0, 0, SystemBarRules.contentPadding(bars, Insets.of(0, 40, 0, 0), NONE));
    }

    @Test
    public void lEncocheDuPaysageEcarteLeCote() {
        assertPadding(88, 0, 0, 0, SystemBarRules.contentPadding(NONE, Insets.of(88, 0, 0, 0), NONE));
    }

    @Test
    public void leClavierRecouvreLaBarreDeNavigation() {
        // le clavier (900) est dessiné par-dessus la barre de gestes (48) : 900 et non 948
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

    @Test
    public void lesIconesDesBarresSontSombresSurLeFondBlanc() {
        assertTrue(SystemBarRules.darkBarIcons(false, 0f));
        assertTrue(SystemBarRules.darkBarIcons(true, 0f));
        assertTrue(SystemBarRules.darkBarIcons(true, 0.49f));
    }

    @Test
    public void leTiroirDuThemeSombreFaitPasserLesIconesAuClair() {
        assertFalse(SystemBarRules.darkBarIcons(true, 0.5f));
        assertFalse(SystemBarRules.darkBarIcons(true, 1f));
    }

    @Test
    public void leTiroirDuThemeClairLaisseLesIconesSombres() {
        assertTrue(SystemBarRules.darkBarIcons(false, 0.5f));
        assertTrue(SystemBarRules.darkBarIcons(false, 1f));
    }
}

package com.project_t48.t8.fonction;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.res.Configuration;

import androidx.appcompat.app.AppCompatDelegate;

import org.junit.Test;

/**
 * Les trois choix de thème (suivre le système, clair, sombre) et le mode nuit d'AppCompat.
 */
public class NightModeTest {

    @Test
    public void leThemeSombreDonneLeModeNuit() {
        assertEquals(AppCompatDelegate.MODE_NIGHT_YES, NightMode.modeFor(ThemeChoice.DARK));
    }

    @Test
    public void leThemeClairDonneLeModeJour() {
        assertEquals(AppCompatDelegate.MODE_NIGHT_NO, NightMode.modeFor(ThemeChoice.LIGHT));
    }

    @Test
    public void suivreLeSystemeDonneLeModeSuivreLeSysteme() {
        assertEquals(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM, NightMode.modeFor(ThemeChoice.SYSTEM));
    }

    @Test
    public void lesTroisChoixDonnentTroisModesDifferents() {
        assertEquals(3, java.util.stream.Stream.of(ThemeChoice.values()).map(NightMode::modeFor).distinct().count());
    }

    @Test
    public void unChoixExpliciteIgnoreLeThemeDuSysteme() {
        assertTrue(NightMode.isDark(ThemeChoice.DARK, Configuration.UI_MODE_NIGHT_NO));
        assertFalse(NightMode.isDark(ThemeChoice.LIGHT, Configuration.UI_MODE_NIGHT_YES));
    }

    @Test
    public void suivreLeSystemeEstSombreQuandLeSystemeLEst() {
        assertTrue(NightMode.isDark(ThemeChoice.SYSTEM, Configuration.UI_MODE_NIGHT_YES));
        assertFalse(NightMode.isDark(ThemeChoice.SYSTEM, Configuration.UI_MODE_NIGHT_NO));
        // les autres bits du uiMode (type d'appareil) ne comptent pas
        assertTrue(NightMode.isDark(ThemeChoice.SYSTEM, Configuration.UI_MODE_NIGHT_YES | Configuration.UI_MODE_TYPE_NORMAL));
        assertFalse(NightMode.isDark(ThemeChoice.SYSTEM, Configuration.UI_MODE_NIGHT_UNDEFINED));
    }

    @Test
    public void laConfigurationForceeSuitLeReglage() {
        assertEquals(Configuration.UI_MODE_NIGHT_YES, NightMode.uiModeFor(true));
        assertEquals(Configuration.UI_MODE_NIGHT_NO, NightMode.uiModeFor(false));
    }

    @Test
    public void laConfigurationForceeNeToucheQuAuxBitsNuit() {
        // sans quoi la fusion avec la configuration du contexte de base écraserait le type d'appareil
        final int nightBits = Configuration.UI_MODE_NIGHT_MASK;
        assertEquals(NightMode.uiModeFor(true), NightMode.uiModeFor(true) & nightBits);
        assertEquals(NightMode.uiModeFor(false), NightMode.uiModeFor(false) & nightBits);
    }
}

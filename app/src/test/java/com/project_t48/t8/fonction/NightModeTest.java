package com.project_t48.t8.fonction;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

import android.content.res.Configuration;

import androidx.appcompat.app.AppCompatDelegate;

import org.junit.Test;

/**
 * Le réglage « Design » (vrai = sombre) et le mode nuit d'AppCompat : la correspondance ne doit jamais
 * glisser vers « suivre le système », qui changerait ce que l'utilisateur a choisi.
 */
public class NightModeTest {

    @Test
    public void leThemeSombreDonneLeModeNuit() {
        assertEquals(AppCompatDelegate.MODE_NIGHT_YES, NightMode.modeFor(true));
    }

    @Test
    public void leThemeClairDonneLeModeJour() {
        assertEquals(AppCompatDelegate.MODE_NIGHT_NO, NightMode.modeFor(false));
    }

    @Test
    public void aucunReglageNeSuitLeSysteme() {
        assertNotEquals(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM, NightMode.modeFor(true));
        assertNotEquals(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM, NightMode.modeFor(false));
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

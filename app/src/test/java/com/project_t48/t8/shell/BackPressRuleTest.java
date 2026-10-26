package com.project_t48.t8.shell;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/**
 * Le double appui sur retour : ce qui compte pour un second appui, et ce qui n'en est pas un.
 */
public class BackPressRuleTest {

    @Test
    public void lePremierAppuiNEstJamaisUnSecondAppui() {
        assertFalse(BackPressRule.isSecondPress(BackPressRule.NEVER, 0));
        assertFalse(BackPressRule.isSecondPress(BackPressRule.NEVER, 5_000_000));
    }

    @Test
    public void unAppuiDansLaFenetreEstUnSecondAppui() {
        assertTrue(BackPressRule.isSecondPress(10_000, 10_001));
        assertTrue(BackPressRule.isSecondPress(10_000, 11_999));
    }

    @Test
    public void unAppuiApresLaFenetreAnnonceDeNouveau() {
        // la borne est exclue : deux secondes pleines, c'est trop tard
        assertFalse(BackPressRule.isSecondPress(10_000, 12_000));
        assertFalse(BackPressRule.isSecondPress(10_000, 60_000));
    }

    @Test
    public void unInstantQuiReculeNEstPasUnSecondAppui() {
        // une horloge qui saute en arrière ne doit pas valider un appui
        assertFalse(BackPressRule.isSecondPress(10_000, 9_000));
    }

    @Test
    public void lInstantZeroEstUnVraiInstantEtPasUneAbsence() {
        // elapsedRealtime peut valoir 0 à l'amorçage : seul NEVER dit « jamais »
        assertTrue(BackPressRule.isSecondPress(0, 1_000));
    }
}

package com.project_t48.t8.shell;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/**
 * The double press on back: what counts as a second press, and what is not one.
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
        // the bound is excluded: two full seconds is too late
        assertFalse(BackPressRule.isSecondPress(10_000, 12_000));
        assertFalse(BackPressRule.isSecondPress(10_000, 60_000));
    }

    @Test
    public void unInstantQuiReculeNEstPasUnSecondAppui() {
        // a clock that jumps backwards must not validate a press
        assertFalse(BackPressRule.isSecondPress(10_000, 9_000));
    }

    @Test
    public void lInstantZeroEstUnVraiInstantEtPasUneAbsence() {
        // elapsedRealtime may be 0 at boot: only NEVER says « never »
        assertTrue(BackPressRule.isSecondPress(0, 1_000));
    }
}

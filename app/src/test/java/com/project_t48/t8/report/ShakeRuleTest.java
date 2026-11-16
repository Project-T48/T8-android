package com.project_t48.t8.report;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** A deliberate shake, not a phone that is moved, dropped on a table or shaken again at once. */
public class ShakeRuleTest {

    /** A sample of {@code g} times gravity along one axis. */
    private static boolean at(ShakeRule rule, long ms, double g) {
        return rule.sample(ms, 0f, 0f, (float) (g * 9.80665));
    }

    @Test
    public void twoJoltsCloseTogetherAreAShake() {
        final ShakeRule rule = new ShakeRule();
        assertFalse(at(rule, 0, 1.0));
        assertFalse("the first jolt", at(rule, 100, 3.0));
        assertFalse("still the first jolt", at(rule, 150, 3.2));
        assertFalse(at(rule, 300, 1.0));
        assertTrue("the second jolt", at(rule, 500, 3.0));
    }

    @Test
    public void oneLongJoltOrAPhoneAtRestIsNot() {
        final ShakeRule rule = new ShakeRule();
        for (long ms = 0; ms < 2000; ms += 20) assertFalse(at(rule, ms, 1.0));
        // a drop on a table: one strong jolt made of many samples, each closer than a jolt's length to the previous
        for (long ms = 2000; ms < 2400; ms += 20) assertFalse(at(rule, ms, 4.0));
    }

    @Test
    public void joltsTooFarApartAreNot() {
        final ShakeRule rule = new ShakeRule();
        assertFalse(at(rule, 0, 3.0));
        assertFalse("the window is over: this is a new first jolt", at(rule, ShakeRule.WINDOW_MS + 200, 3.0));
        assertTrue(at(rule, ShakeRule.WINDOW_MS + 600, 3.0));
    }

    @Test
    public void nothingCountsJustAfterAShake() {
        final ShakeRule rule = new ShakeRule();
        at(rule, 0, 3.0);
        assertTrue(at(rule, 400, 3.0));
        assertFalse(at(rule, 800, 3.0));
        assertFalse(at(rule, 1200, 3.0));
        assertFalse(at(rule, 2000, 3.0));
        final long after = 400 + ShakeRule.COOLDOWN_MS;
        assertFalse(at(rule, after, 3.0));
        assertTrue(at(rule, after + 300, 3.0));
    }
}

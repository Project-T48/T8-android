package com.project_t48.t8.fonction;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

import org.junit.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Defect D6 (2026-11-24): every step of the startup sequence has a readable name in its error window. */
public class StartupStepsTest {

    private static final List<String> STEPS =
            List.of("versions", "circles", "news", "reported", "points", "groups", "followed", "sequence");

    @Test
    public void everyStepOfTheSequenceHasItsOwnName() {
        final Set<Integer> labels = new HashSet<>();
        for (String step : STEPS) {
            final int label = StartupSteps.label(step);
            assertNotEquals(step, 0, label);
            labels.add(label);
        }
        assertEquals("one name per step", STEPS.size(), labels.size());
    }

    @Test
    public void anUnknownStepIsShownAsItIs() {
        assertEquals(0, StartupSteps.label("somethingNew"));
        assertEquals(0, StartupSteps.label(null));
    }
}

package com.project_t48.t8.bubble;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** The spring of the bubble going back to its edge (UI v2 part 5, BULLE-V2 C6). */
public class SpringCurveTest {

    @Test
    public void leRessortPartDeZeroEtFinitPile() {
        assertEquals(0f, SpringCurve.at(0f), 0f);
        assertEquals(1f, SpringCurve.at(1f), 0f);
        assertEquals(0f, SpringCurve.at(-1f), 0f);
        assertEquals(1f, SpringCurve.at(2f), 0f);
        assertEquals("presque posé avant la fin", 1f, SpringCurve.at(0.95f), 0.01f);
    }

    @Test
    public void leRessortDepasseDouxUneFois() {
        float max = 0f;
        int crossings = 0;
        float before = 0f;
        for (int i = 1; i <= 1000; i++) {
            final float value = SpringCurve.at(i / 1000f);
            max = Math.max(max, value);
            if (before < 1f && value >= 1f) crossings++;
            before = value;
        }
        assertTrue("dépassement " + max, max > 1f && max < 1.09f);
        assertTrue("traversées " + crossings, crossings >= 1 && crossings <= 3);
    }
}

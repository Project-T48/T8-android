package com.project_t48.t8.fonction;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/**
 * The movement of the typing indicator. The drawing requires a device; the law of the bounce does not.
 */
public class TypingIndicatorViewTest {

    private static final float EPS = 1e-4f;

    @Test
    public void unCarrePartDuSolEtMonteALaMoitieDuTour() {
        assertEquals(0f, TypingIndicatorView.lift(0f, 0, 4), EPS);
        assertEquals(1f, TypingIndicatorView.lift(0.5f, 0, 4), EPS);
    }

    @Test
    public void unCarreRetombeAuSolEnFinDeTour() {
        // the bounce lasts a full round: at the end of the round, the square is resting again
        assertEquals(0f, TypingIndicatorView.lift(1f, 0, 4), EPS);
        assertEquals(TypingIndicatorView.lift(0.3f, 2, 4), TypingIndicatorView.lift(1.3f, 2, 4), EPS);
    }

    @Test
    public void chaqueCarreSuitLePrecedentAUnQuartDeTourDeDistance() {
        for (float phase = 0f; phase < 1f; phase += 0.05f) {
            assertEquals(TypingIndicatorView.lift(phase, 0, 4),
                    TypingIndicatorView.lift(phase + 0.25f, 1, 4), EPS);
            assertEquals(TypingIndicatorView.lift(phase, 0, 4),
                    TypingIndicatorView.lift(phase + 0.75f, 3, 4), EPS);
        }
    }

    @Test
    public void laHauteurResteEntreZeroEtUn() {
        for (int index = 0; index < 4; index++) {
            for (float phase = -1f; phase <= 2f; phase += 0.037f) {
                final float lift = TypingIndicatorView.lift(phase, index, 4);
                assertTrue("phase " + phase + " carré " + index + " : " + lift, lift >= 0f && lift <= 1f + EPS);
            }
        }
    }
}

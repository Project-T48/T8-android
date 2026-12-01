package com.project_t48.t8.design;

import static com.project_t48.t8.design.StepStates.State.CURRENT;
import static com.project_t48.t8.design.StepStates.State.DONE;
import static com.project_t48.t8.design.StepStates.State.FAILED;
import static com.project_t48.t8.design.StepStates.State.PENDING;
import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.util.List;

/** The steps of a long path, as T9's timeline (part 9, « Cartes + étapes cochées »). */
public class StepStatesTest {

    @Test
    public void rienNaCommence() {
        assertEquals(List.of(PENDING, PENDING, PENDING), StepStates.of(3, -1, false, false));
    }

    @Test
    public void lesEtapesAvantSontFaitesCelleEnCoursTourne() {
        assertEquals(List.of(DONE, DONE, CURRENT, PENDING), StepStates.of(4, 2, false, false));
    }

    @Test
    public void uneEtapeEchoueeEstSeuleEnRouge() {
        assertEquals(List.of(DONE, FAILED, PENDING), StepStates.of(3, 1, true, false));
    }

    @Test
    public void unParcoursFiniEstToutCoche() {
        assertEquals(List.of(DONE, DONE), StepStates.of(2, 0, false, true));
        assertEquals(List.of(), StepStates.of(0, 0, false, false));
    }
}

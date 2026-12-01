package com.project_t48.t8.identity;

import static org.junit.Assert.assertEquals;

import com.projectt48.T7.identity.RuinFlow;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

/**
 * The steps on the old master, as T9's timeline (part 9, « Cartes + étapes cochées »): each choice runs the login, the
 * old master learning it was replaced, then its own steps (RuinRun's order); each step finds its line.
 */
public class EmergencyStepsTest {

    private static List<Integer> positions(RuinFlow.Step... steps) {
        final List<Integer> positions = new ArrayList<>();
        for (RuinFlow.Step step : steps) positions.add(EmergencyText.position(step));
        return positions;
    }

    @Test
    public void revenirEnTroisEtapes() {
        assertEquals(List.of(0, 1, 2), positions(RuinFlow.Step.LOGIN, RuinFlow.Step.STATE, RuinFlow.Step.RETURN));
    }

    @Test
    public void laCopieFinaleEnQuatreEtapes() {
        assertEquals(List.of(0, 1, 2, 3), positions(RuinFlow.Step.LOGIN, RuinFlow.Step.STATE, RuinFlow.Step.COPY,
                RuinFlow.Step.RECEIPT));
    }

    @Test
    public void toutEffacerEnTroisEtapes() {
        assertEquals(List.of(0, 1, 2), positions(RuinFlow.Step.LOGIN, RuinFlow.Step.STATE, RuinFlow.Step.DELETE));
    }
}

package com.project_t48.t8.design;

import androidx.annotation.NonNull;

import java.util.ArrayList;
import java.util.List;

/**
 * The state of each step of a long path (HiF INTERFACE-V2-PARTIES.md, part 9; owner, 2026-12-01: « Cartes + étapes
 * cochées »), as T9's timeline: done, the one running, those to come, the one that failed. Pure: tested alone.
 */
public final class StepStates {

    public enum State {DONE, CURRENT, PENDING, FAILED}

    private StepStates() {
    }

    /**
     * The states of {@code count} steps when {@code current} runs (or failed, when {@code failed}); {@code finished}
     * makes them all done. A {@code current} below 0 means nothing started yet.
     */
    @NonNull
    public static List<State> of(int count, int current, boolean failed, boolean finished) {
        final List<State> states = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            if (finished || i < current) states.add(State.DONE);
            else if (i == current) states.add(failed ? State.FAILED : State.CURRENT);
            else states.add(State.PENDING);
        }
        return states;
    }
}

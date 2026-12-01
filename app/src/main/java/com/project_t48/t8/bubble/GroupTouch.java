package com.project_t48.t8.bubble;

import androidx.annotation.NonNull;

/**
 * What a touch on a group of the main server does with the bubble (bug of 2026-12-01, HiF BUGS-2026-12-01.md §2:
 * « la bubble ne s'affiche pas en cliquant sur un groupe, problème lié au click, pas à la bubble »).
 *
 * <p>Before, the touch only changed the group shown behind the closed head (nothing to see); a group not joined yet or
 * a bubble still blocked did nothing, and the answer to the registration then showed the first group; a bubble posed
 * when every followed group was already in the session waited for an answer HiF never sends (T7 sends no empty
 * registration), its head hidden. The service now follows these steps. Pure: tested on the JVM.
 */
public final class GroupTouch {

    private GroupTouch() {
    }

    /** What the service does at once with a group touched. */
    public enum Step {
        /** No bubble: the service starts again, with the group. */
        RESTART_SERVICE,
        /** The bubble is blocked (its registration on the way, or the stream cut): the group waits for the answer. */
        WAIT_FOR_ANSWER,
        /** The group is not joined, or has no key yet: it is registered and waits for the answer. */
        REGISTER_THEN_WAIT,
        /** The group is shown, and the bubble opens on it. */
        SHOW_AND_OPEN,
        /** The group is already the one shown: its messages are read again, and the bubble opens on it. */
        RELOAD_AND_OPEN
    }

    @NonNull
    public static Step of(boolean bubbleLives, boolean joined, boolean keyed, boolean blocked, boolean shown) {
        if (!bubbleLives) return Step.RESTART_SERVICE;
        if (blocked) return Step.WAIT_FOR_ANSWER;
        if (!joined || !keyed) return Step.REGISTER_THEN_WAIT;
        return shown ? Step.RELOAD_AND_OPEN : Step.SHOW_AND_OPEN;
    }

    /** What an answer to the registration does with a group touched while the bubble could not open. */
    public enum Answer {
        /** It is joined now: shown, and the bubble opens on it. */
        OPEN,
        /** Another registration was answered: the group keeps waiting for its own. */
        KEEP,
        /** HiF did not connect it (its state is told): forgotten, the bubble does not open on it. */
        FORGET
    }

    /**
     * @param joinedNow   the group is in the session after this answer
     * @param inAnswer    this answer names the group
     * @param firstAnswer the first answer of the stream (it answers the registration of every group not joined)
     */
    @NonNull
    public static Answer answer(boolean joinedNow, boolean inAnswer, boolean firstAnswer) {
        if (joinedNow) return Answer.OPEN;
        return inAnswer || firstAnswer ? Answer.FORGET : Answer.KEEP;
    }

    /**
     * True when there is nothing to ask of HiF although groups are followed: they are all in the session already, and
     * the bubble shows them without waiting for an answer that will not come.
     */
    public static boolean onlyHeld(int toAsk, int held) {
        return toAsk == 0 && held > 0;
    }
}

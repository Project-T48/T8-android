package com.project_t48.t8.webSocket;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.projectt48.T6.enums.enumRefActionGroupSuivi;
import com.projectt48.T6.model.modelRequestGroupUserWs;

/**
 * What an action on the membership of a private group, told by the stream, means for the connected account (defect D3
 * of the tests of 2026-11-23: the stream told it and T8 did nothing with it).
 *
 * <p>HiF tells the actor, the account aimed at and the creator of the group, on every device of each. The device that
 * acted already applied its action when HiF accepted it; the actor's other devices take its answer to a request. The
 * decision is here, without view or service, and is tested.
 */
public final class PrivateGroupActions {

    /** What the account does with an action it is told of. */
    public enum Outcome {
        /** Nothing to do: its own action, an action on someone else, or an action that is not understood. */
        IGNORE,
        /** Someone asks to enter a group the account created: the request joins « Demandes ». */
        REQUEST_RECEIVED,
        /** The creator accepted the account's request: the group joins « Suivi » and the stream connects it. */
        ACCEPTED,
        /** The account was banished from the group, or taken out of it: the group leaves « Suivi ». */
        EXCLUDED,
        /**
         * The account itself answered a request (accepted, banished, removed), maybe from another device of the same
         * account: its row in « Demandes » takes the answer on every device.
         */
        ANSWERED,
        /**
         * The account left the group, maybe from another of its devices (defect D17 of the tests of 2026-11-25): HiF
         * tells every device, each takes the group out, without a notification.
         */
        LEFT
    }

    private PrivateGroupActions() {
    }

    /**
     * Whether an action that HiF just accepted on a private group is told to the stream: a request (its author asks),
     * or an acceptance, a ban or a removal made on another account (by the creator or the staff). Following one's own
     * group concerns nobody else. The test compared the account aimed at with the creator, so an acceptance or a ban was
     * never told: the member learnt it at the next load only.
     *
     * @param actor  the account acting
     * @param target the account aimed at
     */
    public static boolean announced(@Nullable com.projectt48.T6.enums.enumTypeGroup type,
                                    @Nullable enumRefActionGroupSuivi action,
                                    @Nullable String actor, @Nullable String target) {
        if (type != com.projectt48.T6.enums.enumTypeGroup.Private || action == null) return false;
        if (action == enumRefActionGroupSuivi.request) return true;
        if (actor == null || target == null || actor.equals(target)) return false;
        return action == enumRefActionGroupSuivi.suivi || action == enumRefActionGroupSuivi.banned
                || action == enumRefActionGroupSuivi.delete;
    }

    /**
     * @param me     the connected account
     * @param action what the stream told
     */
    @NonNull
    public static Outcome of(@Nullable String me, @Nullable modelRequestGroupUserWs action) {
        if (me == null || me.isEmpty() || action == null || action.getRefActionGroupSuivi() == null) return Outcome.IGNORE;
        if (action.getIdGroup() == null || action.getIdGroup().isEmpty()) return Outcome.IGNORE;
        final String actor = action.getIdUserCreatorRequest();
        final String target = action.getIdUserInsert();
        if (actor == null || target == null) return Outcome.IGNORE;

        final enumRefActionGroupSuivi kind = action.getRefActionGroupSuivi();
        if (me.equals(actor) && me.equals(target) && kind == enumRefActionGroupSuivi.delete) return Outcome.LEFT;
        if (me.equals(actor)) {
            // its own request needs nothing; its answer to someone else's request reaches its other devices
            final boolean answer = !me.equals(target) && (kind == enumRefActionGroupSuivi.suivi
                    || kind == enumRefActionGroupSuivi.banned || kind == enumRefActionGroupSuivi.delete);
            return answer ? Outcome.ANSWERED : Outcome.IGNORE;
        }
        // a request is its author's own: the account told of it is the creator of the group
        if (kind == enumRefActionGroupSuivi.request) return actor.equals(target) ? Outcome.REQUEST_RECEIVED : Outcome.IGNORE;
        if (!me.equals(target)) return Outcome.IGNORE;
        return switch (kind) {
            case suivi -> Outcome.ACCEPTED;
            case banned, delete -> Outcome.EXCLUDED;
            default -> Outcome.IGNORE;
        };
    }
}

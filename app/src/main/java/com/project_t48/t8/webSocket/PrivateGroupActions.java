package com.project_t48.t8.webSocket;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.projectt48.T6.enums.enumRefActionGroupSuivi;
import com.projectt48.T6.model.modelRequestGroupUserWs;

/**
 * What an action on the membership of a private group, told by the stream, means for the connected account (defect D3
 * of the tests of 2026-11-23: the stream told it and T8 did nothing with it).
 *
 * <p>HiF tells the actor, the account aimed at and the creator of the group. The actor already applied its own action
 * when HiF accepted it: its copy changes nothing. The decision is here, without view or service, and is tested.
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
        EXCLUDED
    }

    private PrivateGroupActions() {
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
        if (actor == null || target == null || me.equals(actor)) return Outcome.IGNORE;

        final enumRefActionGroupSuivi kind = action.getRefActionGroupSuivi();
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

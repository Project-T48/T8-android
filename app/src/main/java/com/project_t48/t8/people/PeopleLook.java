package com.project_t48.t8.people;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.projectt48.T6.enums.enumRequestState;
import com.projectt48.T6.model.modelFollowRequest;
import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelGroupInvitation;

import java.util.ArrayList;
import java.util.List;

/**
 * How T8 shows the people of a HiF, their follows, the invitations into groups and the personal spaces (HiF
 * SUIVIS-ESPACES.md, owner 2026-12-12). Pure.
 */
public final class PeopleLook {

    /** The Logcat tag of the people, the follows, the invitations and the spaces. */
    public static final String TAG = "T8People";

    /** Where a follow stands, from the side of the one who looks. */
    public enum Step {
        /** Nothing yet, or a refusal that no longer blocks: ask (or invite). */
        ASK,
        /** This account asked and waits for the other: it can withdraw. */
        WAITING,
        /** The other account asked: this account accepts or refuses. */
        ANSWER,
        /** The follow is in place: it can be ended. */
        DONE,
        /** This account was refused and waits until {@code retryAt}. */
        WAIT_RETRY
    }

    private PeopleLook() {
    }

    /**
     * Where the follow {@code row} stands for {@code me} ({@code null}: no row).
     *
     * @param now the time of the device, to tell a refusal still blocking from an old one
     */
    @NonNull
    public static Step stepOf(@Nullable modelFollowRequest row, @Nullable String me, long now) {
        if (row == null || row.state() == null || me == null) return Step.ASK;
        final boolean askedByMe = me.equals(row.askedBy());
        return switch (row.state()) {
            case accepted -> Step.DONE;
            case pending -> askedByMe ? Step.WAITING : Step.ANSWER;
            // a refusal blocks only the one who asked, for 7 days (HiF FollowRule)
            case refused -> askedByMe && row.retryAt() > now ? Step.WAIT_RETRY : Step.ASK;
        };
    }

    /** The row where {@code idFollower} follows {@code idFollowed}, {@code null} when there is none. */
    @Nullable
    public static modelFollowRequest row(@NonNull List<modelFollowRequest> rows, @Nullable String idFollower,
                                         @Nullable String idFollowed) {
        if (idFollower == null || idFollowed == null) return null;
        for (modelFollowRequest one : rows) {
            if (one != null && idFollower.equals(one.idFollower()) && idFollowed.equals(one.idFollowed())) return one;
        }
        return null;
    }

    /** The requests that wait for {@code me}'s answer: to follow it, or invitations to follow someone. */
    @NonNull
    public static List<modelFollowRequest> received(@NonNull List<modelFollowRequest> rows, @Nullable String me) {
        final List<modelFollowRequest> found = new ArrayList<>();
        for (modelFollowRequest one : rows) {
            if (one != null && me != null && one.state() == enumRequestState.pending && me.equals(one.answeredBy())) {
                found.add(one);
            }
        }
        return found;
    }

    /** The requests {@code me} sent: waiting, or refused while it must still wait to ask again. */
    @NonNull
    public static List<modelFollowRequest> sent(@NonNull List<modelFollowRequest> rows, @Nullable String me, long now) {
        final List<modelFollowRequest> found = new ArrayList<>();
        for (modelFollowRequest one : rows) {
            if (one == null || me == null || !me.equals(one.askedBy())) continue;
            if (one.state() == enumRequestState.pending
                    || (one.state() == enumRequestState.refused && one.retryAt() > now)) {
                found.add(one);
            }
        }
        return found;
    }

    /** The other account of a follow seen by {@code me}. */
    @Nullable
    public static String other(@NonNull modelFollowRequest row, @Nullable String me) {
        return me != null && me.equals(row.idFollower()) ? row.idFollowed() : row.idFollower();
    }

    /** {@code me} is the one who follows in this row (asks to follow, or is invited to follow). */
    public static boolean iFollow(@NonNull modelFollowRequest row, @Nullable String me) {
        return me != null && me.equals(row.idFollower());
    }

    /** The invitations into groups that wait for {@code me}'s answer. */
    @NonNull
    public static List<modelGroupInvitation> invitationsReceived(@NonNull List<modelGroupInvitation> invitations,
                                                                 @Nullable String me) {
        final List<modelGroupInvitation> found = new ArrayList<>();
        for (modelGroupInvitation one : invitations) {
            if (one != null && me != null && me.equals(one.idTo()) && one.state() == enumRequestState.pending) {
                found.add(one);
            }
        }
        return found;
    }

    /** The invitations {@code me} sent: waiting, or refused while it must still wait to invite again. */
    @NonNull
    public static List<modelGroupInvitation> invitationsSent(@NonNull List<modelGroupInvitation> invitations,
                                                             @Nullable String me, long now) {
        final List<modelGroupInvitation> found = new ArrayList<>();
        for (modelGroupInvitation one : invitations) {
            if (one == null || me == null || !me.equals(one.idFrom())) continue;
            if (one.state() == enumRequestState.pending
                    || (one.state() == enumRequestState.refused && one.retryAt() > now)) {
                found.add(one);
            }
        }
        return found;
    }

    /** Is this group the personal space of {@code me}? */
    public static boolean isOwnSpace(@Nullable modelGroup group, @Nullable String me) {
        return group != null && me != null && group.isSpace() && me.equals(group.getSpaceOf());
    }

    /**
     * The groups {@code me} may invite into: the ones it created, neither a conversation nor a space (a space is
     * entered by asking its owner, owner 2026-12-12).
     */
    @NonNull
    public static List<modelGroup> invitable(@NonNull List<modelGroup> groups, @Nullable String me) {
        final List<modelGroup> found = new ArrayList<>();
        for (modelGroup group : groups) {
            if (group == null || me == null || !me.equals(group.getIdUser())) continue;
            if (group.isConversation() || group.isSpace()) continue;
            found.add(group);
        }
        return found;
    }
}

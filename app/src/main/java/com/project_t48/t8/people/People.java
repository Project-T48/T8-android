package com.project_t48.t8.people;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.snackbar.Snackbar;
import com.project_t48.t8.R;
import com.project_t48.t8.client.t8Call;
import com.project_t48.t8.client.t8Client;
import com.project_t48.t8.conversation.Conversations;
import com.project_t48.t8.design.WaveWindow;
import com.project_t48.t8.fonction.fonctionSnackBarService;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.survey.SurveyViews;
import com.project_t48.t8.webSocket.webSocketHiF;
import com.projectt48.T6.enums.enumRefActionGroupSuivi;
import com.projectt48.T6.model.modelFollowRequest;
import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelGroupInvitation;
import com.projectt48.T7.records.requestOutcome;
import com.projectt48.T7.records.result;
import com.projectt48.T7.records.spaceInfo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Supplier;

/**
 * The people of the main server (HiF SUIVIS-ESPACES.md, owner 2026-12-12): following them, inviting them into a group,
 * and the personal spaces. The follows and the invitations are read here, kept, and told to the screens that listen.
 * Every step goes to Logcat under {@link PeopleLook#TAG}. On the main server only (choice A2 of SUIVIS-ESPACES.md).
 */
public final class People {

    /** Told when the follows or the invitations were read again. */
    public interface Listener {
        void changed(@NonNull List<modelFollowRequest> follows, @NonNull List<modelGroupInvitation> invitations);
    }

    private static volatile List<modelFollowRequest> follows = Collections.emptyList();
    private static volatile List<modelGroupInvitation> invitations = Collections.emptyList();
    private static final List<Listener> LISTENERS = new CopyOnWriteArrayList<>();

    private People() {
    }

    /** Is following or inviting {@code idOther} offered: the main server, and not oneself? */
    public static boolean offered(@NonNull Context context, @Nullable String idOther) {
        final String me = fonctionUserPreferences.getIdUserCurrent();
        return idOther != null && !idOther.isEmpty() && !idOther.equals(me)
                && com.project_t48.t8.chat.ChatServers.of(context).address().isEmpty();
    }

    @NonNull
    public static List<modelFollowRequest> follows() {
        return follows;
    }

    @NonNull
    public static List<modelGroupInvitation> invitations() {
        return invitations;
    }

    public static void listen(@NonNull Listener listener) {
        if (!LISTENERS.contains(listener)) LISTENERS.add(listener);
    }

    public static void unlisten(@NonNull Listener listener) {
        LISTENERS.remove(listener);
    }

    /** Reads the follows and the invitations again on HiF, off the main thread; the listeners are told. */
    public static void reload(@NonNull Context context) {
        final Context app = context.getApplicationContext();
        t8Call.run(() -> {
            final String me = fonctionUserPreferences.getIdUserCurrent();
            if (me == null || me.isEmpty()) return;
            final result<List<modelFollowRequest>> readFollows = t8Client.get(app).people().follows(me);
            if (readFollows.successful() && readFollows.value() != null) {
                follows = Collections.unmodifiableList(new ArrayList<>(readFollows.value()));
            } else {
                Log.w(PeopleLook.TAG, "suivis non relus : " + readFollows.reason());
            }
            final result<List<modelGroupInvitation>> readInvitations = t8Client.get(app).groups().invitations(me);
            if (readInvitations.successful() && readInvitations.value() != null) {
                invitations = Collections.unmodifiableList(new ArrayList<>(readInvitations.value()));
            } else {
                Log.w(PeopleLook.TAG, "invitations non relues : " + readInvitations.reason());
            }
            Log.i(PeopleLook.TAG, "relus : " + follows.size() + " suivi(s), " + invitations.size() + " invitation(s)");
            for (Listener listener : LISTENERS) listener.changed(follows, invitations);
        });
    }

    // ---- following

    /** {@code me} asks to follow {@code idOther}. */
    public static void askToFollow(@NonNull Context context, @NonNull String idOther) {
        final String me = fonctionUserPreferences.getIdUserCurrent();
        follow(context, "demander à suivre " + idOther, idOther,
                () -> t8Client.get(context.getApplicationContext()).people().askToFollow(me, idOther));
    }

    /** {@code me} invites {@code idOther} to follow it. */
    public static void inviteToFollow(@NonNull Context context, @NonNull String idOther) {
        final String me = fonctionUserPreferences.getIdUserCurrent();
        follow(context, "inviter " + idOther + " à me suivre", idOther,
                () -> t8Client.get(context.getApplicationContext()).people().inviteToFollow(me, idOther));
    }

    public static void accept(@NonNull Context context, @NonNull modelFollowRequest row) {
        final String me = fonctionUserPreferences.getIdUserCurrent();
        follow(context, "accepter le suivi", PeopleLook.other(row, me),
                () -> t8Client.get(context.getApplicationContext()).people().accept(me, row));
    }

    public static void refuse(@NonNull Context context, @NonNull modelFollowRequest row) {
        final String me = fonctionUserPreferences.getIdUserCurrent();
        follow(context, "refuser le suivi", PeopleLook.other(row, me),
                () -> t8Client.get(context.getApplicationContext()).people().refuse(me, row));
    }

    public static void withdraw(@NonNull Context context, @NonNull modelFollowRequest row) {
        final String me = fonctionUserPreferences.getIdUserCurrent();
        follow(context, "retirer la demande de suivi", PeopleLook.other(row, me),
                () -> t8Client.get(context.getApplicationContext()).people().withdraw(me, row));
    }

    /** Ends an accepted follow, after a confirmation: stop following, or remove a follower. */
    public static void end(@NonNull Context context, @NonNull modelFollowRequest row) {
        final String me = fonctionUserPreferences.getIdUserCurrent();
        final String other = PeopleLook.other(row, me);
        final String name = Conversations.nameOf(other);
        final WaveWindow window = WaveWindow.create(context)
                .title(PeopleLook.iFollow(row, me) ? R.string.people_unfollow : R.string.people_remove_follower)
                .message(context.getString(PeopleLook.iFollow(row, me) ? R.string.people_unfollow_message
                        : R.string.people_remove_follower_message, name));
        window.action(R.string.people_cancel, WaveWindow.Kind.NEUTRAL, null);
        window.action(PeopleLook.iFollow(row, me) ? R.string.people_unfollow : R.string.people_remove_follower,
                WaveWindow.Kind.DESTRUCTIVE, dialog -> {
                    dialog.dismiss();
                    follow(context, "arrêter le suivi", other,
                            () -> t8Client.get(context.getApplicationContext()).people().end(me, row));
                });
        window.show("fin d'un suivi");
    }

    private static void follow(@NonNull Context context, @NonNull String what, @Nullable String idOther,
                               @NonNull Supplier<result<requestOutcome>> call) {
        Log.i(PeopleLook.TAG, what);
        final Context app = context.getApplicationContext();
        t8Call.run(() -> {
            final result<requestOutcome> done = call.get();
            if (!done.successful() || done.value() == null) {
                Log.w(PeopleLook.TAG, what + " impossible : " + done.reason());
                say(context, context.getString(R.string.error_text_url_server));
                return;
            }
            Log.i(PeopleLook.TAG, what + " : " + done.value().outcome());
            say(context, followText(context, done.value(), Conversations.nameOf(idOther)));
            reload(app);
        });
    }

    // ---- invitations into groups

    /**
     * « Inviter dans un groupe »: the groups this account created, one line each; the one touched invites
     * {@code idOther}. Says so when there is none.
     */
    public static void chooseGroup(@NonNull Context context, @NonNull String idOther) {
        final String me = fonctionUserPreferences.getIdUserCurrent();
        final List<modelGroup> mine = PeopleLook.invitable(
                fonctionUserPreferences.getListModelGroupByRequest(enumRefActionGroupSuivi.suivi), me);
        if (mine.isEmpty()) {
            say(context, context.getString(R.string.people_invite_no_group));
            return;
        }
        final WaveWindow sheet = WaveWindow.sheet(context).title(context.getString(R.string.people_invite_choose,
                Conversations.nameOf(idOther)));
        for (modelGroup group : mine) {
            sheet.action(group.getName() == null ? group.getIdGroup() : group.getName(), WaveWindow.Kind.NEUTRAL,
                    dialog -> {
                        dialog.dismiss();
                        invite(context, group.getIdGroup(), idOther);
                    });
        }
        sheet.action(R.string.people_cancel, WaveWindow.Kind.NEUTRAL, null);
        sheet.show("inviter dans un groupe");
    }

    public static void invite(@NonNull Context context, @NonNull String idGroup, @NonNull String idTo) {
        final String me = fonctionUserPreferences.getIdUserCurrent();
        invitation(context, "inviter " + idTo + " dans " + idGroup, idTo, null,
                () -> t8Client.get(context.getApplicationContext()).groups().invite(me, idGroup, idTo));
    }

    /** Accepts an invitation received: the group joins « Suivi » and opens. */
    public static void acceptInvitation(@NonNull Context context, @NonNull modelGroupInvitation invitation) {
        final String me = fonctionUserPreferences.getIdUserCurrent();
        invitation(context, "accepter l'invitation dans " + invitation.idGroup(), invitation.idFrom(),
                invitation.idGroup(),
                () -> t8Client.get(context.getApplicationContext()).groups().acceptInvitation(me, invitation.idGroup()));
    }

    public static void refuseInvitation(@NonNull Context context, @NonNull modelGroupInvitation invitation) {
        final String me = fonctionUserPreferences.getIdUserCurrent();
        invitation(context, "refuser l'invitation dans " + invitation.idGroup(), invitation.idFrom(), null,
                () -> t8Client.get(context.getApplicationContext()).groups().refuseInvitation(me, invitation.idGroup()));
    }

    public static void withdrawInvitation(@NonNull Context context, @NonNull modelGroupInvitation invitation) {
        final String me = fonctionUserPreferences.getIdUserCurrent();
        invitation(context, "retirer l'invitation de " + invitation.idTo(), invitation.idTo(), null,
                () -> t8Client.get(context.getApplicationContext()).groups().withdrawInvitation(me,
                        invitation.idGroup(), invitation.idTo()));
    }

    /**
     * @param joined the group to open when the answer says this account is now a member, {@code null} otherwise
     */
    private static void invitation(@NonNull Context context, @NonNull String what, @Nullable String idOther,
                                   @Nullable String joined, @NonNull Supplier<result<requestOutcome>> call) {
        Log.i(PeopleLook.TAG, what);
        final Context app = context.getApplicationContext();
        t8Call.run(() -> {
            final result<requestOutcome> done = call.get();
            if (!done.successful() || done.value() == null) {
                Log.w(PeopleLook.TAG, what + " impossible : " + done.reason());
                say(context, context.getString(R.string.error_text_url_server));
                return;
            }
            final requestOutcome outcome = done.value();
            Log.i(PeopleLook.TAG, what + " : " + outcome.outcome());
            if (joined != null && outcome.isDone()) {
                final modelGroup group = webSocketHiF.conversationJoined(app, joined);
                if (group != null) onMain(() -> Conversations.openInBubble(context, group));
            } else {
                say(context, invitationText(context, outcome, Conversations.nameOf(idOther)));
            }
            reload(app);
        });
    }

    // ---- personal spaces

    /**
     * Opens the space of {@code idOwner} (HiF creates it at the first call): in the bubble for its owner and its
     * members; otherwise a window offers to ask its owner to enter, or says the request waits.
     */
    public static void openSpace(@NonNull Context context, @NonNull String idOwner) {
        final Context app = context.getApplicationContext();
        final String me = fonctionUserPreferences.getIdUserCurrent();
        Log.i(PeopleLook.TAG, "ouvrir l'espace de " + idOwner);
        t8Call.run(() -> {
            final result<spaceInfo> read = t8Client.get(app).groups().space(me, idOwner);
            if (!read.successful() || read.value() == null) {
                Log.w(PeopleLook.TAG, "espace de " + idOwner + " illisible : " + read.reason());
                say(context, context.getString(switch (read.reason() == null ? "" : read.reason()) {
                    case "none" -> R.string.people_unknown_account;
                    // in the 13th circle only the account's own space opens (HiF UNDERGROUND.md §6.4)
                    case "circle13" -> R.string.circle13_refused;
                    default -> R.string.error_text_url_server;
                }));
                return;
            }
            final spaceInfo space = read.value();
            Log.i(PeopleLook.TAG, "espace " + space.idGroup() + " : « " + space.membership() + " »"
                    + (space.created() ? ", créé maintenant" : ""));
            if (space.isMember()) {
                final modelGroup group = webSocketHiF.conversationJoined(app, space.idGroup());
                if (group != null) onMain(() -> Conversations.openInBubble(context, group));
                else say(context, context.getString(R.string.error_text_url_server));
            } else {
                onMain(() -> offerToEnter(context, space));
            }
        });
    }

    /** The space of someone else: ask its owner to enter, or the request already waits. */
    private static void offerToEnter(@NonNull Context context, @NonNull spaceInfo space) {
        final String name = Conversations.nameOf(space.idOwner());
        final WaveWindow window = WaveWindow.create(context).title(context.getString(R.string.people_space_of, name));
        if (space.isAsking()) {
            window.message(context.getString(R.string.people_space_asked, name));
            window.action(R.string.close, WaveWindow.Kind.NEUTRAL, null);
        } else if ("banned".equals(space.membership())) {
            window.message(context.getString(R.string.people_space_banned, name));
            window.action(R.string.close, WaveWindow.Kind.NEUTRAL, null);
        } else {
            window.message(context.getString(R.string.people_space_enter_message, name));
            window.action(R.string.people_cancel, WaveWindow.Kind.NEUTRAL, null);
            window.action(R.string.people_space_enter, WaveWindow.Kind.MAIN, dialog -> {
                dialog.dismiss();
                askToEnter(context, space);
            });
        }
        window.show("espace d'un autre compte");
    }

    private static void askToEnter(@NonNull Context context, @NonNull spaceInfo space) {
        final Context app = context.getApplicationContext();
        final String me = fonctionUserPreferences.getIdUserCurrent();
        Log.i(PeopleLook.TAG, "demander à entrer dans l'espace " + space.idGroup());
        t8Call.run(() -> {
            // the request to enter a private group, as from the search (HiF decides: a space is private)
            final result<String> asked = t8Client.get(app).groups().membershipAction(space.idGroup(), me, me,
                    enumRefActionGroupSuivi.request, System.currentTimeMillis());
            Log.i(PeopleLook.TAG, "demande d'entrée dans " + space.idGroup() + " : "
                    + (asked.successful() ? asked.value() : "échec " + asked.reason()));
            say(context, asked.successful()
                    ? context.getString(R.string.people_space_asked, Conversations.nameOf(space.idOwner()))
                    : context.getString(R.string.error_text_url_server));
        });
    }

    // ---- what the screens share

    /**
     * The choices about {@code idOther} in a bottom panel: follow (or where the request stands), invite to follow,
     * invite into a group, see the space.
     */
    public static void actions(@NonNull Context context, @NonNull String idOther) {
        final String me = fonctionUserPreferences.getIdUserCurrent();
        final long now = System.currentTimeMillis();
        final List<modelFollowRequest> rows = follows;
        final modelFollowRequest iFollow = PeopleLook.row(rows, me, idOther);
        final modelFollowRequest followsMe = PeopleLook.row(rows, idOther, me);
        final WaveWindow sheet = WaveWindow.sheet(context).title(Conversations.nameOf(idOther));
        addFollowAction(context, sheet, idOther, iFollow, PeopleLook.stepOf(iFollow, me, now), true);
        addFollowAction(context, sheet, idOther, followsMe, PeopleLook.stepOf(followsMe, me, now), false);
        sheet.action(R.string.people_invite_group, WaveWindow.Kind.NEUTRAL, dialog -> {
            dialog.dismiss();
            chooseGroup(context, idOther);
        });
        sheet.action(R.string.people_see_space, WaveWindow.Kind.NEUTRAL, dialog -> {
            dialog.dismiss();
            openSpace(context, idOther);
        });
        sheet.action(R.string.close, WaveWindow.Kind.NEUTRAL, null);
        sheet.show("actions sur une personne");
    }

    /**
     * The action of one direction of a follow.
     *
     * @param following {@code true} for « me follows them », {@code false} for « they follow me »
     */
    private static void addFollowAction(@NonNull Context context, @NonNull WaveWindow sheet, @NonNull String idOther,
                                        @Nullable modelFollowRequest row, @NonNull PeopleLook.Step step,
                                        boolean following) {
        switch (step) {
            case ASK -> sheet.action(following ? R.string.people_follow : R.string.people_invite_follow,
                    WaveWindow.Kind.MAIN, dialog -> {
                        dialog.dismiss();
                        if (following) askToFollow(context, idOther);
                        else inviteToFollow(context, idOther);
                    });
            case WAITING -> sheet.action(following ? R.string.people_follow_withdraw : R.string.people_invite_withdraw,
                    WaveWindow.Kind.NEUTRAL, dialog -> {
                        dialog.dismiss();
                        if (row != null) withdraw(context, row);
                    });
            case ANSWER -> {
                sheet.action(following ? R.string.people_accept_invite_follow : R.string.people_accept_follower,
                        WaveWindow.Kind.MAIN, dialog -> {
                            dialog.dismiss();
                            if (row != null) accept(context, row);
                        });
                sheet.action(R.string.people_refuse, WaveWindow.Kind.NEUTRAL, dialog -> {
                    dialog.dismiss();
                    if (row != null) refuse(context, row);
                });
            }
            case DONE -> sheet.action(following ? R.string.people_unfollow : R.string.people_remove_follower,
                    WaveWindow.Kind.NEUTRAL, dialog -> {
                        dialog.dismiss();
                        if (row != null) end(context, row);
                    });
            case WAIT_RETRY -> sheet.action(context.getString(R.string.people_wait_retry_short,
                    SurveyViews.date(row == null ? 0 : row.retryAt())), WaveWindow.Kind.NEUTRAL, null);
        }
    }

    /** What HiF's answer to a follow means, in a short sentence. */
    @NonNull
    static String followText(@NonNull Context context, @NonNull requestOutcome outcome, @NonNull String name) {
        return switch (outcome.outcome()) {
            case "asked" -> context.getString(R.string.people_follow_asked, name);
            case "alreadyAsked" -> context.getString(R.string.people_follow_already_asked, name);
            case "accepted", "following" -> context.getString(R.string.people_follow_accepted, name);
            case "waitRetry" -> context.getString(R.string.people_wait_retry, SurveyViews.date(outcome.retryAt()));
            case "busy" -> context.getString(R.string.people_busy, SurveyViews.date(outcome.retryAt()));
            case "refused" -> context.getString(R.string.people_follow_refused);
            case "withdrawn" -> context.getString(R.string.people_follow_withdrawn);
            case "ended" -> context.getString(R.string.people_follow_ended);
            case "none" -> context.getString(R.string.people_request_gone);
            case "self" -> context.getString(R.string.people_self);
            case "circle13" -> context.getString(R.string.circle13_refused);
            default -> context.getString(R.string.people_unknown_account);
        };
    }

    /** What HiF's answer to an invitation into a group means, in a short sentence. */
    @NonNull
    static String invitationText(@NonNull Context context, @NonNull requestOutcome outcome, @NonNull String name) {
        return switch (outcome.outcome()) {
            case "invited" -> context.getString(R.string.people_invitation_sent, name);
            case "alreadyInvited" -> context.getString(R.string.people_invitation_already_sent, name);
            case "accepted", "member" -> context.getString(R.string.people_invitation_accepted, name);
            case "banned" -> context.getString(R.string.people_invitation_banned, name);
            case "waitRetry" -> context.getString(R.string.people_wait_retry, SurveyViews.date(outcome.retryAt()));
            case "busy" -> context.getString(R.string.people_busy, SurveyViews.date(outcome.retryAt()));
            case "refused" -> context.getString(R.string.people_invitation_refused);
            case "withdrawn" -> context.getString(R.string.people_invitation_withdrawn);
            case "notCreator" -> context.getString(R.string.people_invitation_not_creator);
            case "full" -> context.getString(R.string.people_invitation_full);
            case "level" -> context.getString(R.string.people_invitation_level, name);
            case "none" -> context.getString(R.string.people_request_gone);
            case "self" -> context.getString(R.string.people_self);
            case "circle13" -> context.getString(R.string.circle13_refused);
            case "groupFrozen" -> context.getString(R.string.group_frozen_refused);
            default -> context.getString(R.string.people_unknown_account);
        };
    }

    static void say(@NonNull Context context, @NonNull String text) {
        onMain(() -> fonctionSnackBarService.make(context, text, Snackbar.LENGTH_LONG).show());
    }

    static void onMain(@NonNull Runnable run) {
        new Handler(Looper.getMainLooper()).post(run);
    }
}

package com.project_t48.t8.webSocket;

import com.project_t48.t8.exclusion.ExclusionLine;
import com.project_t48.t8.exclusion.ExclusionHistory;
import com.projectt48.T7.temple.GroupActions;
import android.annotation.SuppressLint;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

import com.project_t48.t8.R;
import com.project_t48.t8.T8Context;
import com.project_t48.t8.client.t8Client;
import com.project_t48.t8.enumClass.enumRefKeyCommon;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.interfaces.interfaceActionFragmentGroup;
import com.projectt48.T6.enums.enumRefActionGroupSuivi;
import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelRequestGroup;
import com.projectt48.T6.model.modelRequestGroupUserWs;
import com.projectt48.T6.model.modelUserWs;
import com.projectt48.T7.records.followedGroups;
import com.projectt48.T7.records.result;

import java.util.ArrayList;
import java.util.List;

/**
 * Applies an action on the membership of a private group that the stream told (defect D3 of the tests of 2026-11-23):
 * the creator sees a request arrive in « Demandes », the requester sees the group join « Suivi » when accepted, a member
 * banished or taken out sees it leave. Each comes with a notification. T7's {@link GroupActions#told} decides.
 */
final class PrivateGroupActionHandler {

    private static final String TAG = "PrivateGroupAction";
    // the channel of its sort (HiF INTERFACE-V2-PARTIES.md §16, part 10)
    private static final String CHANNEL = com.project_t48.t8.notify.T8Channel.of(
            com.project_t48.t8.notify.T8Channel.Kind.GROUP_REQUEST).id();

    private PrivateGroupActionHandler() {
    }

    /**
     * Called on the thread of the stream; what has to ask HiF goes to another thread.
     *
     * @param fragment the groups screen, {@code null} when it is not shown: the preferences keep the change for it
     */
    static void handle(@NonNull Context context, @Nullable modelRequestGroupUserWs action,
                       @Nullable interfaceActionFragmentGroup fragment) {
        final String me = fonctionUserPreferences.getIdUserCurrent();
        final GroupActions.Told outcome = GroupActions.told(me, action);
        if (outcome == GroupActions.Told.IGNORE) return;
        Log.i(TAG, outcome + " pour le groupe " + action.getIdGroup());
        final Context app = context.getApplicationContext();
        switch (outcome) {
            case REQUEST_RECEIVED -> com.project_t48.t8.client.t8Call.run(() -> {
                knowGroup(app, me, action.getIdGroup());
                requestReceived(app, action, fragment);
            });
            case ACCEPTED -> com.project_t48.t8.client.t8Call.run(() -> accepted(app, me, action.getIdGroup(), fragment));
            case EXCLUDED -> excluded(app, me, action, fragment);
            case ANSWERED -> answered(action, fragment);
            case LEFT -> webSocketHiF.groupLeft(action.getIdGroup());
            default -> {
            }
        }
    }

    private static void requestReceived(@NonNull Context app, @NonNull modelRequestGroupUserWs action,
                                        @Nullable interfaceActionFragmentGroup fragment) {
        final modelRequestGroup request = tie(action.getIdGroup(), action.getIdUserInsert(), enumRefActionGroupSuivi.request);
        fonctionUserPreferences.updateRequestGroup(request);
        if (fragment != null) fragment.requestReceived(request);
        final String requester = userName(action.getIdUserInsert());
        notify(app, action.getIdGroup() + action.getIdUserInsert(),
                app.getString(R.string.group_request_notification_title, shown(app, groupName(action.getIdGroup()))),
                requester.isEmpty() ? app.getString(R.string.group_request_notification_someone)
                        : app.getString(R.string.group_request_notification_text, requester));
    }

    /**
     * Blocking: a request to a group this device does not keep (created before T8 beta91, or on a device that missed its
     * announcement) reads the account's groups again on HiF, so that the row shows the group and its buttons (defect D11
     * of the tests of 2026-11-24: an empty row at the creator's).
     */
    private static void knowGroup(@NonNull Context app, @NonNull String me, @NonNull String idGroup) {
        for (modelGroup known : fonctionUserPreferences.getGroupByType(enumRefKeyCommon.All)) {
            if (idGroup.equals(known.getIdGroup())) return;
        }
        final result<followedGroups> followed = t8Client.get(app).groups().followedBy(me);
        if (!followed.successful() || followed.value() == null) {
            Log.w(TAG, "groupe de la demande inconnu ici et non relu : " + followed.reason());
            return;
        }
        for (modelGroup candidate : followed.value().groups()) {
            if (candidate != null && idGroup.equals(candidate.getIdGroup())) {
                Log.i(TAG, "groupe de la demande relu sur HiF : " + idGroup);
                webSocketHiF.groupCreated(candidate);
                return;
            }
        }
        Log.w(TAG, "groupe de la demande absent des groupes du compte : " + idGroup);
    }

    /** Blocking: the group is read again on HiF, with the ties, which are HiF's. */
    private static void accepted(@NonNull Context app, @NonNull String me, @NonNull String idGroup,
                                 @Nullable interfaceActionFragmentGroup fragment) {
        final modelGroup group = joined(app, me, idGroup, fragment);
        notify(app, idGroup, app.getString(R.string.group_accepted_notification_title,
                shown(app, group != null && group.getName() != null ? group.getName() : groupName(idGroup))),
                app.getString(R.string.group_accepted_notification_text));
    }

    /**
     * Blocking: the account is now a member of {@code idGroup} (a private group accepted, or a conversation between two
     * accounts accepted, HiF CONVERSATIONS.md): the group and the ties are read again on HiF, the group is kept, shown
     * by the groups screen and connected by the stream.
     *
     * @return the group as HiF gave it, {@code null} when it could not be read
     */
    @Nullable
    static modelGroup joined(@NonNull Context app, @NonNull String me, @NonNull String idGroup,
                             @Nullable interfaceActionFragmentGroup fragment) {
        final result<followedGroups> followed = t8Client.get(app).groups().followedBy(me);
        modelGroup group = null;
        if (followed.successful() && followed.value() != null) {
            for (modelGroup candidate : followed.value().groups()) {
                if (candidate != null && idGroup.equals(candidate.getIdGroup())) group = candidate;
            }
            fonctionUserPreferences.setRequestGroup(new ArrayList<>(followed.value().requests()));
        } else {
            Log.w(TAG, "groupe accepté non relu : " + followed.reason());
            fonctionUserPreferences.updateRequestGroup(tie(idGroup, me, enumRefActionGroupSuivi.suivi));
        }
        if (group != null) {
            final modelGroup joined = group;
            fonctionUserPreferences.modifyGroupList(enumRefKeyCommon.All, stored -> {
                for (modelGroup known : stored) {
                    if (idGroup.equals(known.getIdGroup())) return null;
                }
                stored.add(joined);
                return stored;
            });
            if (fragment != null) {
                fragment.groupJoined(joined);
                // the waiting request shown in « Demandes » (D10) takes the answer
                fragment.requestAnswered(tie(idGroup, me, enumRefActionGroupSuivi.suivi));
            }
            // the stream connects the group, as for a group followed from the list
            webSocketHiF.sendMsgRegisteredGroup(new ArrayList<>(List.of(joined)));
        }
        return group;
    }

    private static void excluded(@NonNull Context app, @NonNull String me, @NonNull modelRequestGroupUserWs action,
                                 @Nullable interfaceActionFragmentGroup fragment) {
        final String idGroup = action.getIdGroup();
        // read before the group leaves the session
        final String name = shown(app, groupName(idGroup));
        final String by = action.getIdUserCreatorRequest();
        final String creator = creatorOf(idGroup);
        fonctionUserPreferences.updateRequestGroup(tie(idGroup, me, action.getRefActionGroupSuivi()));
        // defect D13: the keys are no longer replaced as a whole at each registration, the key leaves with the group
        if (fonctionUserPreferences.forgetCommonKey(idGroup)) Log.i(TAG, "exclu du groupe, sa clé est oubliée : " + idGroup);
        // out of the bubble too, as for a departure (defect D17): the pane kept showing the group
        webSocketHiF.takeOutOfBubble(idGroup);
        if (fragment != null) fragment.groupLeft(idGroup);
        // by whom (owner, 2026-12-23): the name may have to be asked to HiF, not on the thread of the stream
        com.project_t48.t8.client.t8Call.run(() -> {
            final ExclusionLine line = ExclusionLine.of(com.project_t48.t8.fonction.StringSource.of(app),
                    action.getRefActionGroupSuivi(), name, nameAsked(app, by), creator == null ? null : creator.equals(by),
                    action.getReason());
            tellExclusion(app, idGroup, line);
            ExclusionHistory.markSeen(app);
        });
    }

    /** The notification of a ban or a removal: it opens the history. */
    static void tellExclusion(@NonNull Context app, @NonNull String idGroup, @NonNull ExclusionLine line) {
        notify(app, idGroup, line.title(), line.text(), com.project_t48.t8.exclusion.activityExclusions.intent(app)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
    }

    /** Who created this group, {@code null} when the application does not know the group. */
    @Nullable
    private static String creatorOf(@NonNull String idGroup) {
        for (enumRefKeyCommon list : new enumRefKeyCommon[]{enumRefKeyCommon.All, enumRefKeyCommon.Private}) {
            for (modelGroup known : fonctionUserPreferences.getGroupByType(list)) {
                if (idGroup.equals(known.getIdGroup()) && known.getIdUser() != null) return known.getIdUser();
            }
        }
        return null;
    }

    /** Blocking: the name of an account, asked to HiF when the application does not know it; empty without an answer. */
    @NonNull
    private static String nameAsked(@NonNull Context app, @Nullable String idUser) {
        final String known = userName(idUser);
        if (idUser == null || !known.isEmpty()) return known;
        final result<List<modelUserWs>> read = t8Client.get(app).users().profiles(List.of(idUser));
        if (!read.successful() || read.value() == null) {
            Log.w(TAG, "nom de l'auteur de l'exclusion non lu : " + read.reason());
            return "";
        }
        for (modelUserWs user : read.value()) {
            if (user != null && idUser.equals(user.getIdUser()) && user.getName() != null) return user.getName();
        }
        return "";
    }

    /** The account's own answer, perhaps given on another of its devices: the request row takes it, no notification. */
    private static void answered(@NonNull modelRequestGroupUserWs action, @Nullable interfaceActionFragmentGroup fragment) {
        final modelRequestGroup answer = tie(action.getIdGroup(), action.getIdUserInsert(), action.getRefActionGroupSuivi());
        fonctionUserPreferences.updateRequestGroup(answer);
        if (fragment != null) fragment.requestAnswered(answer);
    }

    @NonNull
    private static modelRequestGroup tie(@NonNull String idGroup, @NonNull String idUser,
                                         @NonNull enumRefActionGroupSuivi kind) {
        final modelRequestGroup tie = new modelRequestGroup();
        tie.setIdGroup(idGroup);
        tie.setIdUserRequest(idUser);
        tie.setRefActionGroupSuivi(kind);
        tie.setDateRequest(System.currentTimeMillis());
        return tie;
    }

    /** A name to show: the group's, or « un groupe privé » when the application does not know it. */
    @NonNull
    private static String shown(@NonNull Context app, @NonNull String name) {
        return name.isEmpty() ? app.getString(R.string.group_notification_unknown_name) : name;
    }

    /** The group's name when the application knows the group, empty otherwise. */
    @NonNull
    private static String groupName(@Nullable String idGroup) {
        if (idGroup == null) return "";
        try {
            final modelGroup connected = T8Context.session().groups().get(idGroup);
            if (connected != null && connected.getName() != null) return connected.getName();
        } catch (RuntimeException noSession) {
            // no session: the lists kept
        }
        for (enumRefKeyCommon list : new enumRefKeyCommon[]{enumRefKeyCommon.All, enumRefKeyCommon.Private}) {
            for (modelGroup known : fonctionUserPreferences.getGroupByType(list)) {
                if (idGroup.equals(known.getIdGroup()) && known.getName() != null) return known.getName();
            }
        }
        return "";
    }

    /** The account's name when the application knows it already; asked for the next time otherwise. */
    @NonNull
    private static String userName(@Nullable String idUser) {
        if (idUser == null) return "";
        try {
            final modelUserWs user = T8Context.session().users().peek(idUser);
            if (user != null && user.getName() != null && !user.getName().isEmpty()) return user.getName();
            T8Context.session().users().request(List.of(idUser));
        } catch (RuntimeException noSession) {
            // no session open: the generic sentence
        }
        return "";
    }

    private static void notify(@NonNull Context app, @NonNull String id, @NonNull String title, @NonNull String text) {
        notify(app, id, title, text, app.getPackageManager().getLaunchIntentForPackage(app.getPackageName()));
    }

    @SuppressLint("MissingPermission")
    private static void notify(@NonNull Context app, @NonNull String id, @NonNull String title, @NonNull String text,
                               @Nullable Intent open) {
        final NotificationManagerCompat manager = NotificationManagerCompat.from(app);
        if (!manager.areNotificationsEnabled()) return;
        com.project_t48.t8.notify.Channels.id(app, com.project_t48.t8.notify.T8Channel.Kind.GROUP_REQUEST);
        final NotificationCompat.Builder builder = new NotificationCompat.Builder(app, CHANNEL)
                .setSmallIcon(R.drawable.question_answer)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(text))
                .setAutoCancel(true);
        if (open != null) {
            builder.setContentIntent(PendingIntent.getActivity(app, id.hashCode(), open,
                    PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
        }
        manager.notify(CHANNEL, id.hashCode(), builder.build());
    }
}

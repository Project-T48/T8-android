package com.project_t48.t8.people;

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
import com.project_t48.t8.conversation.Conversations;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.notify.Channels;
import com.project_t48.t8.notify.T8Channel;
import com.projectt48.T6.enums.enumRequestState;
import com.projectt48.T6.model.modelFollowRequest;
import com.projectt48.T6.model.modelFollowedGroup;
import com.projectt48.T6.model.modelGroupInvitation;

/**
 * The alerts of the people (HiF SUIVIS-ESPACES.md, owner 2026-12-12), on the channel of the requests:
 * <ul>
 *   <li>{@code followRequest}: someone asks to follow this account, or invites it to follow them; or the other account
 *   accepted — « Demandes » reads them again;</li>
 *   <li>{@code groupInvitation}: a creator invites this account into a group; or the one invited accepted;</li>
 *   <li>{@code followedGroup}: an account followed created a group (filed in the Alerts too).</li>
 * </ul>
 */
public final class PeopleNotices {

    private static final String CHANNEL = T8Channel.of(T8Channel.Kind.GROUP_REQUEST).id();

    private PeopleNotices() {
    }

    public static void follow(@NonNull Context context, @Nullable modelFollowRequest row) {
        if (row == null || row.state() == null || row.askedBy() == null) return;
        final Context app = context.getApplicationContext();
        final String me = fonctionUserPreferences.getIdUserCurrent();
        final String other = PeopleLook.other(row, me);
        final String name = Conversations.nameOf(other);
        if (row.state() == enumRequestState.pending && me.equals(row.answeredBy())) {
            Log.i(PeopleLook.TAG, "demande de suivi reçue de " + other);
            notify(app, "follow:" + other, PeopleLook.iFollow(row, me)
                    ? app.getString(R.string.people_notification_invite_follow, name)
                    : app.getString(R.string.people_notification_ask_follow, name),
                    app.getString(R.string.people_notification_answer));
        } else if (row.state() == enumRequestState.accepted && me.equals(row.askedBy())) {
            Log.i(PeopleLook.TAG, "suivi accepté par " + other);
            notify(app, "follow:" + other, PeopleLook.iFollow(row, me)
                    ? app.getString(R.string.people_notification_follow_accepted, name)
                    : app.getString(R.string.people_notification_follower_accepted, name), "");
        }
        People.reload(app);
    }

    public static void invitation(@NonNull Context context, @Nullable modelGroupInvitation invitation) {
        if (invitation == null || invitation.state() == null || invitation.idGroup() == null) return;
        final Context app = context.getApplicationContext();
        final String me = fonctionUserPreferences.getIdUserCurrent();
        final String group = invitation.groupName() == null ? "" : invitation.groupName();
        if (invitation.state() == enumRequestState.pending && me.equals(invitation.idTo())) {
            Log.i(PeopleLook.TAG, "invitation reçue dans " + invitation.idGroup() + " de " + invitation.idFrom());
            notify(app, "invitation:" + invitation.idGroup(), app.getString(R.string.people_notification_invited,
                            Conversations.nameOf(invitation.idFrom()), group),
                    app.getString(R.string.people_notification_answer));
        } else if (invitation.state() == enumRequestState.accepted && me.equals(invitation.idFrom())) {
            Log.i(PeopleLook.TAG, "invitation dans " + invitation.idGroup() + " acceptée par " + invitation.idTo());
            notify(app, "invitation:" + invitation.idGroup() + ":" + invitation.idTo(),
                    app.getString(R.string.people_notification_invitation_accepted,
                            Conversations.nameOf(invitation.idTo()), group), "");
        }
        People.reload(app);
    }

    public static void followedGroup(@NonNull Context context, @Nullable modelFollowedGroup created) {
        if (created == null || created.idGroup() == null) return;
        // a weak alert: declined with « Recevoir les alertes faibles » or its page of Alerts
        if (!com.project_t48.t8.alerts.AppAlertInbox.receives(com.projectt48.T6.enums.enumAlertType.followedGroup)) return;
        final Context app = context.getApplicationContext();
        Log.i(PeopleLook.TAG, "nouveau groupe " + created.idGroup() + " de " + created.idCreator());
        notify(app, "followedGroup:" + created.idGroup(),
                app.getString(R.string.people_notification_new_group, Conversations.nameOf(created.idCreator())),
                created.name() == null ? "" : created.name());
    }

    @SuppressLint("MissingPermission")
    private static void notify(@NonNull Context app, @NonNull String id, @NonNull String title, @NonNull String text) {
        final NotificationManagerCompat manager = NotificationManagerCompat.from(app);
        if (!manager.areNotificationsEnabled()) return;
        Channels.id(app, T8Channel.Kind.GROUP_REQUEST);
        final NotificationCompat.Builder builder = new NotificationCompat.Builder(app, CHANNEL)
                .setSmallIcon(R.drawable.message_friend)
                .setContentTitle(title)
                .setAutoCancel(true);
        if (!text.isEmpty()) builder.setContentText(text);
        final Intent open = app.getPackageManager().getLaunchIntentForPackage(app.getPackageName());
        if (open != null) {
            builder.setContentIntent(PendingIntent.getActivity(app, id.hashCode(), open,
                    PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
        }
        manager.notify("people", id.hashCode(), builder.build());
    }
}

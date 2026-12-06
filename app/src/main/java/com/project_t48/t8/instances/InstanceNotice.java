package com.project_t48.t8.instances;

import android.annotation.SuppressLint;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

import com.project_t48.t8.R;
import com.project_t48.t8.alerts.AlertText;
import com.projectt48.T7.herald.HeraldAlert;
import com.project_t48.t8.fonction.StringSource;
import com.projectt48.T6.model.modelAlert;
import com.projectt48.T7.chat.TempleKey;

/**
 * The notification of an alert of a favourite instance (HiF APRES-TESTS.md §21): what the Alerts section says of it,
 * with the instance it comes from; touching it opens that instance in « Autres instances ». One per alert, keyed by
 * (address, id).
 */
public final class InstanceNotice {

    // the channel of its sort (HiF INTERFACE-V2-PARTIES.md §16, part 10)
    static final String CHANNEL = com.project_t48.t8.notify.T8Channel.of(
            com.project_t48.t8.notify.T8Channel.Kind.INSTANCE_MESSAGE).id();

    private InstanceNotice() {
    }

    /** The title of the notification: the instance, then what the alert says. */
    @NonNull
    static String title(@NonNull String server, @NonNull AlertText.Line line) {
        return InstanceIdentityView.title(server) + " · " + line.title();
    }

    public static void show(@NonNull Context context, @NonNull String server, @NonNull modelAlert alert) {
        final Context app = context.getApplicationContext();
        final HeraldAlert filed = HeraldAlert.of(alert, server);
        // the members of another instance: their names as that instance gave them, never this phone's main directory
        final AlertText.Line line = AlertText.line(StringSource.of(app), filed, System.currentTimeMillis(),
                idUser -> AppInstances.name(server, idUser));
        notify(app, server, null, filed.id(), title(server, line), line.detail(), null, false);
    }

    /** The title of a message notification: the instance, then the group. */
    @NonNull
    static String messageTitle(@NonNull String server, @Nullable String groupName) {
        final String instance = InstanceIdentityView.title(server);
        return groupName == null || groupName.isEmpty() ? instance : instance + " · " + groupName;
    }

    /** A new message of a group of a favourite: one notification per group, the next replacing it. */
    public static void message(@NonNull Context context, @NonNull String server, @Nullable String idGroup,
                               @Nullable String groupName, @NonNull String author, @Nullable String text) {
        message(context, server, idGroup, groupName, author, text, false);
    }

    /** The same; {@code quiet}: it only corrects the one shown (the author's name learnt since), without alerting. */
    public static void message(@NonNull Context context, @NonNull String server, @Nullable String idGroup,
                               @Nullable String groupName, @NonNull String author, @Nullable String text,
                               boolean quiet) {
        if (idGroup == null) return;
        final Context app = context.getApplicationContext();
        final String who = author.isEmpty() ? app.getString(R.string.instance_message_someone) : author;
        final String group = groupName == null || groupName.isEmpty() ? idGroup : groupName;
        notify(app, server, idGroup, TempleKey.of(server, idGroup), messageTitle(server, groupName),
                app.getString(R.string.group_event_new_message, who, group), text, quiet);
    }

    @SuppressLint("MissingPermission")
    private static void notify(@NonNull Context app, @NonNull String server, @Nullable String idGroup, @NonNull String id,
                               @NonNull String title, @NonNull String text, @Nullable String more, boolean quiet) {
        final NotificationManagerCompat manager = NotificationManagerCompat.from(app);
        if (!manager.areNotificationsEnabled()) {
            android.util.Log.w(com.project_t48.t8.notify.DeliveryCheck.TAG, "notification de " + server
                    + " non montrée : notifications de T8 coupées dans Android");
            return;
        }
        com.project_t48.t8.notify.Channels.id(app, com.project_t48.t8.notify.T8Channel.Kind.INSTANCE_MESSAGE);
        final Intent open = activityInstanceContent.intent(app, server, idGroup).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        final NotificationCompat.Builder builder = new NotificationCompat.Builder(app, CHANNEL)
                .setSmallIcon(R.drawable.message_friend)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(more == null || more.isEmpty() ? text
                        : text + "\n" + more))
                .setAutoCancel(true)
                .setCategory(NotificationCompat.CATEGORY_MESSAGE)
                .setOnlyAlertOnce(quiet)
                .setContentIntent(PendingIntent.getActivity(app, id.hashCode(), open,
                        PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
        manager.notify(CHANNEL, id.hashCode(), builder.build());
    }
}

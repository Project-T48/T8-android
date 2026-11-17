package com.project_t48.t8.instances;

import android.annotation.SuppressLint;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

import com.project_t48.t8.R;
import com.project_t48.t8.alerts.AlertText;
import com.project_t48.t8.alerts.InboxAlert;
import com.project_t48.t8.fonction.StringSource;
import com.projectt48.T6.model.modelAlert;

/**
 * The notification of an alert of a favourite instance (HiF APRES-TESTS.md §21): what the Alerts section says of it,
 * with the instance it comes from; touching it opens that instance in « Autres instances ». One per alert, keyed by
 * (address, id).
 */
public final class InstanceNotice {

    static final String CHANNEL = "instances";

    private InstanceNotice() {
    }

    /** The title of the notification: the instance, then what the alert says. */
    @NonNull
    static String title(@NonNull String server, @NonNull AlertText.Line line) {
        return InstanceChoices.label(server) + " · " + line.title();
    }

    public static void show(@NonNull Context context, @NonNull String server, @NonNull modelAlert alert) {
        final Context app = context.getApplicationContext();
        final InboxAlert filed = InboxAlert.of(alert, server);
        // the members of another instance are not in this phone's directory: the generic sentence
        final AlertText.Line line = AlertText.line(StringSource.of(app), filed, System.currentTimeMillis(), idUser -> "");
        notify(app, server, filed.id(), title(server, line), line.detail());
    }

    @SuppressLint("MissingPermission")
    private static void notify(@NonNull Context app, @NonNull String server, @NonNull String id, @NonNull String title,
                               @NonNull String text) {
        final NotificationManagerCompat manager = NotificationManagerCompat.from(app);
        if (!manager.areNotificationsEnabled()) return;
        final NotificationManager system = app.getSystemService(NotificationManager.class);
        if (system != null && system.getNotificationChannel(CHANNEL) == null) {
            system.createNotificationChannel(new NotificationChannel(CHANNEL,
                    app.getString(R.string.notification_channel_instances), NotificationManager.IMPORTANCE_DEFAULT));
        }
        final Intent open = activityInstanceContent.intent(app, server).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        final NotificationCompat.Builder builder = new NotificationCompat.Builder(app, CHANNEL)
                .setSmallIcon(R.drawable.message_friend)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(text))
                .setAutoCancel(true)
                .setContentIntent(PendingIntent.getActivity(app, id.hashCode(), open,
                        PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
        manager.notify(CHANNEL, id.hashCode(), builder.build());
    }
}

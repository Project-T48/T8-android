package com.project_t48.t8.event;

import android.annotation.SuppressLint;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

import com.project_t48.t8.R;
import com.project_t48.t8.survey.SurveyViews;
import com.projectt48.T6.model.modelEventReminder;

/**
 * The reminder of an event, received as a weak alert ({@code eventReminder}, HiF APRES-TESTS.md §1): shown as a
 * notification of its own channel, which the user may silence in Android's settings.
 */
public final class EventNotifications {

    static final String CHANNEL = "event_reminders";

    private EventNotifications() {
    }

    /** Shows the reminder; nothing when notifications are off or the reminder is empty. */
    public static void show(@NonNull Context context, @Nullable modelEventReminder reminder) {
        notify(context, reminder, false);
    }

    /** The account waited for a place and now has it (alert {@code eventPlace}, owner, 2026-11-14). */
    public static void showPlace(@NonNull Context context, @Nullable modelEventReminder place) {
        notify(context, place, true);
    }

    @SuppressLint("MissingPermission")
    private static void notify(@NonNull Context context, @Nullable modelEventReminder reminder, boolean place) {
        if (reminder == null || reminder.idEvent() == null) return;
        final Context app = context.getApplicationContext();
        final NotificationManagerCompat manager = NotificationManagerCompat.from(app);
        if (!manager.areNotificationsEnabled()) return;
        final NotificationManager system = app.getSystemService(NotificationManager.class);
        if (system != null && system.getNotificationChannel(CHANNEL) == null) {
            system.createNotificationChannel(new NotificationChannel(CHANNEL,
                    app.getString(R.string.notification_channel_events), NotificationManager.IMPORTANCE_DEFAULT));
        }
        final NotificationCompat.Builder builder = new NotificationCompat.Builder(app, CHANNEL)
                .setSmallIcon(R.drawable.question_answer)
                .setContentTitle(place
                        ? app.getString(R.string.event_place_notification_title, reminder.title() == null ? "" : reminder.title())
                        : app.getString(R.string.event_reminder_notification_title, reminder.title() == null ? "" : reminder.title()))
                .setContentText(app.getString(R.string.event_reminder_notification_text, SurveyViews.date(reminder.startsAt())))
                .setAutoCancel(true);
        final Intent open = app.getPackageManager().getLaunchIntentForPackage(app.getPackageName());
        if (open != null) {
            builder.setContentIntent(PendingIntent.getActivity(app, reminder.idEvent().hashCode(), open,
                    PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
        }
        manager.notify(place ? CHANNEL + ".place" : CHANNEL, reminder.idEvent().hashCode(), builder.build());
    }
}

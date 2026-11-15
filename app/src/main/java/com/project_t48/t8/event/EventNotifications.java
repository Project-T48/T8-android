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
import com.project_t48.t8.T8Context;
import com.project_t48.t8.survey.SurveyViews;
import com.projectt48.T6.enums.enumEventRegistration;
import com.projectt48.T6.model.modelEventReminder;
import com.projectt48.T6.model.modelEventRequest;
import com.projectt48.T6.model.modelUserWs;

import java.util.List;

/**
 * The notifications of the events, received as weak alerts (HiF CARTE.md §4), in a channel of their own the user may
 * silence in Android's settings: the reminder an hour before the start ({@code eventReminder}), a member asking to
 * register to an event of this account ({@code eventRequest}), the organiser's answer ({@code eventDecision}).
 */
public final class EventNotifications {

    static final String CHANNEL = "event_reminders";

    private EventNotifications() {
    }

    /** The reminder; nothing when notifications are off or the reminder is empty. */
    public static void show(@NonNull Context context, @Nullable modelEventReminder reminder) {
        if (reminder == null || reminder.idEvent() == null) return;
        final Context app = context.getApplicationContext();
        notify(app, CHANNEL, reminder.idEvent(),
                app.getString(R.string.event_reminder_notification_title, text(reminder.title())),
                app.getString(R.string.event_reminder_notification_text, SurveyViews.date(reminder.startsAt())));
    }

    /** A member asks to register: the organiser answers in the event's screen (CARTE.md §4.3). */
    public static void showRequest(@NonNull Context context, @Nullable modelEventRequest request) {
        if (request == null || request.idEvent() == null) return;
        final Context app = context.getApplicationContext();
        final String name = name(request.idUser());
        notify(app, CHANNEL + ".request", request.idEvent() + request.idUser(),
                app.getString(R.string.event_request_notification_title, text(request.title())),
                name.isEmpty() ? app.getString(R.string.event_request_notification_someone)
                        : app.getString(R.string.event_request_notification_text, name));
    }

    /** The organiser's answer: accepted, or refused (a registrant taken back is refused too). */
    public static void showDecision(@NonNull Context context, @Nullable modelEventRequest decision) {
        if (decision == null || decision.idEvent() == null || decision.state() == null) return;
        final Context app = context.getApplicationContext();
        final boolean accepted = decision.state() == enumEventRegistration.accepted;
        notify(app, CHANNEL + ".decision", decision.idEvent(),
                app.getString(accepted ? R.string.event_accepted_notification_title
                        : R.string.event_refused_notification_title, text(decision.title())),
                app.getString(R.string.event_reminder_notification_text, SurveyViews.date(decision.startsAt())));
    }

    @NonNull
    private static String text(@Nullable String value) {
        return value == null ? "" : value;
    }

    /** The member's name when the application knows it already; asked for the next time otherwise. */
    @NonNull
    private static String name(@Nullable String idUser) {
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

    @SuppressLint("MissingPermission")
    private static void notify(@NonNull Context app, @NonNull String tag, @NonNull String id, @NonNull String title,
                               @NonNull String text) {
        final NotificationManagerCompat manager = NotificationManagerCompat.from(app);
        if (!manager.areNotificationsEnabled()) return;
        final NotificationManager system = app.getSystemService(NotificationManager.class);
        if (system != null && system.getNotificationChannel(CHANNEL) == null) {
            system.createNotificationChannel(new NotificationChannel(CHANNEL,
                    app.getString(R.string.notification_channel_events), NotificationManager.IMPORTANCE_DEFAULT));
        }
        final NotificationCompat.Builder builder = new NotificationCompat.Builder(app, CHANNEL)
                .setSmallIcon(R.drawable.question_answer)
                .setContentTitle(title)
                .setContentText(text)
                .setAutoCancel(true);
        final Intent open = app.getPackageManager().getLaunchIntentForPackage(app.getPackageName());
        if (open != null) {
            builder.setContentIntent(PendingIntent.getActivity(app, id.hashCode(), open,
                    PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
        }
        manager.notify(tag, id.hashCode(), builder.build());
    }
}

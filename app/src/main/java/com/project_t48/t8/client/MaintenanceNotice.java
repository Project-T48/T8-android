package com.project_t48.t8.client;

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
import com.projectt48.T6.model.modelMaintenance;

import java.text.DateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.TimeZone;
import com.projectt48.T7.chat.TempleKey;

/**
 * The maintenance the administration of HiF announces (HiF APRES-TESTS.md §13): a strong alert sent to everyone
 * connected, and again to an account connecting during the notice. It is shown as one notification, which the next
 * alert replaces: the start moved, the end told, or the maintenance called off.
 */
public final class MaintenanceNotice {

    static final String CHANNEL = "server_maintenance";
    private static final String TAG = "maintenance";
    private static final int ID = 1;

    /** What the alert says. */
    enum Kind {
        /** The maintenance announced is called off. */
        calledOff,
        /** It starts later, after the notice. */
        later,
        /** It starts now: the doors close. */
        now
    }

    private MaintenanceNotice() {
    }

    static Kind kind(@NonNull modelMaintenance notice, long now) {
        if (notice.calledOff()) return Kind.calledOff;
        return notice.startsAt() > now ? Kind.later : Kind.now;
    }

    /** The notification of a maintenance alert; nothing when notifications are off. */
    public static void show(@NonNull Context context, @Nullable modelMaintenance notice) {
        if (notice == null) return;
        final Context app = context.getApplicationContext();
        final long now = System.currentTimeMillis();
        notify(app, TAG, app.getString(R.string.server_maintenance_notice_title), text(app, notice, now));
    }

    /**
     * The same for another instance (owner, 2026-11-22: the same notification on every server): its name before the
     * title, one notification per server.
     */
    public static void show(@NonNull Context context, @NonNull String server, @Nullable modelMaintenance notice) {
        if (notice == null) return;
        final Context app = context.getApplicationContext();
        final long now = System.currentTimeMillis();
        notify(app, TAG + "|" + TempleKey.server(server),
                com.project_t48.t8.instances.InstanceIdentityView.title(server) + " · "
                        + app.getString(R.string.server_maintenance_notice_title), text(app, notice, now));
    }

    @NonNull
    static String text(@NonNull Context app, @NonNull modelMaintenance notice, long now) {
        return text(com.project_t48.t8.fonction.StringSource.of(app), notice, now, now);
    }

    /**
     * The sentence of a maintenance alert as it was announced at {@code announcedAt} (later, now, called off), its
     * times written for a reader at {@code now}: the Alerts section shows an old alert with what it said then.
     */
    @NonNull
    public static String text(@NonNull com.project_t48.t8.fonction.StringSource texts, @NonNull modelMaintenance notice,
                              long announcedAt, long now) {
        final boolean end = notice.endsAt() > 0;
        return switch (kind(notice, announcedAt)) {
            case calledOff -> texts.string(R.string.server_maintenance_notice_off);
            case later -> end
                    ? texts.string(R.string.server_maintenance_notice_at_until, when(notice.startsAt(), now),
                    when(notice.endsAt(), now))
                    : texts.string(R.string.server_maintenance_notice_at, when(notice.startsAt(), now));
            case now -> end
                    ? texts.string(R.string.server_maintenance_notice_now_until, when(notice.endsAt(), now))
                    : texts.string(R.string.server_maintenance_notice_now);
        };
    }

    /** A time of today as « 14:30 », another day with its date too. */
    @NonNull
    static String when(long millis, long now) {
        final DateFormat format = sameDay(millis, now, TimeZone.getDefault())
                ? DateFormat.getTimeInstance(DateFormat.SHORT)
                : DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT);
        return format.format(new Date(millis));
    }

    static boolean sameDay(long a, long b, @NonNull TimeZone zone) {
        final Calendar first = Calendar.getInstance(zone);
        first.setTimeInMillis(a);
        final Calendar second = Calendar.getInstance(zone);
        second.setTimeInMillis(b);
        return first.get(Calendar.YEAR) == second.get(Calendar.YEAR)
                && first.get(Calendar.DAY_OF_YEAR) == second.get(Calendar.DAY_OF_YEAR);
    }

    @SuppressLint("MissingPermission")
    private static void notify(@NonNull Context app, @NonNull String tag, @NonNull String title, @NonNull String text) {
        final NotificationManagerCompat manager = NotificationManagerCompat.from(app);
        if (!manager.areNotificationsEnabled()) return;
        final NotificationManager system = app.getSystemService(NotificationManager.class);
        if (system != null && system.getNotificationChannel(CHANNEL) == null) {
            system.createNotificationChannel(new NotificationChannel(CHANNEL,
                    app.getString(R.string.notification_channel_maintenance), NotificationManager.IMPORTANCE_HIGH));
        }
        final NotificationCompat.Builder builder = new NotificationCompat.Builder(app, CHANNEL)
                .setSmallIcon(R.drawable.question_answer)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(text))
                .setAutoCancel(true);
        final Intent open = app.getPackageManager().getLaunchIntentForPackage(app.getPackageName());
        if (open != null) {
            builder.setContentIntent(PendingIntent.getActivity(app, tag.hashCode(), open,
                    PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
        }
        manager.notify(tag, ID, builder.build());
    }
}

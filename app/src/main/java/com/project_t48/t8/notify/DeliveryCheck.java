package com.project_t48.t8.notify;

import android.app.ActivityManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.usage.UsageStatsManager;
import android.content.Context;
import android.content.Intent;
import android.net.ConnectivityManager;
import android.net.Uri;
import android.os.Build;
import android.os.PowerManager;
import android.provider.Settings;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationManagerCompat;

import java.util.ArrayList;
import java.util.List;

/**
 * Everything on the phone that can make a notification of T8 late or never shown (owner, 2026-12-06: « parfois les
 * notifications Android sont très en retard ou apparaissent juste pas »). T8 has no push service: its notifications
 * come from its own stream, which Android cuts or slows down when the phone sleeps (Doze), when the battery is
 * optimised for T8, when T8 is restricted in the background or put in a rare standby bucket, or when the data saver
 * forbids the background. Nothing is guessed: every cause is read and written in Logcat ({@link #TAG}) when the
 * application starts and each time the stream is lost; the settings show the ones found and open Android's page.
 */
public final class DeliveryCheck {

    /** Logcat tag. */
    public static final String TAG = "T8Delivery";

    /** What can hold back a notification, as read on the phone. */
    public enum Cause {
        /** The notifications of T8 are off in Android (or the permission was refused, Android 13 and later). */
        NOTIFICATIONS_OFF,
        /** The channel « Messages » is off. */
        MESSAGES_OFF,
        /** The battery is optimised for T8: in Doze, its stream gets the network only in short windows. */
        BATTERY_OPTIMISED,
        /** Android restricts T8 in the background (the user's choice in the battery settings). */
        BACKGROUND_RESTRICTED,
        /** T8 sits in a rare or restricted standby bucket: its work and its network are held back. */
        RARE_BUCKET,
        /** The data saver forbids the background for T8. */
        DATA_SAVER,
        /** The battery saver is on. */
        POWER_SAVE,
        /** The phone sleeps (Doze) right now. */
        DOZING
    }

    private DeliveryCheck() {
    }

    /** The causes found now. Never throws: a reading that fails is skipped and written. */
    @NonNull
    public static List<Cause> causes(@NonNull Context context) {
        final Context app = context.getApplicationContext();
        final List<Cause> found = new ArrayList<>();
        try {
            if (!NotificationManagerCompat.from(app).areNotificationsEnabled()) found.add(Cause.NOTIFICATIONS_OFF);
            final NotificationManager system = app.getSystemService(NotificationManager.class);
            final NotificationChannel messages = system == null ? null
                    : system.getNotificationChannel(T8Channel.of(T8Channel.Kind.INSTANCE_MESSAGE).id());
            if (messages != null && messages.getImportance() == NotificationManager.IMPORTANCE_NONE) {
                found.add(Cause.MESSAGES_OFF);
            }
            final PowerManager power = app.getSystemService(PowerManager.class);
            if (power != null) {
                if (!power.isIgnoringBatteryOptimizations(app.getPackageName())) found.add(Cause.BATTERY_OPTIMISED);
                if (power.isPowerSaveMode()) found.add(Cause.POWER_SAVE);
                if (power.isDeviceIdleMode()) found.add(Cause.DOZING);
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                final ActivityManager activities = app.getSystemService(ActivityManager.class);
                if (activities != null && activities.isBackgroundRestricted()) found.add(Cause.BACKGROUND_RESTRICTED);
                final UsageStatsManager usage = app.getSystemService(UsageStatsManager.class);
                if (usage != null && rare(usage.getAppStandbyBucket())) found.add(Cause.RARE_BUCKET);
            }
            final ConnectivityManager network = app.getSystemService(ConnectivityManager.class);
            if (network != null && network.getRestrictBackgroundStatus()
                    == ConnectivityManager.RESTRICT_BACKGROUND_STATUS_ENABLED) {
                found.add(Cause.DATA_SAVER);
            }
        } catch (RuntimeException e) {
            Log.w(TAG, "lecture de l'état de l'appareil impossible : " + e);
        }
        return found;
    }

    /** A standby bucket where Android holds back the work and the network of the application. Pure. */
    static boolean rare(int bucket) {
        // STANDBY_BUCKET_RARE = 40, STANDBY_BUCKET_RESTRICTED = 45 (API 30)
        return bucket >= 40;
    }

    /** The causes that the user can lift: the ones the settings show. Pure. */
    @NonNull
    public static List<Cause> lasting(@NonNull List<Cause> causes) {
        final List<Cause> out = new ArrayList<>(causes);
        // the phone sleeping now, or the battery saver, are moments, not settings of T8
        out.remove(Cause.DOZING);
        out.remove(Cause.POWER_SAVE);
        return out;
    }

    /** Writes the causes found in Logcat; {@code when} says what led to the reading. */
    public static void report(@NonNull Context context, @NonNull String when) {
        final List<Cause> found = causes(context);
        if (found.isEmpty()) {
            Log.i(TAG, when + " : rien ne retient les notifications de T8");
        } else {
            Log.w(TAG, when + " : notifications de T8 retenues par " + found);
        }
    }

    /**
     * Android's page that lifts the first cause the user can lift: the notifications of T8, or the list of the battery
     * optimisations (the user chooses « Non optimisée » for T8 there), else the page of T8 in Android's settings.
     */
    @NonNull
    public static Intent settings(@NonNull Context context, @NonNull List<Cause> causes) {
        final String pkg = context.getPackageName();
        final Intent intent;
        if (causes.contains(Cause.NOTIFICATIONS_OFF) || causes.contains(Cause.MESSAGES_OFF)) {
            intent = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, pkg);
        } else if (causes.contains(Cause.BATTERY_OPTIMISED)) {
            intent = new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS);
        } else {
            intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", pkg, null));
        }
        return intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
    }
}

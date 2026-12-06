package com.project_t48.t8.notify;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationManagerCompat;

/**
 * Puts the channels of {@link T8Channel} in Android, and says whether one is on (HiF INTERFACE-V2-PARTIES.md §16).
 * Installed at the start of the process, before any service shows a notification; every notifier calls
 * {@link #id} again, so a channel deleted by hand in the settings comes back.
 */
public final class Channels {

    /** Logcat tag of the notifications of part 10. */
    public static final String TAG = "T8Notify";

    private static volatile boolean retiredGone;

    private Channels() {
    }

    /** Creates the six channels (names and descriptions follow the language) and deletes those of earlier versions. */
    public static void install(@NonNull Context context) {
        final NotificationManager system = context.getSystemService(NotificationManager.class);
        if (system == null) return;
        for (T8Channel channel : T8Channel.values()) create(context, system, channel);
        if (retiredGone) return;
        boolean all = true;
        for (String retired : T8Channel.RETIRED) {
            if (system.getNotificationChannel(retired) == null) continue;
            try {
                system.deleteNotificationChannel(retired);
                Log.i(TAG, "canal d'une version précédente supprimé : " + retired);
            } catch (RuntimeException e) {
                // a foreground service still shows a notification on it: tried again at the next start
                all = false;
                Log.w(TAG, "canal " + retired + " pas encore supprimé : " + e);
            }
        }
        retiredGone = all;
    }

    /** The id of the channel of {@code kind}, created if it is missing. */
    @NonNull
    public static String id(@NonNull Context context, @NonNull T8Channel.Kind kind) {
        final T8Channel channel = T8Channel.of(kind);
        final NotificationManager system = context.getSystemService(NotificationManager.class);
        if (system != null && system.getNotificationChannel(channel.id()) == null) create(context, system, channel);
        return channel.id();
    }

    /** True when what goes to the channel of {@code kind} reaches the user: notifications allowed, channel not off. */
    public static boolean on(@NonNull Context context, @NonNull T8Channel.Kind kind) {
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return false;
        final NotificationManager system = context.getSystemService(NotificationManager.class);
        final NotificationChannel channel = system == null ? null
                : system.getNotificationChannel(T8Channel.of(kind).id());
        return channel == null || channel.getImportance() != NotificationManager.IMPORTANCE_NONE;
    }

    private static void create(@NonNull Context context, @NonNull NotificationManager system,
                               @NonNull T8Channel channel) {
        final NotificationChannel made = new NotificationChannel(channel.id(), context.getString(channel.label()),
                channel.importance());
        made.setDescription(context.getString(channel.about()));
        if (channel.importance() <= NotificationManager.IMPORTANCE_LOW) made.enableVibration(false);
        // creating an existing channel only updates its name and description
        system.createNotificationChannel(made);
    }
}

package com.project_t48.t8.notify;

import static android.app.PendingIntent.FLAG_IMMUTABLE;

import android.annotation.SuppressLint;
import android.app.Notification;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.project_t48.t8.R;
import com.project_t48.t8.T8Context;
import com.project_t48.t8.service.NotificationRecever;
import com.project_t48.t8.service.serviceStartWebSocket;
import com.project_t48.t8.shell.ServiceStatePill;
import com.project_t48.t8.shell.ServiceUiState;

/**
 * The single permanent notification of T8 (HiF INTERFACE-V2-PARTIES.md §16; owner, 2026-12-06: « Une seule »), in
 * place of the stream's and the bubble's. Both foreground services hold it under the same id: Android keeps it while
 * one of them still runs, and the one left posts it again without what the other added.
 *
 * <p>It shows the state of the pill ({@link PresenceRules}), the line of the bubble when it runs, and their buttons;
 * it is read again on every event of the stream, and every few seconds while the stream is awaited, so « Connexion
 * lente » shows even with no screen of T8 open. Each change goes to Logcat ({@value Channels#TAG}).
 */
public final class PresenceNotice {

    /** The id both services start their foreground with. */
    public static final int ID = 44;
    /** How often the state is read again while the stream is awaited. */
    private static final long AWAITED_MS = 5_000L;

    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final Runnable AGAIN = () -> refresh(T8Context.getAppContext());

    private static boolean stream;
    private static boolean bubble;
    @Nullable
    private static String bubbleLine;
    @Nullable
    private static PresenceRules.Shown shown;
    @Nullable
    private static Bitmap largeIcon;

    private PresenceNotice() {
    }

    /** True while the bubble's service runs: a short message may then show over the other applications. */
    public static synchronized boolean bubbleRuns() {
        return bubble;
    }

    /** The stream's service takes the foreground: the notification it starts it with. */
    @NonNull
    public static synchronized Notification streamUp(@NonNull Context context) {
        stream = true;
        return build(context, read());
    }

    /** The bubble's service takes (or takes again, for its camera) the foreground: the notification to start it with. */
    @NonNull
    public static synchronized Notification bubbleUp(@NonNull Context context) {
        bubble = true;
        return build(context, read());
    }

    /** What the bubble says now (its groups, a refusal): shown under the state while it runs. */
    public static synchronized void bubbleLine(@NonNull Context context, @Nullable String line) {
        bubbleLine = line;
        post(context, true);
    }

    /** The stream's service stops: the bubble keeps the notification if it still runs. */
    public static synchronized void streamDown(@NonNull Context context) {
        stream = false;
        after(context);
    }

    /** The bubble's service stops: the stream keeps the notification, without the bubble's line and button. */
    public static synchronized void bubbleDown(@NonNull Context context) {
        bubble = false;
        bubbleLine = null;
        after(context);
    }

    /** Reads the state again (an event of the stream); posts the notification only when what it shows changed. */
    public static synchronized void refresh(@NonNull Context context) {
        post(context, false);
    }

    private static void after(@NonNull Context context) {
        if (stream || bubble) {
            post(context, true);
            return;
        }
        MAIN.removeCallbacks(AGAIN);
        shown = null;
        NotificationManagerCompat.from(context).cancel(ID);
        Log.i(Channels.TAG, "notification permanente retirée : ni flux ni bulle");
    }

    @SuppressLint("MissingPermission")
    private static void post(@NonNull Context context, boolean always) {
        MAIN.removeCallbacks(AGAIN);
        if (!stream && !bubble) return;
        final ServiceUiState state = read();
        final PresenceRules.Shown now = PresenceRules.of(state, bubble, bubbleLine);
        if (always || !now.equals(shown)) {
            // a notification of a foreground service: Android keeps it while a service holds the id
            NotificationManagerCompat.from(context).notify(ID, build(context, state));
        }
        if (PresenceRules.readAgainSoon(state)) MAIN.postDelayed(AGAIN, AWAITED_MS);
    }

    /** The state of the stream, as the pill reads it. */
    @NonNull
    private static ServiceUiState read() {
        return ServiceUiState.of(ServiceStatePill.facts(T8Context.session()));
    }

    @NonNull
    private static Notification build(@NonNull Context context, @NonNull ServiceUiState state) {
        final PresenceRules.Shown now = PresenceRules.of(state, bubble, bubbleLine);
        if (!now.equals(shown)) {
            Log.i(Channels.TAG, "notification permanente : " + state.name() + (bubble ? ", bulle" : "")
                    + " " + now.actions());
        }
        shown = now;
        final String detail = context.getString(now.detail());
        // the bubble closed while the stream lives: said under the state, with its button to open it again
        final String line = now.bubbleLine() != null ? now.bubbleLine()
                : now.actions().contains(PresenceRules.Action.OPEN_BUBBLE)
                ? context.getString(R.string.notification_bubble_closed) : null;
        final String text = line != null ? line : detail;
        final String big = line != null ? line + "\n" + detail : detail;
        if (largeIcon == null) largeIcon = BitmapFactory.decodeResource(context.getResources(), R.drawable.t8);
        final NotificationCompat.Builder builder = new NotificationCompat.Builder(context,
                Channels.id(context, T8Channel.Kind.STREAM))
                .setSmallIcon(R.drawable.question_answer)
                .setLargeIcon(largeIcon)
                .setColor(ContextCompat.getColor(context, R.color.color_Blue_Light))
                .setContentTitle(context.getString(now.title()))
                .setContentText(text)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(big))
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setShowWhen(false)
                .setCategory(NotificationCompat.CATEGORY_SERVICE);
        final Intent open = context.getPackageManager().getLaunchIntentForPackage(context.getPackageName());
        if (open != null) {
            builder.setContentIntent(PendingIntent.getActivity(context, ID, open,
                    FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
        }
        for (PresenceRules.Action action : now.actions()) {
            builder.addAction(icon(action), context.getString(PresenceRules.label(action)), intent(context, action));
        }
        return builder.build();
    }

    private static int icon(@NonNull PresenceRules.Action action) {
        return switch (action) {
            case SHOW_BUBBLE, OPEN_BUBBLE -> R.drawable.send;
            case RETRY, RESTART -> R.drawable.update;
            case STOP -> R.drawable.exit_app;
        };
    }

    /** Each button its broadcast: they differ by their action, hence distinct intents with one request code. */
    @NonNull
    private static PendingIntent intent(@NonNull Context context, @NonNull PresenceRules.Action action) {
        if (action == PresenceRules.Action.OPEN_BUBBLE) {
            // the bubble's service itself, started in the foreground: a touch on a notification may start one even
            // with T8 in the background; it stops at once if the stream no longer runs
            return PendingIntent.getForegroundService(context, ID,
                    new Intent(context, com.project_t48.t8.service.serviceGroup.class)
                            .putExtra(EXTRA_FROM_NOTICE, true), FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        }
        if (action == PresenceRules.Action.SHOW_BUBBLE) {
            // an activity, the only start of a button that also folds the shade: it opens the bubble (2026-12-07)
            return PendingIntent.getActivity(context, ID + 1, activityShowBubble.intent(context),
                    FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        }
        final Intent intent = new Intent(context, NotificationRecever.class);
        intent.setAction(switch (action) {
            case RETRY, RESTART -> serviceStartWebSocket.ACTION_Restart;
            case STOP -> serviceStartWebSocket.ACTION_Stop;
            case OPEN_BUBBLE, SHOW_BUBBLE -> throw new IllegalStateException("handled above");
        });
        return PendingIntent.getBroadcast(context, 0, intent, FLAG_IMMUTABLE);
    }

    /** Set on the bubble's start that comes from « Ouvrir la bulle » (Logcat). */
    public static final String EXTRA_FROM_NOTICE = "t8.presence.openBubble";
}

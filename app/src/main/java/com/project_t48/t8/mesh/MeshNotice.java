package com.project_t48.t8.mesh;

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
import com.project_t48.t8.notify.Channels;
import com.project_t48.t8.notify.T8Channel;
import com.projectt48.T6.model.mesh.modelMeshMessage;

/**
 * A text of another member of the ephemeral group, told in the channel « Messages » (owner, 2026-12-06: « parfois les
 * notifications Android […] apparaissent juste pas »; part 10 put the ephemeral group in that channel, and nothing was
 * ever posted there). One notification per group, the next replacing it; never for the group shown on screen, never
 * for a text caught up from the other members long after it was written. Logcat {@link #TAG}.
 */
public final class MeshNotice {

    /** Logcat tag. */
    public static final String TAG = "T8MeshNotice";

    /** A text written longer ago than this is history caught up, not news. */
    static final long FRESH_MS = 5 * 60_000L;

    /** The group the discussion screen shows, while it is in front; {@code null} otherwise. */
    @Nullable
    private static volatile String showing;

    private MeshNotice() {
    }

    /** The discussion of {@code group} is in front ({@code null}: no longer). */
    static void showing(@Nullable String group) {
        showing = group;
    }

    /** Is this text, photo or sound news to tell? Pure: tested on the JVM. */
    static boolean tells(@NonNull modelMeshMessage message, long now, @Nullable String shown) {
        // a photo or a sound is told too (owner, 2026-12-13: « médias notifiés »); an edit, a name are not
        final boolean media = "media".equals(message.kind()) && MeshMedia.info(message.body()) != null;
        if (!modelMeshMessage.TEXT.equals(message.kind()) && !media) return false;
        if (message.group() == null || message.group().equals(shown)) return false;
        // the clocks of two phones differ a little: a text « from the future » is fresh
        return now - message.iat() <= FRESH_MS;
    }

    /** Called by T7 for each text of another member ({@code server}: {@code ""} for the main server). Any thread. */
    static void heard(@NonNull Context context, @NonNull String server, @NonNull modelMeshMessage message) {
        final long now = System.currentTimeMillis();
        if (!tells(message, now, showing)) {
            Log.d(TAG, "texte de " + message.author() + " dans " + message.group() + " non annoncé ("
                    + (message.group() != null && message.group().equals(showing) ? "à l'écran"
                    : "écrit il y a " + (now - message.iat()) / 1000 + " s") + ")");
            return;
        }
        post(context.getApplicationContext(), message);
    }

    @SuppressLint("MissingPermission")
    private static void post(@NonNull Context app, @NonNull modelMeshMessage message) {
        if (!MeshHost.notifies(app, MeshHost.NOTIFY_TEXTS)) {
            Log.d(TAG, "texte de " + message.author() + " non annoncé : coupé dans les réglages du groupe éphémère");
            return;
        }
        final NotificationManagerCompat manager = NotificationManagerCompat.from(app);
        if (!manager.areNotificationsEnabled()) {
            Log.w(TAG, "texte de " + message.author() + " non annoncé : notifications de T8 coupées dans Android");
            return;
        }
        final String channel = Channels.id(app, T8Channel.Kind.EPHEMERAL_MESSAGE);
        final String who = MeshTexts.user(message.author());
        final String media = MeshMedia.noticeText(app, "media".equals(message.kind()) ? message.body() : null);
        final String text = media != null ? media : message.body() == null ? "" : message.body();
        final Intent open = com.project_t48.t8.activity.activitySecond.ephemeral(app);
        final NotificationCompat.Builder builder = new NotificationCompat.Builder(app, channel)
                .setSmallIcon(R.drawable.message_friend)
                .setContentTitle(app.getString(R.string.mesh_notice_title, who))
                .setContentText(text)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(text))
                .setCategory(NotificationCompat.CATEGORY_MESSAGE)
                .setWhen(message.iat())
                .setAutoCancel(true)
                .setContentIntent(PendingIntent.getActivity(app, ("mesh" + message.group()).hashCode(), open,
                        PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
        manager.notify(TAG, message.group().hashCode(), builder.build());
        Log.i(TAG, "texte de " + message.author() + " dans " + message.group() + " annoncé (canal " + channel + ")");
    }

    /** The groups whose invitation was told since the application started: an invitation shown again is told once. */
    private static final java.util.Set<String> invitationsTold =
            java.util.Collections.newSetFromMap(new java.util.concurrent.ConcurrentHashMap<>());

    /**
     * An invitation to an ephemeral group, told in the same channel as its texts (owner, 2026-12-07: « rien ne permet
     * de savoir que l'on était invité »); a touch opens the section « Invitations ».
     */
    @SuppressLint("MissingPermission")
    static void invited(@NonNull Context context, @NonNull String server,
                        @NonNull com.projectt48.T6.model.mesh.modelMeshCharter charter) {
        final Context app = context.getApplicationContext();
        if (!MeshHost.notifies(app, MeshHost.NOTIFY_INVITATIONS)) {
            Log.d(TAG, "invitation à " + charter.group() + " non annoncée : coupé dans les réglages du groupe éphémère");
            return;
        }
        if (!invitationsTold.add(charter.group())) {
            Log.d(TAG, "invitation à " + charter.group() + " déjà annoncée");
            return;
        }
        final NotificationManagerCompat manager = NotificationManagerCompat.from(app);
        if (!manager.areNotificationsEnabled()) {
            Log.w(TAG, "invitation à " + charter.group() + " non annoncée : notifications de T8 coupées dans Android");
            return;
        }
        final String channel = Channels.id(app, T8Channel.Kind.EPHEMERAL_MESSAGE);
        final String who = MeshTexts.person(charter.creator());
        final String text = app.getString(R.string.mesh_notice_invite_text, who);
        final Intent open = com.project_t48.t8.activity.activitySecond.ephemeralInvitations(app);
        final NotificationCompat.Builder builder = new NotificationCompat.Builder(app, channel)
                .setSmallIcon(R.drawable.message_friend)
                .setContentTitle(app.getString(R.string.mesh_notice_invite_title))
                .setContentText(text)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(text))
                .setCategory(NotificationCompat.CATEGORY_SOCIAL)
                .setAutoCancel(true)
                .setContentIntent(PendingIntent.getActivity(app, ("meshInvite" + charter.group()).hashCode(), open,
                        PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
        manager.notify(TAG + "-invite", charter.group().hashCode(), builder.build());
        Log.i(TAG, "invitation de " + charter.creator() + " à " + charter.group() + " annoncée (serveur « "
                + (server.isEmpty() ? "principal" : server) + " », canal " + channel + ")");
    }
}

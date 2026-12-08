package com.project_t48.t8.conversation;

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
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.projectt48.T6.enums.enumConversationState;
import com.projectt48.T6.model.modelConversationRequest;

/**
 * The alert {@code conversationRequest} (HiF CONVERSATIONS.md, owner 2026-12-08): someone asks to talk with the account
 * — a notification, and « Demandes » reads the requests again —, or the person asked accepted — the conversation
 * joins « Conversations ». On the channel of the requests of private groups.
 */
public final class ConversationNotices {

    private static final String CHANNEL = com.project_t48.t8.notify.T8Channel.of(
            com.project_t48.t8.notify.T8Channel.Kind.GROUP_REQUEST).id();

    private ConversationNotices() {
    }

    public static void handle(@NonNull Context context, @Nullable modelConversationRequest request) {
        if (request == null || request.idGroup() == null || request.state() == null) return;
        final Context app = context.getApplicationContext();
        final String me = fonctionUserPreferences.getIdUserCurrent();
        if (request.state() == enumConversationState.pending && me.equals(request.idTo())) {
            Log.i(ConversationLook.TAG, "demande reçue de " + request.idFrom() + " : " + request.idGroup());
            notify(app, request.idGroup(), app.getString(R.string.conversation_request_notification_title,
                    Conversations.nameOf(request.idFrom())), app.getString(R.string.conversation_request_notification_text));
            Conversations.reload(app);
        } else if (request.state() == enumConversationState.accepted && me.equals(request.idFrom())) {
            Log.i(ConversationLook.TAG, "demande acceptée par " + request.idTo() + " : " + request.idGroup());
            notify(app, request.idGroup(), app.getString(R.string.conversation_accepted_notification_title,
                    Conversations.nameOf(request.idTo())), app.getString(R.string.conversation_accepted_notification_text));
            Conversations.acceptedByOther(app, request.idGroup());
        }
    }

    @SuppressLint("MissingPermission")
    private static void notify(@NonNull Context app, @NonNull String id, @NonNull String title, @NonNull String text) {
        final NotificationManagerCompat manager = NotificationManagerCompat.from(app);
        if (!manager.areNotificationsEnabled()) return;
        com.project_t48.t8.notify.Channels.id(app, com.project_t48.t8.notify.T8Channel.Kind.GROUP_REQUEST);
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
        manager.notify("conversation", id.hashCode(), builder.build());
    }
}

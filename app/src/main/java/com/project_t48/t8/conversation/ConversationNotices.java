package com.project_t48.t8.conversation;

import com.projectt48.T6.model.modelReportedUser;
import com.project_t48.t8.T8Context;
import com.project_t48.t8.client.t8Client;
import com.project_t48.t8.client.t8Call;
import com.projectt48.T6.enums.enumConversationWriting;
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
        } else if (request.state() == enumConversationState.writingAsked && me.equals(request.idTo())) {
            writingAsked(app, request);
        } else if (request.state() == enumConversationState.writingOpened && me.equals(request.idTo())) {
            ConversationWritings.changed(request.idGroup(), enumConversationWriting.opened);
            notify(app, request.idGroup(), app.getString(R.string.conversation_writing_opened_notification_title,
                    Conversations.nameOf(request.idFrom())), app.getString(R.string.conversation_writing_opened_notification_text));
        } else if (request.state() == enumConversationState.writingClosed && me.equals(request.idTo())) {
            // the field says it: no notification
            ConversationWritings.changed(request.idGroup(), enumConversationWriting.locked);
        }
    }

    /**
     * The other person entered the 13th circle (HiF UNDERGROUND.md §6.4): one notification per stay asks whether they may
     * write. Without an answer they only read.
     */
    static void writingAsked(@NonNull Context app, @NonNull modelConversationRequest question) {
        if (!ConversationWritings.firstTime(app, question)) return;
        Log.i(ConversationLook.TAG, question.idFrom() + " est au 13ème cercle : écriture demandée pour " + question.idGroup());
        learnTheBanished(app, question.idGroup());
        notify(app, question.idGroup(), app.getString(R.string.conversation_writing_asked_notification_title,
                Conversations.nameOf(question.idFrom())), app.getString(R.string.conversation_writing_asked_notification_text));
    }

    /**
     * The question may arrive before the news of the ban, which the device of the one who reported relays: who is in the
     * 13th circle is read again first, or the conversation would not offer the choice.
     */
    private static void learnTheBanished(@NonNull Context app, @NonNull String idGroup) {
        t8Call.run(() -> t8Client.get(app).reports().all(), new t8Call.onResult<>() {
            @Override
            public void onSuccess(java.util.List<modelReportedUser> reported) {
                T8Context.session().reports().replaceAll(reported);
                ConversationWritings.changed(idGroup, enumConversationWriting.locked);
            }

            @Override
            public void onFailure(@Nullable String reason) {
                Log.w(ConversationLook.TAG, "bannis non relus : " + reason);
                ConversationWritings.changed(idGroup, enumConversationWriting.locked);
            }
        });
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

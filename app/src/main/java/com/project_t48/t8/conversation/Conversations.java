package com.project_t48.t8.conversation;

import com.projectt48.T6.enums.enumConversationState;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.snackbar.Snackbar;
import com.project_t48.t8.R;
import com.project_t48.t8.T8Context;
import com.project_t48.t8.adapter.GroupRowActions;
import com.project_t48.t8.client.t8Call;
import com.project_t48.t8.client.t8Client;
import com.project_t48.t8.fonction.InstanceContents;
import com.project_t48.t8.fonction.fonctionSnackBarService;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.fragment.fragmentGroup;
import com.project_t48.t8.service.serviceGroup;
import com.project_t48.t8.survey.SurveyViews;
import com.project_t48.t8.webSocket.webSocketHiF;
import com.projectt48.T6.model.modelConversationRequest;
import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelUserWs;
import com.projectt48.T7.records.conversationOpening;
import com.projectt48.T7.records.result;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * The conversations between two accounts on the main server (HiF CONVERSATIONS.md, owner 2026-12-08): « Écrire » opens
 * one (or asks the other person), the requests are read, accepted, refused or withdrawn. Every step goes to Logcat under
 * {@link ConversationLook#TAG}.
 */
public final class Conversations {

    /** Told when the requests were read again or changed. */
    public interface Listener {
        void changed(@NonNull List<modelConversationRequest> requests);
    }

    private static volatile List<modelConversationRequest> requests = Collections.emptyList();
    private static final List<Listener> LISTENERS = new CopyOnWriteArrayList<>();

    private Conversations() {
    }

    /** Is « Écrire » offered: the main server offers the conversations, and it is not oneself? */
    public static boolean offered(@NonNull Context context, @Nullable String idOther) {
        final String me = fonctionUserPreferences.getIdUserCurrent();
        return idOther != null && !idOther.isEmpty() && !idOther.equals(me)
                && InstanceContents.conversationsOffered(context);
    }

    /** The requests as last read. */
    @NonNull
    public static List<modelConversationRequest> requests() {
        return requests;
    }

    public static void listen(@NonNull Listener listener) {
        if (!LISTENERS.contains(listener)) LISTENERS.add(listener);
    }

    public static void unlisten(@NonNull Listener listener) {
        LISTENERS.remove(listener);
    }

    /** Reads the requests again on HiF, off the main thread; the listeners are told on success. */
    public static void reload(@NonNull Context context) {
        final Context app = context.getApplicationContext();
        if (!InstanceContents.conversationsOffered(app)) return;
        t8Call.run(() -> {
            final String me = fonctionUserPreferences.getIdUserCurrent();
            if (me == null || me.isEmpty()) return;
            final result<List<modelConversationRequest>> read = t8Client.get(app).groups().conversationRequests(me);
            if (!read.successful() || read.value() == null) {
                Log.w(ConversationLook.TAG, "demandes de conversation non relues : " + read.reason());
                return;
            }
            final List<modelConversationRequest> now = Collections.unmodifiableList(new ArrayList<>(read.value()));
            requests = now;
            Log.i(ConversationLook.TAG, "demandes relues : " + ConversationLook.received(now, me).size()
                    + " reçue(s), " + ConversationLook.sent(now, me).size() + " envoyée(s)");
            // the question about an account of the 13th circle, when its alert came while T8 was away
            for (modelConversationRequest one : now) {
                if (one.state() == enumConversationState.writingAsked && me.equals(one.idTo())) {
                    ConversationNotices.writingAsked(app, one);
                }
            }
            for (Listener listener : LISTENERS) listener.changed(now);
        });
    }

    /**
     * « Écrire » to {@code idOther}: HiF opens the conversation, asks the other person, or accepts their request. An
     * open conversation opens in the bubble; otherwise a short message says where it stands. From a screen or from the
     * bubble's public sheet.
     */
    public static void open(@NonNull Context activity, @NonNull String idOther) {
        final Context app = activity.getApplicationContext();
        final String me = fonctionUserPreferences.getIdUserCurrent();
        Log.i(ConversationLook.TAG, "écrire à " + idOther);
        t8Call.run(() -> {
            final result<conversationOpening> opened = t8Client.get(app).groups().openConversation(me, idOther);
            if (!opened.successful() || opened.value() == null) {
                Log.w(ConversationLook.TAG, "ouverture refusée ou impossible : " + opened.reason());
                say(activity, "disabled".equals(opened.reason()) ? activity.getString(R.string.conversation_disabled)
                        : activity.getString(R.string.error_text_url_server));
                return;
            }
            final conversationOpening opening = opened.value();
            Log.i(ConversationLook.TAG, "conversation " + opening.idGroup() + " : " + opening.outcome());
            if (opening.isOpen()) {
                final modelGroup group = webSocketHiF.conversationJoined(app, opening.idGroup());
                if (group != null) onMain(() -> openInBubble(activity, group));
                else say(activity, activity.getString(R.string.error_text_url_server));
            } else {
                say(activity, outcomeText(activity, opening, nameOf(idOther)));
            }
            reload(app);
        });
    }

    /** Accepts a request received: the conversation joins « Conversations » and opens. */
    public static void accept(@NonNull Activity activity, @NonNull modelConversationRequest request) {
        answer(activity, request, "accept");
    }

    /** Refuses a request received; the person is not told. */
    public static void refuse(@NonNull Activity activity, @NonNull modelConversationRequest request) {
        answer(activity, request, "refuse");
    }

    /** Withdraws a request sent. */
    public static void withdraw(@NonNull Activity activity, @NonNull modelConversationRequest request) {
        answer(activity, request, "withdraw");
    }

    private static void answer(@NonNull Activity activity, @NonNull modelConversationRequest request,
                               @NonNull String answer) {
        final Context app = activity.getApplicationContext();
        final String me = fonctionUserPreferences.getIdUserCurrent();
        Log.i(ConversationLook.TAG, answer + " de la demande " + request.idGroup());
        t8Call.run(() -> {
            final result<conversationOpening> done = switch (answer) {
                case "accept" -> t8Client.get(app).groups().acceptConversation(me, request.idGroup());
                case "refuse" -> t8Client.get(app).groups().refuseConversation(me, request.idGroup());
                default -> t8Client.get(app).groups().withdrawConversation(me, request.idGroup());
            };
            if (!done.successful() || done.value() == null) {
                Log.w(ConversationLook.TAG, answer + " impossible : " + done.reason());
                say(activity, "disabled".equals(done.reason()) ? activity.getString(R.string.conversation_disabled)
                        : activity.getString(R.string.error_text_url_server));
                return;
            }
            Log.i(ConversationLook.TAG, answer + " : " + done.value().outcome());
            if (done.value().isOpen()) {
                final modelGroup group = webSocketHiF.conversationJoined(app, request.idGroup());
                if (group != null) onMain(() -> openInBubble(activity, group));
            } else if ("none".equals(done.value().outcome())) {
                say(activity, activity.getString(R.string.conversation_request_gone));
            }
            reload(app);
        });
    }

    /** The other person accepted: the conversation joins « Conversations » (off the main thread). */
    public static void acceptedByOther(@NonNull Context context, @NonNull String idGroup) {
        final Context app = context.getApplicationContext();
        t8Call.run(() -> {
            webSocketHiF.conversationJoined(app, idGroup);
            reload(app);
        });
    }

    /** Opens {@code group} in the bubble: from a screen through its row actions, from the bubble directly. */
    public static void openInBubble(@NonNull Context context, @NonNull modelGroup group) {
        final Activity activity = activityOf(context);
        if (activity == null) {
            // from the bubble: it is shown already, the group opens in it
            Log.i(ConversationLook.TAG, "ouverture de " + group.getIdGroup() + " dans la bulle");
            context.getApplicationContext().startService(new Intent(context.getApplicationContext(), serviceGroup.class)
                    .putExtra(fragmentGroup.EXTRA_ID_GROUP, group.getIdGroup()));
            return;
        }
        new GroupRowActions(activity, new GroupRowActions.Host() {
            @Override
            public void openGroup(@NonNull String idGroup) {
                activity.startService(new Intent(activity, serviceGroup.class)
                        .putExtra(fragmentGroup.EXTRA_ID_GROUP, idGroup));
            }

            @Override
            public void showError(@NonNull String message) {
                say(activity, message);
            }
        }, T8Context.session()).open(group, "");
    }

    /** What HiF's answer means, in a short sentence. */
    @NonNull
    static String outcomeText(@NonNull Context context, @NonNull conversationOpening opening, @NonNull String name) {
        return switch (opening.outcome()) {
            case "created", "asked" -> context.getString(R.string.conversation_asked, name);
            case "alreadyAsked" -> context.getString(R.string.conversation_already_asked, name);
            case "waitRetry" -> context.getString(R.string.conversation_wait_retry, SurveyViews.date(opening.retryAt()));
            case "busy" -> context.getString(R.string.people_busy, SurveyViews.date(opening.retryAt()));
            case "circle13" -> context.getString(R.string.circle13_refused);
            case "self" -> context.getString(R.string.conversation_self);
            default -> context.getString(R.string.conversation_unknown_account);
        };
    }

    /** The person's name when the application knows it; asked for, and « cette personne » meanwhile. */
    @NonNull
    public static String nameOf(@Nullable String idUser) {
        if (idUser == null) return T8Context.getAppContext().getString(R.string.conversation_someone);
        try {
            final modelUserWs user = T8Context.session().users().peek(idUser);
            if (user != null && user.getName() != null && !user.getName().isBlank()) return user.getName();
            T8Context.session().users().request(List.of(idUser));
        } catch (RuntimeException noSession) {
            // no session: the generic words
        }
        return T8Context.getAppContext().getString(R.string.conversation_someone);
    }

    /** The group's name, or the other person's for a conversation (« cette personne » while unknown). */
    @NonNull
    public static String titleOf(@NonNull Context context, @NonNull modelGroup group) {
        return ConversationLook.title(group, fonctionUserPreferences.getIdUserCurrent(), Conversations::knownName,
                context.getString(R.string.conversation_someone));
    }

    /** The person's name when the session already knows it, {@code null} otherwise; asks for nothing. */
    @Nullable
    public static String knownName(@Nullable String idUser) {
        if (idUser == null) return null;
        try {
            final modelUserWs user = T8Context.session().users().peek(idUser);
            return user == null ? null : user.getName();
        } catch (RuntimeException noSession) {
            return null;
        }
    }

    private static void say(@NonNull Context context, @NonNull String text) {
        new android.os.Handler(android.os.Looper.getMainLooper()).post(() ->
                fonctionSnackBarService.make(context, text, Snackbar.LENGTH_LONG).show());
    }

    private static void onMain(@NonNull Runnable run) {
        new android.os.Handler(android.os.Looper.getMainLooper()).post(run);
    }

    /** The activity under a context, {@code null} for the bubble's. */
    @Nullable
    private static Activity activityOf(@Nullable Context context) {
        Context at = context;
        while (at instanceof android.content.ContextWrapper) {
            if (at instanceof Activity) return (Activity) at;
            at = ((android.content.ContextWrapper) at).getBaseContext();
        }
        return null;
    }
}

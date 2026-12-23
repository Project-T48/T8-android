package com.project_t48.t8.conversation;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.snackbar.Snackbar;
import com.project_t48.t8.R;
import com.project_t48.t8.chat.ChatServer;
import com.project_t48.t8.T8Context;
import com.project_t48.t8.client.t8Call;
import com.project_t48.t8.design.WaveWindow;
import com.project_t48.t8.enumClass.enumRefKeyCommon;
import com.project_t48.t8.fonction.fonctionCallHandlerSecure;
import com.project_t48.t8.fonction.fonctionSnackBarService;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.projectt48.T6.enums.enumConversationWriting;
import com.projectt48.T6.model.modelConversationRequest;
import com.projectt48.T6.model.modelGroup;
import com.projectt48.T7.chat.ConversationSide;
import com.projectt48.T7.records.conversationOpening;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * A conversation one account of which is in the 13th circle (HiF UNDERGROUND.md §6.4, owner 2026-12-23): that account
 * only reads until the other one lets it write. The other one is asked by one notification per stay, and changes its mind
 * whenever it wants from the strip above the field. Every step goes to Logcat under {@link ConversationLook#TAG}.
 */
public final class ConversationWritings {

    /** Told on the main thread when the banished account of a conversation may write, or no longer. */
    public interface Listener {
        void writingChanged(@NonNull String idGroup, @NonNull enumConversationWriting writing);
    }

    private static final String FILE = "t8_conversation_writing";
    private static final String ASKED = "asked";

    private static final List<Listener> LISTENERS = new CopyOnWriteArrayList<>();

    private ConversationWritings() {
    }

    public static void listen(@NonNull Listener listener) {
        if (!LISTENERS.contains(listener)) LISTENERS.add(listener);
    }

    public static void unlisten(@NonNull Listener listener) {
        LISTENERS.remove(listener);
    }

    /** What names a question once: its conversation and the stay it is about. */
    @NonNull
    static String key(@NonNull modelConversationRequest question) {
        return question.idGroup() + ":" + question.askedAt();
    }

    /**
     * Is this question to be shown: never seen by this device? It comes by the alert and by the list of the requests, read
     * again at each connection: whichever comes first shows it.
     */
    static synchronized boolean firstTime(@NonNull Context context, @NonNull modelConversationRequest question) {
        final SharedPreferences kept = context.getApplicationContext().getSharedPreferences(FILE, Context.MODE_PRIVATE);
        final Set<String> asked = new HashSet<>(kept.getStringSet(ASKED, Set.of()));
        // one question per conversation is enough: that of an earlier stay is forgotten
        final boolean known = asked.contains(key(question));
        asked.removeIf(one -> one.startsWith(question.idGroup() + ":"));
        asked.add(key(question));
        kept.edit().putStringSet(ASKED, asked).apply();
        return !known;
    }

    /** The state of this conversation, in the session, in the stored lists and on the screen that shows it. */
    static void changed(@NonNull String idGroup, @NonNull enumConversationWriting writing) {
        try {
            final modelGroup open = T8Context.session().groups().get(idGroup);
            if (open != null) open.setConversationWriting(writing);
        } catch (RuntimeException noSession) {
            Log.w(ConversationLook.TAG, "écriture de " + idGroup + " : pas de session");
        }
        fonctionUserPreferences.modifyGroupList(enumRefKeyCommon.All, stored -> {
            boolean found = false;
            for (modelGroup known : stored) {
                if (!idGroup.equals(known.getIdGroup())) continue;
                known.setConversationWriting(writing);
                found = true;
            }
            return found ? stored : null;
        });
        Log.i(ConversationLook.TAG, "écriture de " + idGroup + " : " + writing);
        fonctionCallHandlerSecure.runOnUiThread(() -> {
            for (Listener listener : LISTENERS) listener.writingChanged(idGroup, writing);
        });
    }

    /** The strip above the field was touched: what the other person may do now, and the choice to change it. */
    public static void ask(@NonNull Context context, @NonNull ChatServer server, @NonNull modelGroup group,
                           @NonNull ConversationSide side) {
        if (side != ConversationSide.MAY_OPEN && side != ConversationSide.MAY_CLOSE) return;
        final boolean open = side == ConversationSide.MAY_OPEN;
        final String name = Conversations.nameOf(group.conversationPartner(server.idUser()));
        final WaveWindow window = WaveWindow.create(context)
                .title(context.getString(R.string.conversation_writing_title, name))
                .message(context.getString(open ? R.string.conversation_writing_locked_message
                        : R.string.conversation_writing_opened_message, name));
        window.action(open ? R.string.conversation_writing_open : R.string.conversation_writing_close,
                WaveWindow.Kind.MAIN, dialog -> {
                    dialog.dismiss();
                    letWrite(context, server, group, open);
                });
        window.action(R.string.conversation_writing_leave, WaveWindow.Kind.NEUTRAL, null);
        window.show("écriture d'une conversation avec le 13ème cercle");
    }

    private static void letWrite(@NonNull Context context, @NonNull ChatServer server, @NonNull modelGroup group,
                                 boolean open) {
        final String idGroup = group.getIdGroup();
        Log.i(ConversationLook.TAG, (open ? "laisser écrire dans " : "ne plus laisser écrire dans ") + idGroup);
        server.callAs((client, me) -> client.groups().letWrite(me, idGroup, open), new t8Call.onResult<>() {
            @Override
            public void onSuccess(conversationOpening answer) {
                Log.i(ConversationLook.TAG, idGroup + " : " + answer.outcome());
                switch (answer.outcome()) {
                    case "writingOpened" -> changed(idGroup, enumConversationWriting.opened);
                    case "writingClosed" -> changed(idGroup, enumConversationWriting.locked);
                    // it came out of the 13th circle meanwhile: it writes as before
                    default -> say(context, context.getString(R.string.conversation_writing_over));
                }
            }

            @Override
            public void onFailure(@Nullable String reason) {
                Log.w(ConversationLook.TAG, "écriture de " + idGroup + " non changée : " + reason);
                say(context, context.getString(R.string.error_text_url_server));
            }
        });
    }

    private static void say(@NonNull Context context, @NonNull String text) {
        fonctionSnackBarService.make(context, text, Snackbar.LENGTH_LONG).show();
    }
}

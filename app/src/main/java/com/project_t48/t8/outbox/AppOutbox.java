package com.project_t48.t8.outbox;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.T8Context;
import com.project_t48.t8.client.LogcatJournal;
import com.project_t48.t8.client.PreferencesStore;
import com.project_t48.t8.client.t8Client;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.webSocket.webSocketHiF;
import com.projectt48.T6.model.modelKeyGroupUser;
import com.projectt48.T6.model.modelMessageGroup;
import com.projectt48.T7.chat.Limbo;
import com.projectt48.T7.chat.LimboText;
import com.projectt48.T7.records.result;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * The application's {@link Limbo} (T7, HiF T8-VERS-T7.md, phase 2): the account's encrypted file
 * ({@code enumRefKeyCommon.outbox}, through {@link PreferencesStore}, erased at logout), HiF's {@code insertMessage}
 * through T7, the stream for the relay, one thread of its own.
 */
public final class AppOutbox {

    private static volatile Limbo instance;

    private AppOutbox() {
    }

    @NonNull
    public static Limbo get() {
        Limbo outbox = instance;
        if (outbox != null) return outbox;
        synchronized (AppOutbox.class) {
            if (instance == null) instance = build();
            return instance;
        }
    }

    @NonNull
    private static Limbo build() {
        final ExecutorService worker = Executors.newSingleThreadExecutor(runnable -> {
            final Thread thread = new Thread(runnable, "t8-outbox");
            thread.setDaemon(true);
            return thread;
        });
        return Limbo.create(PreferencesStore.get(), new LogcatJournal(), AppOutbox::record, AppOutbox::relay,
                fonctionUserPreferences::getIdUserCurrent, worker,
                command -> T8Context.getHandler().post(command));
    }

    /**
     * {@code insertMessage}, waited for on the outbox's thread. A lost session is not handled here: the next call
     * of a screen sends the person back to the login, and the logout erases the outbox.
     */
    @NonNull
    private static Limbo.Answer record(@NonNull LimboText text) {
        final result<String> answer = t8Client.get(T8Context.getAppContext()).messages()
                .send(text.idGroup(), text.idUser(), text.idMessage(), text.text(), java.util.List.of(), text.format(),
                        text.date());
        return new Limbo.Answer(answer.successful() && answer.value() != null, answer.reason());
    }

    /** Relays the text on the stream, with its own date; {@code false} without the group's key or connection. */
    private static boolean relay(@NonNull LimboText text) {
        final modelKeyGroupUser key = fonctionUserPreferences.getCommonKey(text.idGroup());
        if (key == null || key.getMessageKey() == null) return false;
        final modelMessageGroup message = message(text.idGroup(), text.idUser(), text.idMessage(), text.text(),
                text.date(), key.getMessageKey());
        // a text card is relayed as a card (HiF FORMATS.md)
        message.setFormat(text.format());
        return webSocketHiF.sendMsgMessage(message);
    }

    /** A text message as the stream relays it. */
    @NonNull
    public static modelMessageGroup message(@NonNull String idGroup, @NonNull String idUser, @NonNull String idMessage,
                                            @NonNull String text, long date, @NonNull String messageKey) {
        final modelMessageGroup message = new modelMessageGroup();
        message.setIdGroup(idGroup);
        message.setIdMessage(idMessage);
        message.setIdUser(idUser);
        message.setDate(date);
        message.setMessage(text);
        message.setKeyMessage(messageKey);
        return message;
    }
}

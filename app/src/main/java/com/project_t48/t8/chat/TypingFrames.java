package com.project_t48.t8.chat;

import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.instances.InstanceKey;
import com.projectt48.T6.enums.enumWs;
import com.projectt48.T6.model.modelMessageGroup;
import com.projectt48.T6.model.modelUpdateMessage;

import java.util.ArrayList;

/**
 * What the stream of a server says about typing (defect D15 of the tests of 2026-11-25, HiF IL-ECRIT.md §6), for the
 * main server and the favourite instances alike: the frames go to the {@link TypingBoard}, the drafts of the account's
 * other devices to the {@link DraftStore}. The message list never sees a typing frame any more.
 *
 * <p>A typing frame carries the draft as its single update ({@code updates[0].newMessage}): HiF gives it only to the
 * author's own devices, and a frame without update says nothing about the draft. The text is never logged.
 */
public final class TypingFrames {

    private TypingFrames() {
    }

    /**
     * An announcement or an end of typing from the stream of {@code server}.
     *
     * @param ownId the account's id on that server
     * @return true when someone other than the account begins typing: the notification is shown then, once per typing
     */
    public static boolean received(@NonNull String server, @Nullable String ownId, @NonNull enumWs flag,
                                   @NonNull modelMessageGroup frame) {
        final String idGroup = frame.getIdGroup();
        final String idUser = frame.getIdUser();
        if (idGroup == null || idGroup.isEmpty() || idUser == null || idUser.isEmpty()) return false;
        final long now = System.currentTimeMillis();
        final boolean own = idUser.equals(ownId);
        if (own) {
            final String draft = draftOf(frame);
            if (draft != null) DraftStore.remote(InstanceKey.of(server, idGroup), draft, now);
        }
        if (flag == enumWs.presCallMessageWs) {
            final boolean began = TypingBoard.heard(server, idGroup, idUser, now);
            if (began) trace("il écrit : " + (own ? "vous, sur un autre appareil" : "auteur " + idUser)
                    + ", groupe " + idGroup);
            return began && !own;
        }
        if (flag == enumWs.removePresCallMessageWs) {
            TypingBoard.ended(server, idGroup, idUser);
            trace("fin de saisie : " + (own ? "vous, sur un autre appareil" : "auteur " + idUser) + ", groupe " + idGroup);
        }
        return false;
    }

    /**
     * A message from the stream of {@code server}: it ends its author's typing in its group, and a message of the
     * account sent from another device clears the draft of that group here.
     */
    public static void message(@NonNull String server, @Nullable String ownId, @NonNull modelMessageGroup message) {
        final String idGroup = message.getIdGroup();
        final String idUser = message.getIdUser();
        if (idGroup == null || idGroup.isEmpty() || idUser == null || idUser.isEmpty()) return;
        TypingBoard.ended(server, idGroup, idUser);
        if (idUser.equals(ownId) && !DraftStore.wasSentHere(message.getIdMessage())) {
            DraftStore.remote(InstanceKey.of(server, idGroup), "", System.currentTimeMillis());
        }
    }

    /** The draft a typing frame carries: its single update's text; {@code null} when it carries none. */
    @Nullable
    static String draftOf(@NonNull modelMessageGroup frame) {
        final ArrayList<modelUpdateMessage> updates = frame.getUpdates();
        if (updates == null || updates.size() != 1 || updates.get(0) == null) return null;
        final String text = updates.get(0).getNewMessage();
        return text != null ? text : "";
    }

    /** The draft as a typing frame carries it: one update with the text, or none when the drafts are not shared. */
    @NonNull
    static ArrayList<modelUpdateMessage> carrying(@Nullable String draft, @Nullable String idUser, long date) {
        final ArrayList<modelUpdateMessage> updates = new ArrayList<>();
        if (draft == null) return updates;
        final modelUpdateMessage update = new modelUpdateMessage();
        update.setIdUser(idUser != null ? idUser : "");
        update.setNewMessage(draft);
        update.setDate(date);
        updates.add(update);
        return updates;
    }

    private static void trace(@NonNull String line) {
        try {
            Log.i(ChatComposer.TYPING_TAG, "réception : " + line);
        } catch (RuntimeException notOnAndroid) {
            // the unit tests run without Android's log
        }
    }
}

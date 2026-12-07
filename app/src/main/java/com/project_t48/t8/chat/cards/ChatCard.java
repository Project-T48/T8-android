package com.project_t48.t8.chat.cards;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.projectt48.T6.enums.enumRefMedia;
import com.projectt48.T6.model.modelMedia;
import com.projectt48.T6.model.modelMediaSend;
import com.projectt48.T6.model.modelMessageGroup;

/**
 * A survey, an event or the results of a survey as a card of a group's chat (HiF CONTENUS-CHAT.md; owner, 2026-12-07:
 * « une carte où l'on répond »). HiF lays it: a message of the author without text whose only media has no file, its
 * path the id of the content. Pure: no Android.
 *
 * @param type      {@code complexSurvey}, {@code complexEvent} or {@code complexSurveyResult}
 * @param idContent the survey's or the event's id
 * @param idMessage the message that carries it
 */
public record ChatCard(@NonNull enumRefMedia type, @NonNull String idContent, @NonNull String idMessage) {

    /** Is this kind of media a card of the chat rather than a file? */
    public static boolean isCard(@Nullable enumRefMedia type) {
        return type == enumRefMedia.complexSurvey || type == enumRefMedia.complexEvent
                || type == enumRefMedia.complexSurveyResult;
    }

    /** The card a message carries, or {@code null} when it carries none (a text, a file, a location). */
    @Nullable
    public static ChatCard of(@Nullable modelMessageGroup message) {
        if (message == null || message.getMediaSends() == null || message.getIdMessage() == null) return null;
        for (modelMediaSend send : message.getMediaSends()) {
            final modelMedia media = send == null ? null : send.getMediaSelectedBrut();
            if (media == null || !isCard(media.getMediaType())) continue;
            final String id = media.getPath();
            if (id == null || id.isBlank()) return null;
            return new ChatCard(media.getMediaType(), id.strip(), message.getIdMessage());
        }
        return null;
    }

    /** A survey to answer, or its results: both read the survey. */
    public boolean survey() {
        return type != enumRefMedia.complexEvent;
    }
}

package com.project_t48.t8.chat;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.projectt48.T6.enums.enumWs;
import com.projectt48.T6.model.modelMessageGroup;

/**
 * The lines of a feed that are not messages (UI v2 part 5, HiF BULLE-V2.md C7, owner 2026-11-30 Q2: « les départs
 * deviennent des lignes du fil »): a member who left the group. The bubble's list of notifications said it before.
 *
 * <p>A line is a row of the group's list, made here on the device and never sent: it carries the tag of the departure
 * frame ({@link enumWs#notificationDisconnectToGroups}), its member, its time, and an id no server message has (the
 * rules of the list keep a row of its own id). The list draws it as a centred line, without menus, points or display
 * time; the count of messages leaves it out. It lives as long as the list of the group in the session.
 *
 * <p>Pure: no Android.
 */
public final class FeedLines {

    /** The start of the id of a line: a server message never has it. */
    static final String ID_PREFIX = "feed-left-";

    private FeedLines() {
    }

    /** The line « {@code idUser} left » of the group {@code idGroup}, at {@code now}. */
    @NonNull
    public static modelMessageGroup departure(@NonNull String idGroup, @NonNull String idUser, long now) {
        final modelMessageGroup line = new modelMessageGroup();
        line.setIdGroup(idGroup);
        line.setIdUser(idUser);
        line.setIdMessage(ID_PREFIX + idUser + "-" + now);
        line.setDate(now);
        line.setTagMessage(enumWs.notificationDisconnectToGroups);
        return line;
    }

    /** True for a line of the feed, false for a message (and for the waiting row of a reload, {@code null}). */
    public static boolean isLine(@Nullable modelMessageGroup row) {
        return row != null && row.getTagMessage() == enumWs.notificationDisconnectToGroups;
    }
}

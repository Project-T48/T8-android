package com.project_t48.t8.chat;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.projectt48.T6.enums.enumWs;
import com.projectt48.T6.model.modelMessageGroup;
import com.projectt48.T7.api.messages;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The pages of a group's history (owner, 2026-12-06: « une vraie pagination »; HiF 2.0.0-beta-97, T7 1.15.0): a group
 * opens on its latest messages, « Taille d'importation » at a time, and each scroll to the top asks the page written
 * before the oldest message the list holds, until HiF says nothing older is left.
 */
public final class HistoryPages {

    /** The groups whose whole history the list holds: HiF said no older message is left. */
    private final Set<String> complete = ConcurrentHashMap.newKeySet();

    /** True when HiF said that nothing older than what the list holds is left in this group. */
    public boolean isComplete(@NonNull String idGroup) {
        return complete.contains(idGroup);
    }

    /** HiF said that this group has nothing older than its last page. */
    public void ended(@NonNull String idGroup) {
        complete.add(idGroup);
    }

    /**
     * The message an older page starts before: the oldest message of the list, by date, among the real ones (not the
     * waiting row of a reload, not a line of the feed, not a message without id or date); {@code null} when there is
     * none, and the latest page is asked.
     */
    @Nullable
    public static modelMessageGroup oldest(@Nullable List<modelMessageGroup> list) {
        if (list == null) return null;
        modelMessageGroup oldest = null;
        // the list belongs to the group: its writers lock it, and so does this read (MessageList)
        synchronized (list) {
            for (modelMessageGroup message : list) {
                if (message == null || FeedLines.isLine(message)) continue;
                if (message.getTagMessage() != null && message.getTagMessage() != enumWs.notificationMessageWs) continue;
                if (message.getIdMessage() == null || message.getIdMessage().isEmpty() || message.getDate() <= 0) continue;
                if (oldest == null || message.getDate() < oldest.getDate()) oldest = message;
            }
        }
        return oldest;
    }

    /**
     * The size of the page that brings a shown group back after the stream resumed: as many messages as the list holds,
     * so that their points and changes come back too, and at least one page; at most what HiF gives.
     */
    public static int resumeSize(int held, int pageSize) {
        return Math.max(1, Math.min(messages.MAX_PAGE, Math.max(held, pageSize)));
    }
}

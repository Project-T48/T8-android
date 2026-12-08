package com.project_t48.t8.conversation;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.projectt48.T6.enums.enumConversationState;
import com.projectt48.T6.model.modelConversationRequest;
import com.projectt48.T6.model.modelGroup;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * How T8 shows a conversation between two accounts (HiF CONVERSATIONS.md, owner 2026-12-08): the photo and the name of
 * the other person instead of the group's, and the requests sorted between those received and those sent. Pure.
 */
public final class ConversationLook {

    /** The Logcat tag of the conversations. */
    public static final String TAG = "T8Conversation";

    private ConversationLook() {
    }

    /** Is this group a conversation between two accounts? */
    public static boolean is(@Nullable modelGroup group) {
        return group != null && group.isConversation();
    }

    /** The other person of a conversation seen by {@code me}; {@code null} for an ordinary group. */
    @Nullable
    public static String partner(@Nullable modelGroup group, @Nullable String me) {
        return is(group) ? group.conversationPartner(me) : null;
    }

    /**
     * Whose photo a row or a pill shows: the other person of a conversation, the creator of an ordinary group.
     */
    @Nullable
    public static String face(@NonNull modelGroup group, @Nullable String me) {
        final String partner = partner(group, me);
        return partner != null ? partner : group.getIdUser();
    }

    /**
     * The title of a group: the other person's name for a conversation ({@code nameOf} gives it, {@code null} or
     * blank when not known yet: {@code unknown}), the group's name otherwise (its identifier when it has none).
     */
    @NonNull
    public static String title(@NonNull modelGroup group, @Nullable String me,
                               @NonNull Function<String, String> nameOf, @NonNull String unknown) {
        final String partner = partner(group, me);
        if (partner != null) {
            final String name = nameOf.apply(partner);
            return name == null || name.isBlank() ? unknown : name;
        }
        final String name = group.getName();
        return name == null || name.isEmpty() ? (group.getIdGroup() == null ? "" : group.getIdGroup()) : name;
    }

    /** The requests waiting for {@code me}'s answer, the newest first. */
    @NonNull
    public static List<modelConversationRequest> received(@NonNull List<modelConversationRequest> requests,
                                                          @Nullable String me) {
        final List<modelConversationRequest> found = new ArrayList<>();
        for (modelConversationRequest one : requests) {
            if (one != null && me != null && me.equals(one.idTo()) && one.state() == enumConversationState.pending) {
                found.add(one);
            }
        }
        return found;
    }

    /** The requests {@code me} sent: waiting, or refused while it must still wait to ask again. */
    @NonNull
    public static List<modelConversationRequest> sent(@NonNull List<modelConversationRequest> requests,
                                                      @Nullable String me) {
        final List<modelConversationRequest> found = new ArrayList<>();
        for (modelConversationRequest one : requests) {
            if (one != null && me != null && me.equals(one.idFrom()) && one.state() != null
                    && one.state() != enumConversationState.accepted) {
                found.add(one);
            }
        }
        return found;
    }

    /** The other person of a request seen by {@code me}. */
    @Nullable
    public static String other(@NonNull modelConversationRequest request, @Nullable String me) {
        return me != null && me.equals(request.idFrom()) ? request.idTo() : request.idFrom();
    }
}

package com.project_t48.t8.chat;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.snackbar.Snackbar;
import com.project_t48.t8.R;
import com.project_t48.t8.client.t8Call;
import com.project_t48.t8.fonction.fonctionCallHandlerSecure;
import com.project_t48.t8.fonction.fonctionSnackBarService;
import com.project_t48.t8.fonction.fonctionT8Dialog;
import com.project_t48.t8.model.modelPublicInfo;
import com.projectt48.T6.enums.enumGroupContent;
import com.projectt48.T6.enums.enumWs;
import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelKeyGroupUser;
import com.projectt48.T6.model.modelMessageGroup;
import com.projectt48.T6.model.modelUpdateMessage;

import java.util.function.Supplier;

/**
 * What the user does with a message: vote for it, edit it, and record those they write.
 *
 * <p>A message's sheet (dialog) notifies this class through {@link #onActionMessage}. A vote or an edit is announced
 * to the other members through the stream only once the server has accepted it; the recording of an attachments
 * message ({@link #record}) comes after its announcement, which goes first. A text goes through the offline send
 * queue (T7's Limbo, T8 beta55), which keeps it until HiF records it.
 */
public final class MessageActions implements fonctionT8Dialog.ListenerActionButtonChat {

    private final Supplier<modelGroup> currentGroup;
    /**
     * Read by the network callbacks, given back on the display thread.
     */
    @Nullable
    private volatile Context context;

    /**
     * @param currentGroup the displayed group, or {@code null}
     */
    public MessageActions(@NonNull Context context, @NonNull Supplier<modelGroup> currentGroup,
                          @NonNull Supplier<ChatServer> server) {
        this.context = context;
        this.currentGroup = currentGroup;
        this.server = server;
    }

    /** The server of the group shown (HiF DISCUSSION.md): votes, edits and records go to it. */
    @NonNull
    private final Supplier<ChatServer> server;

    /**
     * Gives the context back: the answer of a call that ends afterwards no longer touches the screen.
     */
    public void release() {
        context = null;
    }

    /**
     * True when the server's answer to a vote means « vote recorded ». « exist »: already counted; « author »: one's
     * own message. Only a newly recorded vote is announced, otherwise each connected member would count one point
     * more.
     */
    static boolean announcesVote(@Nullable String code) {
        return "ok".equals(code);
    }

    /**
     * The edit to record: the last one of the message's history, if it carries a text.
     */
    @Nullable
    static modelUpdateMessage latestEdit(@NonNull modelMessageGroup message) {
        final java.util.List<modelUpdateMessage> updates = message.getUpdates();
        if (updates == null || updates.isEmpty()) return null;
        final modelUpdateMessage latest = updates.get(updates.size() - 1);
        return latest != null && latest.getNewMessage() != null && !latest.getNewMessage().isEmpty() ? latest : null;
    }

    /**
     * The announcement of a vote as the stream relays it. The message's key (the group's) is set by the caller, once
     * the displayed group has been read again.
     */
    @NonNull
    static modelMessageGroup voteAnnouncement(@NonNull modelMessageGroup voted, long date) {
        final modelMessageGroup announcement = new modelMessageGroup();
        announcement.setIdGroup(voted.getIdGroup());
        announcement.setIdMessage(voted.getIdMessage());
        announcement.setDate(date);
        announcement.setIdUser(voted.getIdUser()); // the id of the user sending the request
        announcement.setMessage(null);
        return announcement;
    }

    /**
     * A vote or an edit requested on a message, from the screen. Without the group's key (not received yet, group
     * left) or without a displayed group, the action is refused by a banner: these cases threw a {@code
     * NullPointerException}, on the display thread or on a raw thread, and the application crashed.
     */
    @Override
    public void onActionMessage(@NonNull modelPublicInfo info, @NonNull enumWs action) {
        final Context ctx = context;
        final modelMessageGroup target = info.getMessageGroup();
        if (ctx == null || target == null) return;

        if (action == enumWs.notificationPointMessageAddWs) {
            final modelGroup group = currentGroup.get();
            final ChatServer here = server.get();
            final modelKeyGroupUser key = group != null && group.getIdGroup() != null
                    ? here.groupKey(group.getIdGroup()) : null;
            if (key == null || info.getUserInfo() == null || info.getUserWs() == null) {
                showError(R.string.error_chat_other, Snackbar.LENGTH_SHORT);
                return;
            }
            final modelMessageGroup vote = voteAnnouncement(target, System.currentTimeMillis());
            vote.setKeyMessage(key.getAddKey());
            final String idGroup = group.getIdGroup();
            final String voter = info.getUserInfo().getIdUser();
            final String author = info.getUserWs().getIdUser();
            here.call(client -> client.messages().togglePoint(idGroup, vote.getIdMessage(), voter, author),
                    new t8Call.onResult<String>() {

                        @Override
                        public void onSuccess(String code) {
                            // a vote is final: it is remembered here whatever the answer
                            target.setUserVoted(true);
                            if (announcesVote(code)) here.relay(vote);
                        }

                        @Override
                        public void onFailure(@Nullable String raison) {
                            // not enough spendable points (HiF APRES-TESTS.md §10): nothing was given
                            // the 13th circle, or a frozen group (HiF UNDERGROUND.md §6.3, §6.4)
                            showError("points".equals(raison) ? R.string.vote_refused_points
                                            : "circle13".equals(raison) ? R.string.circle13_refused
                                            : "groupFrozen".equals(raison) ? R.string.group_frozen_refused : R.string.error_chat_other,
                                    Snackbar.LENGTH_LONG);
                        }
                    });

        } else if (action == enumWs.notificationUpdateMessageWs) {
            final ChatServer here = server.get();
            final modelKeyGroupUser key = target.getIdGroup() != null ? here.groupKey(target.getIdGroup()) : null;
            // the edit is the last one of the message's history, which the sheet has just added to it
            final modelUpdateMessage edit = latestEdit(target);
            if (key == null || edit == null) {
                if (edit != null) target.getUpdates().remove(edit);
                showError(R.string.error_chat_other, Snackbar.LENGTH_SHORT);
                return;
            }
            // the content restriction of the group (HiF APRES-TESTS.md §3): an edit cannot add what it forbids
            final enumGroupContent refused = GroupContentRules.refusedText(currentGroup.get(), edit.getNewMessage());
            if (refused != null) {
                target.getUpdates().remove(edit);
                showError(GroupContentRules.refusal(refused), Snackbar.LENGTH_LONG);
                return;
            }
            target.setKeyMessage(key.getUpdateMessageKey());
            // The text and date sent are the edit's. They used to be the original message's: the server recorded the
            // old text as the edit, and it disappeared when the group was reloaded.
            here.call(client -> client.messages().update(
                            target.getIdGroup(), target.getIdMessage(), edit.getNewMessage(), edit.getDate()),
                    new t8Call.onResult<String>() {

                        @Override
                        public void onSuccess(String code) {
                            // the edit is only broadcast to the other members once the server has accepted it
                            here.relay(target);
                        }

                        @Override
                        public void onFailure(@Nullable String raison) {
                            // refused, the edit does not stay displayed as if it had been recorded
                            target.getUpdates().remove(edit);
                            final int groupRefusal = GroupContentRules.refusalOf(raison);
                            showError(groupRefusal != 0 ? groupRefusal : R.string.error_chat_other, Snackbar.LENGTH_SHORT);
                        }
                    });
        }
    }

    /**
     * Uploads the message to the server.
     *
     * <p>The message has already left through the WebSocket when this call starts: this recording makes it durable,
     * it does not condition its display. Only its failure interests the screen.
     */
    public void record(String idGroup, String idUser, String idMessage, String message,
                       java.util.List<com.projectt48.T6.enums.enumRefMedia> media,
                       @Nullable com.projectt48.T6.model.format.modelMessageFormat format, int duration) {
        final Context ctx = context;
        if (ctx == null) return;

        final long date = System.currentTimeMillis();
        server.get().call(client -> client.messages()
                        .send(idGroup, idUser, idMessage, message, media, format, date),
                new t8Call.onResult<String>() {

                    @Override
                    public void onSuccess(String code) {
                    }

                    @Override
                    public void onFailure(@Nullable String raison) {
                        final int groupRefusal = GroupContentRules.refusalOf(raison);
                        if (com.projectt48.T7.api.messages.REASON_FORMAT.equals(raison)) {
                            showError(R.string.format_refused, duration);
                            return;
                        }
                        showError(groupRefusal != 0 ? groupRefusal : R.string.error_text_insert_message, duration);
                    }
                });
    }

    /**
     * Tells a failure in the banner, if the screen still exists.
     */
    private void showError(int text, int duration) {
        final Context ctx = context;
        if (ctx == null) return;
        fonctionSnackBarService.make(ctx, ctx.getResources().getString(text), duration).show();
    }
}

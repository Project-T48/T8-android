package com.project_t48.t8.adapterFragment;

import android.content.Context;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.fonction.fonctionT8Dialog;
import com.project_t48.t8.session.ChatSession;
import com.projectt48.T6.model.modelGroup;

import java.util.function.Supplier;
import com.projectt48.T6.model.modelMessageGroup;
import com.projectt48.T6.model.modelUserWs;

/**
 * The row of a text message, on the right if the current user wrote it, on the left otherwise.
 */
public final class TextMessageHolder extends MessageRowHolder {

    private final fonctionT8Dialog.ListenerActionButtonChat listenerActionButtonChat;
    /**
     * The displayed group, read at the touch: a row recycled from one group to another does not keep that of its
     * creation.
     */
    private final Supplier<modelGroup> currentGroup;

    public TextMessageHolder(@NonNull View itemView, @NonNull Context context, @NonNull ChatSession session,
                             boolean mine,
                             fonctionT8Dialog.ListenerActionButtonChat listenerActionButtonChat,
                             Supplier<modelGroup> currentGroup) {
        super(itemView, context, session, mine);
        this.listenerActionButtonChat = listenerActionButtonChat;
        this.currentGroup = currentGroup;
    }

    public void bind(@NonNull modelMessageGroup item, @Nullable modelMessageGroup previous, int position) {
        // the author may still be unknown: the row is displayed without their name, the profile is requested along
        // the way
        final modelUserWs author = session.users().await(item.getIdUser());
        final String day = dayOf(item.getDate());
        final String previousDay = previous != null ? dayOf(previous.getDate()) : null;
        bindDay(day, previousDay, position);

        lineView.setOnClickListener(view -> MessageRowRules.openInfo(session, context, itemView,
                listenerActionButtonChat, currentGroup.get(), item));
        playEnter(item);

        textView.setText(currentText(item));
        // a text card (HiF FORMATS.md): large letters on the ambiance's card
        com.project_t48.t8.chat.FormatViews.text(context, item, bubbleView, textView, mine);
        bindPoints(item.getPoints());

        bindSent(item, author);
        bindAvatar(item, previous, day, previousDay);
    }
}

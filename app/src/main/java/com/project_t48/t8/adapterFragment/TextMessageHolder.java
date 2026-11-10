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
 * La ligne d'un message de texte, à droite si l'utilisateur courant l'a écrit, à gauche sinon.
 */
public final class TextMessageHolder extends MessageRowHolder {

    private final fonctionT8Dialog.ListenerActionButtonChat listenerActionButtonChat;
    /**
     * Le groupe affiché, lu au toucher : une ligne recyclée d'un groupe à l'autre ne garde pas celui de sa création.
     */
    private final Supplier<modelGroup> currentGroup;

    public TextMessageHolder(@NonNull View itemView, @NonNull Context context, @NonNull ChatSession session,
                             boolean mine,
                             fonctionT8Dialog.ListenerActionButtonChat listenerActionButtonChat,
                             Supplier<modelGroup> currentGroup) {
        super(itemView, context, session, mine);
        this.listenerActionButtonChat = listenerActionButtonChat;
        this.currentGroup = currentGroup;
        tintBubble();
    }

    public void bind(@NonNull modelMessageGroup item, @Nullable modelMessageGroup previous, int position) {
        // l'auteur peut être encore inconnu : la ligne s'affiche sans son nom, le profil est demandé au passage
        final modelUserWs author = session.users().await(item.getIdUser());
        final String day = dayOf(item.getDate());
        final String previousDay = previous != null ? dayOf(previous.getDate()) : null;
        bindDay(day, previousDay, position);

        lineView.setOnClickListener(view -> MessageRowRules.openInfo(session, context, itemView,
                listenerActionButtonChat, currentGroup.get(), item));
        playEnter(item);

        if (item.getUpdates().isEmpty()) {
            textView.setText(item.getMessage());
        } else {
            textView.setText(item.getUpdates().get(item.getUpdates().size() - 1).getNewMessage());
        }
        bindPoints(item.getPoints());

        bindSent(item, author);
        bindAvatar(item, previous, day, previousDay);
    }
}

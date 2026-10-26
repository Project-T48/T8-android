package com.project_t48.t8.adapterFragment;

import static com.project_t48.t8.model.modelCommonWs.getUserService;

import android.content.Context;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.fonction.TimeFormat;
import com.project_t48.t8.fonction.fonctionT8Dialog;
import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelMessageGroup;
import com.projectt48.T6.model.modelUserWs;

/**
 * La ligne d'un message de texte, à droite si l'utilisateur courant l'a écrit, à gauche sinon.
 */
public final class TextMessageHolder extends MessageRowHolder {

    private final fonctionT8Dialog.ListenerActionButtonChat listenerActionButtonChat;
    private final modelGroup currentGroup;

    public TextMessageHolder(@NonNull View itemView, @NonNull Context context, boolean mine,
                             fonctionT8Dialog.ListenerActionButtonChat listenerActionButtonChat,
                             modelGroup currentGroup) {
        super(itemView, context, mine);
        this.listenerActionButtonChat = listenerActionButtonChat;
        this.currentGroup = currentGroup;
    }

    public void bind(@NonNull modelMessageGroup item, @Nullable modelMessageGroup previous, int position) {
        tintBubble();

        // l'auteur peut être encore inconnu : la ligne s'affiche sans son nom, le profil est demandé au passage
        final modelUserWs author = getUserService(item.getIdUser());
        final String day = dayOf(item.getDate());
        final String previousDay = previous != null ? dayOf(previous.getDate()) : null;
        bindDay(day, previousDay, position);

        lineView.setOnClickListener(view -> adapterFragmentRules.openInfo(context, itemView,
                listenerActionButtonChat, currentGroup, item));
        playEnter(item);

        if (item.getUpdates().isEmpty()) {
            textView.setText(item.getMessage());
        } else {
            textView.setText(item.getUpdates().get(item.getUpdates().size() - 1).getNewMessage());
        }
        bindPoints(item.getPoints());

        // le nom est celui de l'auteur du message, non celui de l'utilisateur courant
        infoView.setText(mine ? TimeFormat.sentAt(context, item.getDate())
                : TimeFormat.sentAtBy(context, item.getDate(), author != null ? author.getName() : null));
        bindAvatar(item.getIdUser(), adapterFragmentRules.sameAuthorSameDay(item.getIdUser(),
                previous != null ? previous.getIdUser() : null, day, previousDay));
    }
}

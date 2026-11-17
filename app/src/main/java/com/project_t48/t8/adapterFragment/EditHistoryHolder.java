package com.project_t48.t8.adapterFragment;

import android.content.Context;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.fonction.TimeFormat;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.session.ChatSession;
import com.projectt48.T6.model.modelUpdateMessage;

/**
 * La ligne d'une modification dans l'historique d'un message : toujours à droite, du côté de
 * l'utilisateur courant, et sans compteur de points.
 */
public final class EditHistoryHolder extends MessageRowHolder {

    public EditHistoryHolder(@NonNull View itemView, @NonNull Context context, @NonNull ChatSession session) {
        super(itemView, context, session, true);
        // une modification n'a pas de points : la place du compteur se referme
        pointsView.setVisibility(View.GONE);
        tintBubble();
    }

    public void bind(@NonNull modelUpdateMessage item, @Nullable modelUpdateMessage previous, int position) {
        final String day = dayOf(item.getDate());
        final String previousDay = previous != null ? dayOf(previous.getDate()) : null;
        bindDay(day, previousDay, position);

        textView.setText(item.getNewMessage());
        infoView.setText(TimeFormat.sentAt(context, item.getDate()));
        // masqué si le message précédent est du même auteur le même jour
        bindAvatar(com.project_t48.t8.chat.ChatServers.of(context).idUser(), MessageRowRules.sameAuthorSameDay(
                item.getIdUser(), previous != null ? previous.getIdUser() : null, day, previousDay));
    }
}

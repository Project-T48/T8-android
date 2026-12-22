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
 * The row of an edit in a message's history: always on the right, on the current user's side, and without a points
 * counter.
 */
public final class EditHistoryHolder extends MessageRowHolder {

    public EditHistoryHolder(@NonNull View itemView, @NonNull Context context, @NonNull ChatSession session) {
        super(itemView, context, session, true);
        // an edit has no points: the counter's place closes up
        pointsView.setVisibility(View.GONE);
    }

    public void bind(@NonNull modelUpdateMessage item, @Nullable modelUpdateMessage previous, int position) {
        final String day = dayOf(item.getDate());
        final String previousDay = previous != null ? dayOf(previous.getDate()) : null;
        bindDay(day, previousDay, position);

        textView.setText(item.getNewMessage());
        infoView.setText(TimeFormat.clock(context, item.getDate()));
        // hidden if the previous message is from the same author on the same day
        bindAvatar(com.project_t48.t8.chat.ChatServers.of(context).idUser(), MessageRowRules.sameAuthorSameDay(
                item.getIdUser(), previous != null ? previous.getIdUser() : null, day, previousDay));
    }
}

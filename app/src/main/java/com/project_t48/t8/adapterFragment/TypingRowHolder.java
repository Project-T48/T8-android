package com.project_t48.t8.adapterFragment;

import android.content.Context;
import android.view.View;
import android.view.ViewStub;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.constraintlayout.widget.ConstraintLayout;

import com.project_t48.t8.R;
import com.project_t48.t8.fonction.Views;
import com.project_t48.t8.session.ChatSession;
import com.projectt48.T6.model.modelMessageGroup;

/**
 * La ligne de présence : un membre est en train d'écrire. Elle a la forme d'une ligne de texte
 * (l'avatar, la bulle, l'heure), mais l'indicateur animé remplace le texte, et elle n'a ni séparateur
 * de jour ni compteur de points.
 */
public final class TypingRowHolder extends MessageRowHolder {

    /**
     * L'écart, en dp, entre l'heure et l'avatar : plus large que sur une ligne de texte.
     */
    private static final int INFO_MARGIN_DP = 32;
    /**
     * Le bourrage de la bulle de présence, en dp : l'indicateur porte lui-même ses marges.
     */
    private static final int BUBBLE_PADDING_DP = 10;

    public TypingRowHolder(@NonNull View itemView, @NonNull Context context, @NonNull ChatSession session,
                           boolean mine) {
        super(itemView, context, session, mine);
        // l'indicateur prend la place du texte ; ni jour ni points sur une ligne de présence
        textView.setVisibility(View.GONE);
        ((ViewStub) itemView.findViewById(R.id.message_typing_stub)).inflate();
        dayView.setVisibility(View.GONE);
        pointsView.setVisibility(View.GONE);

        final float density = context.getResources().getDisplayMetrics().density;
        final int padding = Math.round(BUBBLE_PADDING_DP * density);
        bubbleView.setPaddingRelative(padding, 0, padding, 0);
        final ConstraintLayout.LayoutParams info = (ConstraintLayout.LayoutParams) infoView.getLayoutParams();
        if (mine) info.setMarginEnd(Math.round(INFO_MARGIN_DP * density));
        else info.setMarginStart(Math.round(INFO_MARGIN_DP * density));
        infoView.setLayoutParams(info);
        tintBubble();
    }

    /**
     * @param item     le message de présence, ou {@code null} si la liste a raccourci depuis l'annonce :
     *                 la ligne se referme
     * @param previous le message affiché juste avant, pour l'avatar
     */
    public void bind(@Nullable modelMessageGroup item, @Nullable modelMessageGroup previous) {
        Views.setVisible(lineView, item != null);
        if (item == null) return;

        // l'auteur peut être encore inconnu : la ligne s'affiche sans son nom, le profil est demandé au passage
        final String day = dayOf(item.getDate());
        final String previousDay = previous != null ? dayOf(previous.getDate()) : null;
        playEnter(item);
        bindSent(item, session.users().await(item.getIdUser()));
        bindAvatar(item, previous, day, previousDay);
    }
}

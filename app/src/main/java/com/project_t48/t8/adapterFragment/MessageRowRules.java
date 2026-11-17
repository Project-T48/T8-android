package com.project_t48.t8.adapterFragment;

import android.content.Context;
import android.view.View;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.fonction.UserAvatarLoader;
import com.project_t48.t8.fonction.fonctionT8Dialog;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.session.ChatSession;
import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelMessageGroup;
import com.projectt48.T6.model.modelUserWs;

/**
 * Les règles d'affichage que les lignes de message partagent.
 */
final class MessageRowRules {

    /**
     * Le côté, en dp, demandé pour l'avatar d'une ligne de message : celui de la vue.
     */
    private static final int AVATAR_DP = 50;

    private MessageRowRules() {
    }

    /**
     * L'avatar de l'auteur d'un message, masqué quand le message précédent est du même auteur le même
     * jour.
     *
     * <p>Les quatre lignes de message avaient chacune leur copie : elles lisaient le cache et ne
     * montraient rien d'autre si la photo n'y était pas encore, la photo étant téléchargée par
     * l'adaptateur de la liste qui rafraîchissait ensuite les lignes. Chaque ligne charge maintenant
     * la sienne ({@link UserAvatarLoader}), et une ligne recyclée vers un autre auteur ne garde
     * jamais l'avatar du précédent.
     *
     * @param hiddenVisibility {@code INVISIBLE} (la place est gardée) ou {@code GONE}, selon la ligne
     */
    static void showAvatar(@NonNull ChatSession session, @NonNull ImageView image, @Nullable String idUser,
                           boolean hide, int hiddenVisibility) {
        if (hide) {
            UserAvatarLoader.clear(image);
            image.setVisibility(hiddenVisibility);
            return;
        }
        // une ligne recyclée a pu masquer l'avatar : il est remontré
        image.setVisibility(View.VISIBLE);
        UserAvatarLoader.load(session.avatars(), image, session.users().peek(idUser), AVATAR_DP);
    }

    /**
     * Vrai quand le message précédent est du même auteur, sous le même libellé de jour : la ligne n'a
     * pas besoin de répéter l'avatar.
     *
     * @param day         le libellé du jour du message affiché
     * @param previousDay le libellé du jour du message précédent, ou {@code null} s'il n'y en a pas
     */
    static boolean sameAuthorSameDay(@Nullable String idUser, @Nullable String previousIdUser,
                                     @NonNull String day, @Nullable String previousDay) {
        return previousIdUser != null && previousIdUser.equals(idUser)
                && !day.isEmpty() && day.equals(previousDay);
    }

    /**
     * Vrai quand le message ouvre un nouveau jour : il a un message avant lui, et leurs libellés de jour
     * diffèrent. Le premier message de la liste n'a pas de séparateur.
     */
    static boolean startsNewDay(int position, @NonNull String day, @Nullable String previousDay) {
        return position - 1 > -1 && previousDay != null && !day.isEmpty() && !day.equals(previousDay);
    }

    /**
     * Ouvre la fiche du message, quand les deux profils (le sien et celui de l'auteur) sont connus.
     */
    static void openInfo(@NonNull ChatSession session, @NonNull Context context, @NonNull View anchor,
                         @Nullable fonctionT8Dialog.ListenerActionButtonChat listener,
                         @Nullable modelGroup group, @NonNull modelMessageGroup item) {
        // the account on the server of the pane (an instance has its own id for it: HiF DISCUSSION.md phase 3)
        final modelUserWs me = session.users().peek(com.project_t48.t8.chat.ChatServers.of(context).idUser());
        final modelUserWs author = session.users().peek(item.getIdUser());
        if (me == null || author == null) return;
        new fonctionT8Dialog(context, listener).dialogInfoPublic(anchor, me, author, group, item, listener);
    }
}

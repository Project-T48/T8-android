package com.project_t48.t8.adapterFragment;

import static com.project_t48.t8.model.modelCommonWs.getKnownUser;

import android.view.View;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.fonction.UserAvatarLoader;
import com.project_t48.t8.fonction.fonctionDate;
import com.projectt48.T6.model.modelMessageGroup;
import com.projectt48.T6.model.modelUpdateMessage;

/**
 * Les règles d'affichage que les lignes de message partagent.
 */
final class adapterFragmentRules {

    /**
     * Le côté, en dp, demandé pour l'avatar d'une ligne de message : celui de la vue.
     */
    private static final int AVATAR_DP = 50;

    private adapterFragmentRules() {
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
    static void showAvatar(@NonNull ImageView image, @Nullable String idUser, boolean hide,
                           int hiddenVisibility) {
        if (hide) {
            UserAvatarLoader.clear(image);
            image.setVisibility(hiddenVisibility);
            return;
        }
        // une ligne recyclée a pu masquer l'avatar : il est remontré
        image.setVisibility(View.VISIBLE);
        UserAvatarLoader.load(image, getKnownUser(idUser), AVATAR_DP);
    }

    /**
     * Vrai quand le message précédent est du même auteur, le même jour : la ligne n'a pas besoin de
     * répéter l'avatar. {@code date} est le libellé du jour du message affiché.
     */
    static boolean sameAuthorSameDay(@NonNull fonctionDate dates, @NonNull String date,
                                     @NonNull modelMessageGroup item, @Nullable modelMessageGroup previous) {
        return previous != null && sameAuthorSameDay(dates, date, item.getIdUser(), previous.getIdUser(), previous.getDate());
    }

    static boolean sameAuthorSameDay(@NonNull fonctionDate dates, @NonNull String date,
                                     @NonNull modelUpdateMessage item, @Nullable modelUpdateMessage previous) {
        return previous != null && sameAuthorSameDay(dates, date, item.getIdUser(), previous.getIdUser(), previous.getDate());
    }

    private static boolean sameAuthorSameDay(@NonNull fonctionDate dates, @NonNull String date,
                                             @Nullable String idUser, @Nullable String previousIdUser, long previousDate) {
        return previousIdUser != null && previousIdUser.equals(idUser)
                && !date.isEmpty() && date.equals(dates.displayTimeString(previousDate));
    }
}

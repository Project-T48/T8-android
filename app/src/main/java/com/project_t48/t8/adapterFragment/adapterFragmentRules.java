package com.project_t48.t8.adapterFragment;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.fonction.fonctionDate;
import com.projectt48.T6.model.modelMessageGroup;
import com.projectt48.T6.model.modelUpdateMessage;

/**
 * Les règles d'affichage que les lignes de message partagent.
 */
final class adapterFragmentRules {

    private adapterFragmentRules() {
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
